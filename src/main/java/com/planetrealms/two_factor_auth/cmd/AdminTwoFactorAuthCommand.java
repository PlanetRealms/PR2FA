package com.planetrealms.two_factor_auth.cmd;

import com.planetrealms.commandapi.arguments.LiteralArgument;
import com.planetrealms.commons.utils.ColorUtils;
import com.planetrealms.protocol.annotation.PRCommand;
import com.planetrealms.toolkit.command.tree.PaperUsageCommandTree;
import com.planetrealms.toolkit.config.ConfigPropertyClass;

import static com.planetrealms.two_factor_auth.PR2FA.INSTANCE;

@PRCommand
public class AdminTwoFactorAuthCommand extends PaperUsageCommandTree {

    public AdminTwoFactorAuthCommand() {
        super("admin2fa");

        this.withPermission("pr.admin.command.admin2fa")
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
