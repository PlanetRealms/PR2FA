package gg.mylittleplanet.two_factor_auth.event;

import gg.mylittleplanet.two_factor_auth.player.Player2FAData;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * This event is called when a player successfully sets up two-factor authentication.
 */
@Getter
public class Player2FASuccessfulSetupEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final @NotNull UUID playerId;
    private final @NotNull Player2FAData data;

    public Player2FASuccessfulSetupEvent(@NotNull UUID playerId, @NotNull Player2FAData data) {
        super(!Bukkit.isPrimaryThread());
        this.playerId = playerId;
        this.data = data;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }
}
