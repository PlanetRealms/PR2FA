package gg.mylittleplanet.two_factor_auth.player;

import gg.mylittleplanet.commons.utils.ColorUtils;
import gg.mylittleplanet.protocol.annotation.MLPListener;
import gg.mylittleplanet.toolkit.messaging_channel.PluginMessagingChannel;
import gg.mylittleplanet.toolkit.task.TaskScheduler;
import gg.mylittleplanet.toolkit.task.Tasks;
import gg.mylittleplanet.two_factor_auth.config.MLPMessages;
import gg.mylittleplanet.two_factor_auth.event.Player2FASuccessfulSetupEvent;
import gg.mylittleplanet.two_factor_auth.event.Player2FAVerifyTimeoutEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.player.*;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static gg.mylittleplanet.two_factor_auth.MLP2FA.INSTANCE;
import static gg.mylittleplanet.two_factor_auth.item.QRCodeMapItem.removeQRCodeMapItem;
import static gg.mylittleplanet.two_factor_auth.player.Player2FAData.PERMISSION;

/**
 * Listener for player events related to two-factor authentication (2FA).
 * Blocks player actions if they are waiting for 2FA verification or setup.
 */
@MLPListener
public class Player2FAListener implements Listener {
    private final PluginMessagingChannel pluginMessagingChannel = INSTANCE.getPluginMessagingChannel();
    private final Player2FADataManager player2FADataManager = INSTANCE.getPlayer2FADataManager();
    private final TaskScheduler taskScheduler = INSTANCE.getTaskScheduler();

    public Player2FAListener() {
        Bukkit.getPluginManager().registerEvents(this, INSTANCE);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    private void onPlayerJoin(PlayerJoinEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();

        taskScheduler.schedule(Tasks.async(INSTANCE, ctx -> {
            final Player2FAData player2FAData = player2FADataManager.get(playerId);
            if (player2FAData == null) {
                if (player.hasPermission(PERMISSION)) {
                    taskScheduler.schedule(Tasks.sync(INSTANCE, ctx1 ->
                            player.performCommand("2fa setup")
                    ));
                }
                return;
            }

            // staff is required to have MFA enabled
            if (!player2FAData.isTwoFactorEnabled() && !player.hasPermission(PERMISSION)) return;

            if (player2FAData.getIpAddress().equals(player.getAddress().getAddress().getHostAddress())) return;

            player2FADataManager.addVerificationRequest(playerId, player2FAData);
            this.pleaseVerifyAction(player, null);
        }));
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    private void onPlayerQuit(PlayerQuitEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();

        player2FADataManager.removeWaitingForVerification(playerId);
        player2FADataManager.removeSetupRequest(playerId);
        player2FADataManager.removeFromCache(playerId);

        removeQRCodeMapItem(player);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onPlayerMove(PlayerMoveEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

        this.pleaseVerifyAction(player, event);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onBlockBreak(BlockBreakEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

        this.pleaseVerifyAction(player, event);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onBlockPlace(BlockPlaceEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

        this.pleaseVerifyAction(player, event);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onPlayerChat(PlayerChatEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

        this.pleaseVerifyAction(player, event);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onItemDrop(PlayerDropItemEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

        this.pleaseVerifyAction(player, event);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        final UUID playerId = player.getUniqueId();
        if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

        this.pleaseVerifyAction(player, event);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            final UUID playerId = player.getUniqueId();
            if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

            this.pleaseVerifyAction(player, event);
        } else if (event.getDamageSource().getCausingEntity() instanceof Player player) {
            final UUID playerId = player.getUniqueId();
            if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

            this.pleaseVerifyAction(player, event);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player) {
            final UUID playerId = player.getUniqueId();
            if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

            this.pleaseVerifyAction(player, event);
        } else if (event.getEntity() instanceof Player player) {
            final UUID playerId = player.getUniqueId();
            if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

            this.pleaseVerifyAction(player, event);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onInventoryClick(InventoryClickEvent event) {
        final HumanEntity entity = event.getWhoClicked();
        final UUID playerId = entity.getUniqueId();
        if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

        this.pleaseVerifyAction(entity, event);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onItemMove(InventoryMoveItemEvent event) {
        if (!(event.getInitiator().getHolder() instanceof Player player)) return;
        final UUID playerId = player.getUniqueId();
        if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

        this.pleaseVerifyAction(player, event);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onCommand(PlayerCommandPreprocessEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

        if (event.getMessage().startsWith("/2fa")) {
            // Allow 2FA commands to be executed without verification
            return;
        }

        this.pleaseVerifyAction(player, event);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onInteract(PlayerInteractEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

        this.pleaseVerifyAction(player, event);
    }
    
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onSlotChange(PlayerItemHeldEvent event) {
        final Player player = event.getPlayer();
        final UUID playerId = player.getUniqueId();
        if (!player2FADataManager.isWaitingForVerificationOrSetup(playerId)) return;

        this.pleaseVerifyAction(player, event);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onPlayer2FAVerifyTimeout(Player2FAVerifyTimeoutEvent event) {
        final UUID playerId = event.getPlayerId();

        final Player player = Bukkit.getPlayer(playerId);
        if (player != null && player.isOnline()) {
            pluginMessagingChannel.kickPlayer(
                    player,
                    player.getName(),
                    ColorUtils.color(MLPMessages.PLAYER_2FA_VERIFY_TIMEOUT.get())
            );
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    private void onPlayer2FASuccessfulSetup(Player2FASuccessfulSetupEvent event) {
        final Player player = Bukkit.getPlayer(event.getPlayerId());
        if (player != null && player.isOnline()) {
            // message and sound is already handled in the command
            removeQRCodeMapItem(player);
            this.printRecoveryCodes(player, event.getData().getRecoveryCodes());
        }
    }

    private void printRecoveryCodes(Player player, List<String> recoveryCodes) {
        final List<Component> codesComponents = new ArrayList<>();
        final String codeEntry = MLPMessages.PLAYER_2FA_RECOVERY_CODES_LIST_ENTRY.get();

        for (String code : recoveryCodes) {
            codesComponents.add(ColorUtils.color(
                    codeEntry,
                    Placeholder.parsed("code", code)
            ));
        }

        final Component joinedCodeEntries = Component.join(JoinConfiguration.newlines(), codesComponents);

        final Component finalMsg = ColorUtils.color(
                MLPMessages.PLAYER_2FA_RECOVERY_CODES_LIST.get(),
                Placeholder.component("code_list", joinedCodeEntries),
                Placeholder.parsed("all_codes", String.join(" ", recoveryCodes))
        );
        player.sendMessage(finalMsg);
    }

    private void pleaseVerifyAction(HumanEntity player, @Nullable Cancellable cancellable) {
        if (cancellable != null)
            cancellable.setCancelled(true);

        player.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_ACTION_CANCELLED.get()));
    }
}
