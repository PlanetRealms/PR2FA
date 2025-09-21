package gg.mylittleplanet.two_factor_auth.config;

import gg.mylittleplanet.toolkit.config.ConfigPropertyClass;
import gg.mylittleplanet.toolkit.config.property.ConfigItemBuilderConfigProperty;
import gg.mylittleplanet.toolkit.config.property.ConfigProperty;
import gg.mylittleplanet.two_factor_auth.MLP2FA;

import java.io.File;


public class MLPConfig extends ConfigPropertyClass {
    public static MLPConfig INSTANCE;

    public MLPConfig() {
        super(MLP2FA.INSTANCE, MLP2FA.INSTANCE.getFileLoader().loadSingleFile(new File(MLP2FA.INSTANCE.getDataFolder(), "config.yml")));
        INSTANCE = this;
    }

    public static final ConfigProperty<String> SERVER_ID = new ConfigProperty<>("server-id");

    public static class MongoDB {
        public static final ConfigProperty<String> HOST = new ConfigProperty<>("mongodb.host");
        public static final ConfigProperty<Integer> PORT = new ConfigProperty<>("mongodb.port");
        public static final ConfigProperty<String> AUTH = new ConfigProperty<>("mongodb.auth");
        public static final ConfigProperty<String> USERNAME = new ConfigProperty<>("mongodb.username");
        public static final ConfigProperty<String> PASSWORD = new ConfigProperty<>("mongodb.password");
        public static final ConfigProperty<String> DATABASE = new ConfigProperty<>("mongodb.database");
        public static final ConfigProperty<String> URI = new ConfigProperty<>("mongodb.uri");
    }

    public static class RabbitMQ {
        public static final ConfigProperty<String> HOST = new ConfigProperty<>("rabbitmq.host");
        public static final ConfigProperty<Integer> PORT = new ConfigProperty<>("rabbitmq.port");
        public static final ConfigProperty<String> USERNAME = new ConfigProperty<>("rabbitmq.username");
        public static final ConfigProperty<String> PASSWORD = new ConfigProperty<>("rabbitmq.password");
        public static final ConfigProperty<String> EVENTS_EXCHANGE = new ConfigProperty<>("rabbitmq.events-exchange");
    }

    public static final ConfigProperty<Integer> MAP_SLOT = new ConfigProperty<>("map.slot");
    public static final ConfigItemBuilderConfigProperty MAP_ITEM = new ConfigItemBuilderConfigProperty("map.item");
}
