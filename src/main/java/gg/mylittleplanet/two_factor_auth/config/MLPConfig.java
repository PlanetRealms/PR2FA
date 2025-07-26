package gg.mylittleplanet.two_factor_auth.config;

import gg.mylittleplanet.toolkit.builder.ConfigItemBuilder;
import gg.mylittleplanet.toolkit.config.ConfigProperty;
import gg.mylittleplanet.toolkit.config.ConfigPropertyClass;
import gg.mylittleplanet.toolkit.file.FileLoader;
import gg.mylittleplanet.two_factor_auth.MLP2FA;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

@ConfigPropertyClass
public class MLPConfig {
    public static final YamlConfiguration CONFIG_FILE;

    static {
        final File file = FileLoader.loadSingleFile(MLP2FA.INSTANCE, new File(MLP2FA.INSTANCE.getDataFolder(), "config.yml"));
        CONFIG_FILE = YamlConfiguration.loadConfiguration(file);
    }

    public static class MongoDB {
        public static final ConfigProperty<String> HOST = new ConfigProperty<>(CONFIG_FILE, "mongodb.host");
        public static final ConfigProperty<Integer> PORT = new ConfigProperty<>(CONFIG_FILE, "mongodb.port");
        public static final ConfigProperty<String> AUTH = new ConfigProperty<>(CONFIG_FILE, "mongodb.auth");
        public static final ConfigProperty<String> USERNAME = new ConfigProperty<>(CONFIG_FILE, "mongodb.username");
        public static final ConfigProperty<String> PASSWORD = new ConfigProperty<>(CONFIG_FILE, "mongodb.password");
        public static final ConfigProperty<String> DATABASE = new ConfigProperty<>(CONFIG_FILE, "mongodb.database");
        public static final ConfigProperty<String> URI = new ConfigProperty<>(CONFIG_FILE, "mongodb.uri");
    }


    public static final ConfigProperty<Integer> MAP_SLOT = new ConfigProperty<>(CONFIG_FILE, "map.slot");
    public static final ConfigItemBuilder MAP_ITEM = new ConfigItemBuilder(CONFIG_FILE.getConfigurationSection("map.item"));
}
