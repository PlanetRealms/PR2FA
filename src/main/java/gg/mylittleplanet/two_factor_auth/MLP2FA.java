package gg.mylittleplanet.two_factor_auth;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import gg.mylittleplanet.morphia.Datastore;
import gg.mylittleplanet.toolkit.data.DataSavingManager;
import gg.mylittleplanet.toolkit.messaging_channel.PluginMessagingChannel;
import gg.mylittleplanet.toolkit.mongo.MongoHandler;
import gg.mylittleplanet.toolkit.task.TaskScheduler;
import gg.mylittleplanet.two_factor_auth.cmd.TwoFactorAuthCommand;
import gg.mylittleplanet.two_factor_auth.config.MLPConfig;
import gg.mylittleplanet.two_factor_auth.config.MLPConfig.MongoDB;
import gg.mylittleplanet.two_factor_auth.config.MLPMessages;
import gg.mylittleplanet.two_factor_auth.config.MLPSounds;
import gg.mylittleplanet.two_factor_auth.player.Player2FADataManager;
import gg.mylittleplanet.two_factor_auth.player.Player2FAListener;
import gg.mylittleplanet.two_factor_auth.service.TwoFactorAuthService;
import lombok.Getter;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Duration;

import static gg.mylittleplanet.toolkit.utils.InitializeStatic.initializeAll;

@Getter
public final class MLP2FA extends JavaPlugin {
    public static MLP2FA INSTANCE;
    private final TaskScheduler taskScheduler = new TaskScheduler();
    private PluginMessagingChannel pluginMessagingChannel;

    private Gson gson;
    private MLPSounds sounds;
    private final DataSavingManager dataSavingManager = new DataSavingManager(10, Duration.ofSeconds(3));
    private Datastore mongoDatastore;

    private Player2FADataManager player2FADataManager;
    private TwoFactorAuthService twoFactorAuthService;

    @Override
    public void onLoad() {
        INSTANCE = this;
    }

    @Override
    public void onEnable() {
        this.gson = new GsonBuilder()
                .serializeNulls()
                .enableComplexMapKeySerialization()
                .create();

        this.sounds = new MLPSounds(this, dataSavingManager, gson);
        this.sounds.loadAction(true);
        initializeAll(MLPConfig.class);
        initializeAll(MLPMessages.class);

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

        this.pluginMessagingChannel = new PluginMessagingChannel(this);
        this.player2FADataManager = new Player2FADataManager(this, mongoDatastore);
        this.twoFactorAuthService = new TwoFactorAuthService("MyLittlePlanet Skyblock");

        new TwoFactorAuthCommand();
        new Player2FAListener();
    }

    @Override
    public void onDisable() {
        taskScheduler.cancelAllTasks();
    }
}