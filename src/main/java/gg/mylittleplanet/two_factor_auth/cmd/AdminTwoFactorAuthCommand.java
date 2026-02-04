package gg.mylittleplanet.two_factor_auth.cmd;

import gg.mylittleplanet.commandapi.arguments.LiteralArgument;
import gg.mylittleplanet.commons.utils.ColorUtils;
import gg.mylittleplanet.protocol.annotation.MLPCommand;
import gg.mylittleplanet.toolkit.command.tree.PaperUsageCommandTree;
import gg.mylittleplanet.toolkit.config.ConfigPropertyClass;
import gg.mylittleplanet.two_factor_auth.config.MLPConfig;
import gg.mylittleplanet.two_factor_auth.config.MLPMessages;

import static gg.mylittleplanet.two_factor_auth.MLP2FA.INSTANCE;

@MLPCommand
public class AdminTwoFactorAuthCommand extends PaperUsageCommandTree {

    public AdminTwoFactorAuthCommand() {
        super("admin2fa");

        this.withPermission("mlp.admin.command.admin2fa")
                .then(new LiteralArgument("reload")
                        .executes((sender, args) -> {
                            INSTANCE.getRegisteredConfigs().values().forEach(ConfigPropertyClass::reload);
                            INSTANCE.getSounds().reload(true);

                            sender.sendMessage(ColorUtils.color("<green>2FA plugin configuration and messages reloaded successfully."));
                        })
                )
                .register();
    }
}
