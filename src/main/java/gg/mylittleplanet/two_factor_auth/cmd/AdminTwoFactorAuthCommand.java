package gg.mylittleplanet.two_factor_auth.cmd;

import gg.mylittleplanet.commandapi.arguments.LiteralArgument;
import gg.mylittleplanet.toolkit.command.tree.PaperUsageCommandTree;
import gg.mylittleplanet.two_factor_auth.config.MLPConfig;
import gg.mylittleplanet.two_factor_auth.config.MLPMessages;

import static gg.mylittleplanet.two_factor_auth.MLP2FA.INSTANCE;

public class AdminTwoFactorAuthCommand extends PaperUsageCommandTree {

    public AdminTwoFactorAuthCommand() {
        super("admin2fa");

        this.withPermission("mlp.admin.command.admin2fa")
                .then(new LiteralArgument("reload")
                        .executes((sender, args) -> {
                            MLPConfig.INSTANCE.reload();
                            MLPMessages.INSTANCE.reload();
                            INSTANCE.getSounds().reload(true);
                        })
                )
                .register();
    }
}
