package gg.mylittleplanet.two_factor_auth;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import gg.mylittleplanet.commons.data.DataSavingManager;
import gg.mylittleplanet.commons.file.FileLoader;
import gg.mylittleplanet.commons.mongo.MongoHandler;
import gg.mylittleplanet.event.EventSubscription;
import gg.mylittleplanet.event.bus.EventBus;
import gg.mylittleplanet.event.bus.SimpleEventBus;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitEvent;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitListener;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitManager;
import gg.mylittleplanet.event.registry.EventRegistry;
import gg.mylittleplanet.event.registry.SimpleEventRegistry;
import gg.mylittleplanet.morphia.Datastore;
import gg.mylittleplanet.protocol.event.ProtocolEventBus;
import gg.mylittleplanet.protocol.sound.MLPSounds;
import gg.mylittleplanet.toolkit.MLPToolkit;
import gg.mylittleplanet.toolkit.command.tree.UsageCommandTree;
import gg.mylittleplanet.toolkit.messaging_channel.PluginMessagingChannel;
import gg.mylittleplanet.toolkit.task.TaskScheduler;
import gg.mylittleplanet.toolkit.task.Tasks;
import gg.mylittleplanet.two_factor_auth.cmd.AdminTwoFactorAuthCommand;
import gg.mylittleplanet.two_factor_auth.cmd.TwoFactorAuthCommand;
import gg.mylittleplanet.two_factor_auth.config.MLPConfig;
import gg.mylittleplanet.two_factor_auth.config.MLPConfig.MongoDB;
import gg.mylittleplanet.two_factor_auth.config.MLPConfig.RabbitMQ;
import gg.mylittleplanet.two_factor_auth.config.MLPMessages;
import gg.mylittleplanet.two_factor_auth.player.Player2FADataManager;
import gg.mylittleplanet.two_factor_auth.player.Player2FAListener;
import gg.mylittleplanet.two_factor_auth.service.TwoFactorAuthService;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

import static gg.mylittleplanet.commons.utils.InitializeStatic.initializeAll;

@Getter
public final class MLP2FA extends JavaPlugin {
    public static MLP2FA INSTANCE;
    private final TaskScheduler taskScheduler = new TaskScheduler();
    private String serverId;
    private FileLoader fileLoader;
    private PluginMessagingChannel pluginMessagingChannel;

    private Gson gson;
    private MLPSounds sounds;
    private final DataSavingManager dataSavingManager = new DataSavingManager(10, Duration.ofSeconds(3));
    private Datastore mongoDatastore;

    private final EventRegistry<RabbitEvent> localEventRegistry = new SimpleEventRegistry<>(RabbitEvent.class);
    private RabbitManager rabbitManager;
    private EventBus<RabbitEvent> localEventBus;
    private ProtocolEventBus proxyEventBus;
    private RabbitListener<RabbitEvent> rabbitListener;

    private Player2FADataManager player2FADataManager;
    private TwoFactorAuthService twoFactorAuthService;

    @Override
    public void onLoad() {
        INSTANCE = this;
        this.fileLoader = new FileLoader(this.getDataFolder(), this.getClassLoader());
    }

    @Override
    public void onEnable() {
        this.gson = new GsonBuilder()
                .serializeNulls()
                .enableComplexMapKeySerialization()
                .create();

        this.sounds = new MLPSounds(
                fileLoader,
                new File(this.getDataFolder(), "sounds.json"),
                dataSavingManager,
                gson
        );
        this.sounds.loadAction(true);
        initializeAll(MLPConfig.class);
        initializeAll(MLPMessages.class);
        this.serverId = MLPToolkit.INSTANCE.getServerId();

        UsageCommandTree.INCORRECT_USAGE_MSG = MLPMessages.COMMAND_INCORRECT_USAGE.get();
        UsageCommandTree.INCORRECT_USAGE_SOUND = sounds.get("command-incorrect-usage");

        this.mongoDatastore = MongoHandler.initMongoDBAndMorphia(
                MongoDB.URI.get(),
                MongoDB.HOST.get(),
                MongoDB.PORT.get(),
                MongoDB.USERNAME.get(),
                MongoDB.PASSWORD.get(),
                MongoDB.AUTH.get(),
                MongoDB.DATABASE.get(),
                MongoHandler.getCodecRegistry(null)
        );
        this.initializeMessageQueue();

        this.pluginMessagingChannel = new PluginMessagingChannel(this);
        this.player2FADataManager = new Player2FADataManager(this, mongoDatastore);
        this.twoFactorAuthService = new TwoFactorAuthService("MyLittlePlanet Skyblock");

        new TwoFactorAuthCommand();
        new AdminTwoFactorAuthCommand();

        new Player2FAListener();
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
                final String queueName = serverId + ".2fa.events";

                this.proxyEventBus = new ProtocolEventBus(RabbitMQ.EVENTS_EXCHANGE.get(), gson, rabbitManager.getChannel(), serverId);

                this.rabbitManager.declareAndBindEphemeralQueue(queueName, RabbitMQ.EVENTS_EXCHANGE.get());
                // Even though we don't need to listen to any 2FA events from proxy, we still need this so it acknowledges
                // the events, because we use fanout exchange for all events meaning they go to all queues bound to it.
                this.rabbitListener.startListening(queueName);

                future.complete(null);
            } catch (IOException e) {
                this.getLogger().log(Level.SEVERE, "Failed to initialize RabbitMQ listener", e);
                future.completeExceptionally(e);
            }
        }));

        return future;
    }
}