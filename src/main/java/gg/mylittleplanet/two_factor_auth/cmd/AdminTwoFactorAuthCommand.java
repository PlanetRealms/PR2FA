package gg.mylittleplanet.two_factor_auth.cmd;

import gg.mylittleplanet.commandapi.CommandAPICommand;
import gg.mylittleplanet.toolkit.task.TaskScheduler;
import gg.mylittleplanet.two_factor_auth.config.MLPConfig;
import gg.mylittleplanet.two_factor_auth.config.MLPMessages;
import gg.mylittleplanet.two_factor_auth.config.MLPSounds;
import gg.mylittleplanet.two_factor_auth.player.Player2FADataManager;
import gg.mylittleplanet.two_factor_auth.service.TwoFactorAuthService;

import static gg.mylittleplanet.two_factor_auth.MLP2FA.INSTANCE;

public class AdminTwoFactorAuthCommand extends CommandAPICommand {
    private final TwoFactorAuthService twoFactorService = INSTANCE.getTwoFactorAuthService();
    private final Player2FADataManager player2FADataManager = INSTANCE.getPlayer2FADataManager();
    private final TaskScheduler taskScheduler = INSTANCE.getTaskScheduler();
    private final MLPSounds sounds = INSTANCE.getSounds();

    public AdminTwoFactorAuthCommand() {
        super("admin2fa");

        this.withPermission("mlp.admin.command.admin2fa")
                .withSubcommand(new CommandAPICommand("reload")
                        .executes((sender, args) -> {
                            MLPConfig.INSTANCE.reload();
                            MLPMessages.INSTANCE.reload();
                            INSTANCE.getSounds().reload(true);
                        })
                )
                .register();
    }
}
