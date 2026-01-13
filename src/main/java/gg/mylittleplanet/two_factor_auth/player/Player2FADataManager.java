package gg.mylittleplanet.two_factor_auth.player;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import gg.mylittleplanet.commons.mongo.MongoDataMapManager;
import gg.mylittleplanet.morphia.Datastore;
import gg.mylittleplanet.protocol.event.proxy.two_factor_auth.Upstream2FAVerifyStartEvent;
import gg.mylittleplanet.protocol.event.proxy.two_factor_auth.Upstream2FAVerifySuccessEvent;
import gg.mylittleplanet.toolkit.task.Tasks;
import gg.mylittleplanet.two_factor_auth.MLP2FA;
import gg.mylittleplanet.two_factor_auth.event.Player2FAVerifyTimeoutEvent;
import gg.mylittleplanet.two_factor_auth.service.TwoFactorSetupResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.UUID;

/**
 * Holds the two-factor authentication data for players based on their UUID.
 * This only caches the values for a short time when they are needed (on the player join or 2FA setup).
 * Then for the rest of his stay, they are not cached.
 */
public class Player2FADataManager extends MongoDataMapManager<UUID, Player2FAData> {
    private static final String PROXY_SERVER_ID = "proxy";
    private final Cache<UUID, TwoFactorSetupResult> setupCache = CacheBuilder.newBuilder()
            .build();
    private final Cache<UUID, Player2FAData> waitingForVerificationCache = CacheBuilder.newBuilder()
            .expireAfterWrite(Duration.ofMinutes(5))
            .removalListener(notification -> {
                if (notification.wasEvicted() && notification.getValue() instanceof Player2FAData data) {
                    new Player2FAVerifyTimeoutEvent(data.getPlayerId());
                }
            })
            .build();
    private final MLP2FA plugin;

    public Player2FADataManager(@NotNull MLP2FA plugin,
                                @NotNull Datastore datastore
    ) {
        super(
                CacheBuilder.newBuilder()
                        .expireAfterWrite(Duration.ofMinutes(5))
                        .removalListener(listener -> {
                            // When a player is removed from the cache, save it to the database
                            if (listener.wasEvicted() && listener.getValue() instanceof Player2FAData data) {
                                plugin.getTaskScheduler().schedule(Tasks.async(plugin, ctx -> {
                                    final Player2FADataManager manager = plugin.getPlayer2FADataManager();
                                    manager.saveValue(data);
                                }));
                            }
                        })
                        .build(),
                datastore,
                Player2FAData.class,
                uuid -> uuid // UUID is already the Morphia @Id
        );

        this.plugin = plugin;
    }

    /**
     * Adds a setup request for a player.
     * This is used when the player requests to set up two-factor authentication.
     *
     * @param playerId      The UUID of the player.
     * @param setupResult   The result of the setup request containing necessary data.
     */
    public void addSetupRequest(@NotNull UUID playerId, @NotNull TwoFactorSetupResult setupResult) {
        setupCache.put(playerId, setupResult);

        // block velocity commands
        plugin.getProxyEventBus().postToServer(new Upstream2FAVerifyStartEvent(playerId), PROXY_SERVER_ID);
    }

    /**
     * Retrieves the setup request for a player.
     * This is used to check if a player is currently setting up two-factor authentication.
     *
     * @param playerId The UUID of the player.
     * @return The setup result if it exists, otherwise null.
     */
    public @Nullable TwoFactorSetupResult getSetupRequest(@NotNull UUID playerId) {
        return setupCache.getIfPresent(playerId);
    }

    /**
     * Removes the setup request for a player.
     * This is used when the player completes or cancels the setup process.
     *
     * @param playerId The UUID of the player.
     */
    public void removeSetupRequest(@NotNull UUID playerId) {
        setupCache.invalidate(playerId);

        // unblock velocity commands
        plugin.getProxyEventBus().postToServer(new Upstream2FAVerifySuccessEvent(playerId), PROXY_SERVER_ID);
    }

    /**
     * Adds a verification request for a player.
     * This is used when the player needs to verify their two-factor authentication setup.
     *
     * @param playerId The UUID of the player.
     * @param data     The Player2FAData containing the verification details.
     */
    public void addVerificationRequest(@NotNull UUID playerId, @NotNull Player2FAData data) {
        waitingForVerificationCache.put(playerId, data);

        // block velocity commands
        plugin.getProxyEventBus().postToServer(new Upstream2FAVerifyStartEvent(playerId), PROXY_SERVER_ID);
    }

    /**
     * Retrieves the verification request for a player.
     * This is used to check if a player is currently waiting for two-factor authentication verification.
     *
     * @param playerId The UUID of the player.
     * @return The Player2FAData if it exists, otherwise null.
     */
    public @Nullable Player2FAData getVerificationRequest(@NotNull UUID playerId) {
        return waitingForVerificationCache.getIfPresent(playerId);
    }

    /**
     * Checks if a player is waiting for verification or setup.
     * This is used to determine if the player is currently in the process of setting up or verifying two-factor authentication.
     *
     * @param playerId The UUID of the player.
     * @return true if the player is waiting for verification or setup, false otherwise.
     */
    public boolean isWaitingForVerificationOrSetup(@NotNull UUID playerId) {
        return waitingForVerificationCache.getIfPresent(playerId) != null
                || setupCache.getIfPresent(playerId) != null;
    }

    /**
     * Checks if a player is waiting for setup.
     * This is used to determine if the player is currently in the process of setting up two-factor authentication.
     *
     * @param playerId The UUID of the player.
     * @return true if the player is waiting for setup, false otherwise.
     */
    public boolean isWaitingForSetup(@NotNull UUID playerId) {
        return setupCache.getIfPresent(playerId) != null;
    }

    /**
     * Removes a player from the waiting for verification cache.
     * This is used when the player completes or cancels the verification process.
     *
     * @param playerId The UUID of the player.
     */
    public void removeWaitingForVerification(@NotNull UUID playerId) {
        waitingForVerificationCache.invalidate(playerId);

        // unblock velocity commands
        plugin.getProxyEventBus().postToServer(new Upstream2FAVerifySuccessEvent(playerId), PROXY_SERVER_ID);
    }

    @Override
    public void scheduleSaving(@NotNull Runnable saveAction) {
        // no scheduling needed, we save immediately on every new value
    }

    @Override
    protected @NotNull UUID extractKeyFromValue(@NotNull Player2FAData value) {
        return value.getPlayerId();
    }
}
