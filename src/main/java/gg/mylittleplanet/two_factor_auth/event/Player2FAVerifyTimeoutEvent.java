package gg.mylittleplanet.two_factor_auth.event;

import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * This event is called when a player's two-factor authentication verification times out.
 */
@Getter
public class Player2FAVerifyTimeoutEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final @NotNull UUID playerId;

    public Player2FAVerifyTimeoutEvent(@NotNull UUID playerId) {
        super(!Bukkit.isPrimaryThread());
        this.playerId = playerId;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
