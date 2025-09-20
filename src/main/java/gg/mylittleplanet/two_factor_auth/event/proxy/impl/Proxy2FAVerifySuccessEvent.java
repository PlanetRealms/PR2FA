package gg.mylittleplanet.two_factor_auth.event.proxy.impl;

import gg.mylittleplanet.two_factor_auth.event.proxy.ProxyEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Event sent to the proxy when a player successfully verifies their 2FA setup.
 * This can be used to unblock certain actions on the proxy after the player has completed 2FA setup.
 */
@RequiredArgsConstructor
@Getter
public class Proxy2FAVerifySuccessEvent extends ProxyEvent {
    private final @NotNull UUID playerId;

    @Override
    public @NotNull String getEventId() {
        return "2fa_verify_success";
    }
}
