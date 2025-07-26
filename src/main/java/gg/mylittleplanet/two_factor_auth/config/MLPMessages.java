package gg.mylittleplanet.two_factor_auth.config;

import gg.mylittleplanet.toolkit.config.ConfigProperty;
import gg.mylittleplanet.toolkit.config.ConfigPropertyClass;
import gg.mylittleplanet.toolkit.file.FileLoader;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

import static gg.mylittleplanet.two_factor_auth.MLP2FA.INSTANCE;

@ConfigPropertyClass
public class MLPMessages {
    public static final YamlConfiguration CONFIG_FILE;

    static {
        final File file = FileLoader.loadSingleFile(INSTANCE, new File(INSTANCE.getDataFolder(), "messages.yml"));
        CONFIG_FILE = YamlConfiguration.loadConfiguration(file);
    }

    public static final ConfigProperty<String> PLAYER_2FA_INVALID_CODE_FORMAT = new ConfigProperty<>(CONFIG_FILE, "player-2fa-invalid-code-format");
    public static final ConfigProperty<String> PLAYER_2FA_SETUP_START = new ConfigProperty<>(CONFIG_FILE, "player-2fa-setup-start");
    public static final ConfigProperty<String> PLAYER_2FA_SETUP_SUCCESS = new ConfigProperty<>(CONFIG_FILE, "player-2fa-setup-success");
    public static final ConfigProperty<String> PLAYER_2FA_RECOVERY_CODES_LIST = new ConfigProperty<>(CONFIG_FILE, "player-2fa-recovery-codes-list");
    public static final ConfigProperty<String> PLAYER_2FA_RECOVERY_CODES_LIST_ENTRY = new ConfigProperty<>(CONFIG_FILE, "player-2fa-recovery-codes-list-entry");
    public static final ConfigProperty<String> PLAYER_2FA_ALREADY_SETUP = new ConfigProperty<>(CONFIG_FILE, "player-2fa-already-setup");
    public static final ConfigProperty<String> PLAYER_2FA_FAILED_TO_GENERATE_QR_CODE = new ConfigProperty<>(CONFIG_FILE, "player-2fa-failed-to-generate-qr-code");
    public static final ConfigProperty<String> PLAYER_2FA_NOT_ENABLED = new ConfigProperty<>(CONFIG_FILE, "player-2fa-not-enabled");
    public static final ConfigProperty<String> PLAYER_2FA_RECOVERY_SUCCESS = new ConfigProperty<>(CONFIG_FILE, "player-2fa-recovery-success");
    public static final ConfigProperty<String> PLAYER_2FA_RECOVERY_FAILED = new ConfigProperty<>(CONFIG_FILE, "player-2fa-recovery-failed");
    public static final ConfigProperty<String> PLAYER_2FA_CANNOT_DISABLE = new ConfigProperty<>(CONFIG_FILE, "player-2fa-cannot-disable");
    public static final ConfigProperty<String> PLAYER_2FA_DISABLED = new ConfigProperty<>(CONFIG_FILE, "player-2fa-disabled");
    public static final ConfigProperty<String> PLAYER_2FA_INVALID_CODE = new ConfigProperty<>(CONFIG_FILE, "player-2fa-invalid-code");
    public static final ConfigProperty<String> PLAYER_2FA_VERIFY_SUCCESS = new ConfigProperty<>(CONFIG_FILE, "player-2fa-verify-success");
    public static final ConfigProperty<String> PLAYER_2FA_ACTION_CANCELLED = new ConfigProperty<>(CONFIG_FILE, "player-2fa-action-cancelled");
    public static final ConfigProperty<String> PLAYER_2FA_VERIFY_TIMEOUT = new ConfigProperty<>(CONFIG_FILE, "player-2fa-verify-timeout");
    public static final ConfigProperty<String> PLAYER_2FA_CANNOT_CANCEL_SETUP = new ConfigProperty<>(CONFIG_FILE, "player-2fa-cannot-cancel-setup");
    public static final ConfigProperty<String> PLAYER_2FA_NOT_WAITING_FOR_SETUP = new ConfigProperty<>(CONFIG_FILE, "player-2fa-not-waiting-for-setup");
    public static final ConfigProperty<String> PLAYER_2FA_SETUP_CANCELLED = new ConfigProperty<>(CONFIG_FILE, "player-2fa-setup-cancelled");
}
