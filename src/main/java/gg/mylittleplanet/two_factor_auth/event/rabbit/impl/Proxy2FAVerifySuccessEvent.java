package gg.mylittleplanet.two_factor_auth.event.rabbit.impl;

import gg.mylittleplanet.two_factor_auth.event.rabbit.ProxyEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Event sent to the proxy when a player successfully verifies their 2FA setup.
 * This can be used to unblock certain actions on the proxy after the player has completed 2FA setup.
 */
public class Proxy2FAVerifySuccessEvent extends ProxyEvent {

    @Override
    public @NotNull String getEventId() {
        return "2fa_setup_start";
    }
}
