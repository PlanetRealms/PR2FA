package gg.mylittleplanet.two_factor_auth.event.rabbit.impl;

import gg.mylittleplanet.two_factor_auth.event.rabbit.ProxyEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Event sent to the proxy when a player starts the 2FA setup process.
 * This can be used to block certain actions on the proxy while the player is setting up 2FA.
 */
public class Proxy2FAVerifyStartEvent extends ProxyEvent {

    @Override
    public @NotNull String getEventId() {
        return "2fa_setup_start";
    }
}
