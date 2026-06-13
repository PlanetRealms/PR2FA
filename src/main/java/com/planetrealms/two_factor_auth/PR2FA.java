package com.planetrealms.two_factor_auth;

import com.google.gson.Gson;
import com.planetrealms.commandapi.ExecutableCommand;
import com.planetrealms.commons.data.DataSavingManager;
import com.planetrealms.commons.file.FileLoader;
import com.planetrealms.commons.mongo.MongoHandler;
import com.planetrealms.event.EventSubscriber;
import com.planetrealms.event.EventSubscription;
import com.planetrealms.event.bus.EventBus;
import com.planetrealms.event.bus.SimpleEventBus;
import com.planetrealms.event.impl.rabbitmq.RabbitEvent;
import com.planetrealms.event.impl.rabbitmq.RabbitManager;
import com.planetrealms.event.registry.EventRegistry;
import com.planetrealms.event.registry.SimpleEventRegistry;
import com.planetrealms.morphia.Datastore;
import com.planetrealms.protocol.PRProtocolPlatform;
import com.planetrealms.protocol.annotation.reflection.PRAnnotationsReflection;
import com.planetrealms.protocol.event.ProtocolEvent;
import com.planetrealms.protocol.event.ProtocolEventBus;
import com.planetrealms.protocol.sound.PRSounds;
import com.planetrealms.toolkit.PRToolkit;
import com.planetrealms.toolkit.command.tree.PaperUsageCommandTree;
import com.planetrealms.toolkit.config.ConfigPropertyClass;
import com.planetrealms.toolkit.cooldown.PlayerActionCooldownManager;
import com.planetrealms.toolkit.messaging_channel.PluginMessagingChannel;
import com.planetrealms.toolkit.task.TaskScheduler;
import com.planetrealms.toolkit.task.Tasks;
import com.planetrealms.two_factor_auth.config.PRConfig.MongoDB;
import com.planetrealms.two_factor_auth.config.PRConfig.RabbitMQ;
import com.planetrealms.two_factor_auth.config.PRMessages;
import com.planetrealms.two_factor_auth.gson.GsonFactory;
import com.planetrealms.two_factor_auth.player.Player2FADataManager;
import com.planetrealms.two_factor_auth.service.TwoFactorAuthService;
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
public final class PR2FA extends JavaPlugin implements PRProtocolPlatform {
    public static PR2FA INSTANCE;
    private final TaskScheduler taskScheduler = new TaskScheduler();
    private String serverId;
    private FileLoader fileLoader;
    private PluginMessagingChannel pluginMessagingChannel;

    private final GsonFactory gsonFactory = new GsonFactory();
    private Gson gson;
    private PRSounds sounds;
    private final DataSavingManager dataSavingManager = new DataSavingManager(10, Duration.ofSeconds(3));
    private Datastore mongoDatastore;

    private Map<Class<? extends ConfigPropertyClass>, ConfigPropertyClass> registeredConfigs;

    private final EventRegistry<RabbitEvent> localEventRegistry = new SimpleEventRegistry<>(RabbitEvent.class);
    private RabbitManager rabbitManager;
    private EventBus<RabbitEvent> localEventBus;
    private ProtocolEventBus proxyEventBus;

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

        this.sounds = new PRSounds(
                fileLoader,
                new File(this.getDataFolder(), "sounds.json"),
                dataSavingManager,
                gson
        );
        this.sounds.loadAction(true);
        this.registeredConfigs = PRAnnotationsReflection.registerConfigs(this.getClassLoader(), ConfigPropertyClass.class, this.getClass().getPackageName());

        this.serverId = PRToolkit.INSTANCE.getServerId();

        // technically will be overridden by skyblock plugin if used, but this ensures this plugin can still function alone
        PaperUsageCommandTree.INCORRECT_USAGE_MSG = PRMessages.COMMAND_INCORRECT_USAGE.get();
        PaperUsageCommandTree.INCORRECT_USAGE_SOUND = sounds.get("command-incorrect-usage");

        this.mongoDatastore = MongoHandler.initMongoDBAndMorphia(
                MongoDB.URI.get(),
                MongoDB.HOST.get(),
                MongoDB.PORT.get(),
                MongoDB.USERNAME.get(),
                MongoDB.PASSWORD.get(),
                MongoDB.AUTH.get(),
                MongoDB.DATABASE.get(),
                List.of(this.getClass().getPackageName()),
                this.getClassLoader(),
                MongoHandler.getCodecRegistry(null)
        );

        this.initializeMessageQueue().thenAccept(v -> {
            this.initializeManagers();

            this.commands.addAll(PRAnnotationsReflection.registerCommands(this.getClassLoader(), this.getClass().getPackageName()));
            PRAnnotationsReflection.registerAllListeners(this, this.getClass().getPackageName());
        });
    }

    private void initializeManagers() {
        this.playerActionCooldownManager = new PlayerActionCooldownManager(
                this,
                taskScheduler,
                PRMessages.ACTION_RATE_LIMIT.get(),
                sounds.get("action-rate-limit")
        );
        this.pluginMessagingChannel = new PluginMessagingChannel(this);
        this.player2FADataManager = new Player2FADataManager(this, mongoDatastore);
        this.twoFactorAuthService = new TwoFactorAuthService("PlanetRealms.com");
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
                public <E> void eventExceptionCaught(@NotNull EventBus<? super E> eventBus, @NotNull EventSubscription<? super E, ?> eventSubscription, @NotNull E e, @NotNull Throwable throwable) {
                    getLogger().log(Level.SEVERE, "Error dispatching event: " + e, throwable);
                }
            };
            this.localEventBus = new SimpleEventBus<>(localEventRegistry, exceptionHandler);

            try {
                this.proxyEventBus = new ProtocolEventBus(RabbitMQ.EVENTS_EXCHANGE.get(), gson, rabbitManager.getChannel(), serverId, localEventBus, localEventRegistry);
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
    public <E extends ProtocolEvent, R> void registerRemoteListener(@NotNull Class<E> eventType, @NotNull EventSubscriber<E, R> subscriber) {
        this.localEventRegistry.subscribe(eventType, subscriber);
    }
}