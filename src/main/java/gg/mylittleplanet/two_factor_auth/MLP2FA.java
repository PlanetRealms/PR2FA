package gg.mylittleplanet.two_factor_auth;

import com.google.gson.Gson;
import gg.mylittleplanet.commandapi.ExecutableCommand;
import gg.mylittleplanet.commons.data.DataSavingManager;
import gg.mylittleplanet.commons.file.FileLoader;
import gg.mylittleplanet.commons.mongo.MongoHandler;
import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.event.EventSubscription;
import gg.mylittleplanet.event.bus.EventBus;
import gg.mylittleplanet.event.bus.SimpleEventBus;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitEvent;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitListener;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitManager;
import gg.mylittleplanet.event.registry.EventRegistry;
import gg.mylittleplanet.event.registry.SimpleEventRegistry;
import gg.mylittleplanet.morphia.Datastore;
import gg.mylittleplanet.protocol.MLPProtocolPlatform;
import gg.mylittleplanet.protocol.annotation.reflection.MLPAnnotationsReflection;
import gg.mylittleplanet.protocol.event.ProtocolEvent;
import gg.mylittleplanet.protocol.event.ProtocolEventBus;
import gg.mylittleplanet.protocol.sound.MLPSounds;
import gg.mylittleplanet.toolkit.MLPToolkit;
import gg.mylittleplanet.toolkit.command.tree.PaperUsageCommandTree;
import gg.mylittleplanet.toolkit.config.ConfigPropertyClass;
import gg.mylittleplanet.toolkit.cooldown.PlayerActionCooldownManager;
import gg.mylittleplanet.toolkit.messaging_channel.PluginMessagingChannel;
import gg.mylittleplanet.toolkit.task.TaskScheduler;
import gg.mylittleplanet.toolkit.task.Tasks;
import gg.mylittleplanet.two_factor_auth.config.MLPConfig.MongoDB;
import gg.mylittleplanet.two_factor_auth.config.MLPConfig.RabbitMQ;
import gg.mylittleplanet.two_factor_auth.config.MLPMessages;
import gg.mylittleplanet.two_factor_auth.gson.GsonFactory;
import gg.mylittleplanet.two_factor_auth.player.Player2FADataManager;
import gg.mylittleplanet.two_factor_auth.service.TwoFactorAuthService;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

@Getter
public final class MLP2FA extends JavaPlugin implements MLPProtocolPlatform {
    public static MLP2FA INSTANCE;
    private final TaskScheduler taskScheduler = new TaskScheduler();
    private String serverId;
    private FileLoader fileLoader;
    private PluginMessagingChannel pluginMessagingChannel;

    private final GsonFactory gsonFactory = new GsonFactory();
    private Gson gson;
    private MLPSounds sounds;
    private final DataSavingManager dataSavingManager = new DataSavingManager(10, Duration.ofSeconds(3));
    private Datastore mongoDatastore;

    private Map<Class<? extends ConfigPropertyClass>, ConfigPropertyClass> registeredConfigs;

    private final EventRegistry<RabbitEvent> localEventRegistry = new SimpleEventRegistry<>(RabbitEvent.class);
    private RabbitManager rabbitManager;
    private EventBus<RabbitEvent> localEventBus;
    private ProtocolEventBus proxyEventBus;
    private RabbitListener<RabbitEvent> rabbitListener;

    private final Set<ExecutableCommand<?, ?>> commands = new HashSet<>();
    private final Set<Listener> listeners = new HashSet<>();

    private PlayerActionCooldownManager playerActionCooldownManager;
    private Player2FADataManager player2FADataManager;
    private TwoFactorAuthService twoFactorAuthService;

    @Override
    public void onLoad() {
        INSTANCE = this;
    }

    @Override
    public void onEnable() {
        this.fileLoader = new FileLoader(this.getDataFolder(), this.getClassLoader());
        this.gson = gsonFactory.newBuilder().create();

        this.sounds = new MLPSounds(
                fileLoader,
                new File(this.getDataFolder(), "sounds.json"),
                dataSavingManager,
                gson
        );
        this.sounds.loadAction(true);
        this.registeredConfigs = MLPAnnotationsReflection.registerConfigs(this.getClassLoader(), ConfigPropertyClass.class, this.getClass().getPackageName());

        this.serverId = MLPToolkit.INSTANCE.getServerId();

        // technically will be overridden by skyblock plugin if used, but this ensures this plugin can still function alone
        PaperUsageCommandTree.INCORRECT_USAGE_MSG = MLPMessages.COMMAND_INCORRECT_USAGE.get();
        PaperUsageCommandTree.INCORRECT_USAGE_SOUND = sounds.get("command-incorrect-usage");

        this.mongoDatastore = MongoHandler.initMongoDBAndMorphia(
                MongoDB.URI.get(),
                MongoDB.HOST.get(),
                MongoDB.PORT.get(),
                MongoDB.USERNAME.get(),
                MongoDB.PASSWORD.get(),
                MongoDB.AUTH.get(),
                MongoDB.DATABASE.get(),
                List.of(this.getClass().getPackageName() + ".*"),
                this.getClassLoader(),
                MongoHandler.getCodecRegistry(null)
        );

        System.out.println("2FA MAPPED CLASSES: " + mongoDatastore.getMapper().getMappedEntities());

        this.initializeMessageQueue().thenAccept(v -> {
            this.initializeManagers();

            this.commands.addAll(MLPAnnotationsReflection.registerCommands(this.getClassLoader(), this.getClass().getPackageName()));
            MLPAnnotationsReflection.registerAllListeners(this, this.getClass().getPackageName());
        });
    }

    private void initializeManagers() {
        this.playerActionCooldownManager = new PlayerActionCooldownManager(
                this,
                taskScheduler,
                MLPMessages.ACTION_RATE_LIMIT.get(),
                sounds.get("action-rate-limit")
        );
        this.pluginMessagingChannel = new PluginMessagingChannel(this);
        this.player2FADataManager = new Player2FADataManager(this, mongoDatastore);
        this.twoFactorAuthService = new TwoFactorAuthService("MyLittlePlanet Skyblock");
    }

    @Override
    public void onDisable() {
        taskScheduler.cancelAllTasks();
    }

    private CompletableFuture<Void> initializeMessageQueue() {
        this.rabbitManager = new RabbitManager(
                RabbitMQ.USERNAME.get(),
                RabbitMQ.PASSWORD.get(),
                RabbitMQ.HOST.get(),
                RabbitMQ.PORT.get(),
                Bukkit::shutdown
        );

        final CompletableFuture<Void> future = new CompletableFuture<>();

        taskScheduler.schedule(Tasks.async(this, ctx -> {
            this.rabbitManager.initializeConnection();

            final EventBus.EventExceptionHandler exceptionHandler = new EventBus.EventExceptionHandler() {
                @Override
                public <E> void eventExceptionCaught(@NotNull EventBus<? super E> eventBus, @NotNull EventSubscription<? super E> eventSubscription, @NotNull E e, @NotNull Throwable throwable) {
                    getLogger().log(Level.SEVERE, "Error dispatching event: " + e, throwable);
                }
            };
            this.localEventBus = new SimpleEventBus<>(localEventRegistry, exceptionHandler);

            this.rabbitListener = new RabbitListener<>(rabbitManager.getChannel(), gson, localEventBus, serverId);

            try {
                this.proxyEventBus = new ProtocolEventBus(RabbitMQ.EVENTS_EXCHANGE.get(), gson, rabbitManager.getChannel(), serverId);
                future.complete(null);
            } catch (Exception e) {
                this.getLogger().log(Level.SEVERE, "Failed to initialize RabbitMQ", e);
                future.completeExceptionally(e);
            }
        }));

        return future;
    }

    @Override
    public void registerListener(@NotNull Object o) {
        if (!(o instanceof Listener listener))
            throw new IllegalArgumentException("Object is not a Bukkit Listener");

        Bukkit.getPluginManager().registerEvents(listener, this);
        this.listeners.add(listener);
    }

    @Override
    public <E extends ProtocolEvent> void registerRemoteListener(@NotNull Class<E> eventType, @NotNull EventSubscriber<E> subscriber) {
        this.localEventRegistry.subscribe(eventType, subscriber);
    }
}