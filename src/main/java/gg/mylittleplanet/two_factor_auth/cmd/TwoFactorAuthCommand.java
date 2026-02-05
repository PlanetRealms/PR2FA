package gg.mylittleplanet.two_factor_auth.cmd;

import dev.samstevens.totp.exceptions.QrGenerationException;
import gg.mylittleplanet.commandapi.arguments.GreedyStringArgument;
import gg.mylittleplanet.commandapi.arguments.LiteralArgument;
import gg.mylittleplanet.commons.utils.ColorUtils;
import gg.mylittleplanet.protocol.annotation.MLPCommand;
import gg.mylittleplanet.protocol.sound.MLPSounds;
import gg.mylittleplanet.toolkit.command.tree.PaperUsageCommandTree;
import gg.mylittleplanet.toolkit.cooldown.PlayerActionCooldownManager;
import gg.mylittleplanet.toolkit.task.TaskScheduler;
import gg.mylittleplanet.toolkit.task.Tasks;
import gg.mylittleplanet.two_factor_auth.cmd.arg.AuthCodeArgument;
import gg.mylittleplanet.two_factor_auth.config.MLPConfig;
import gg.mylittleplanet.two_factor_auth.config.MLPMessages;
import gg.mylittleplanet.two_factor_auth.event.Player2FASuccessfulSetupEvent;
import gg.mylittleplanet.two_factor_auth.item.QRCodeMapItem;
import gg.mylittleplanet.two_factor_auth.player.Player2FAData;
import gg.mylittleplanet.two_factor_auth.player.Player2FADataManager;
import gg.mylittleplanet.two_factor_auth.service.TwoFactorAuthService;
import gg.mylittleplanet.two_factor_auth.service.TwoFactorSetupResult;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.UUID;
import java.util.logging.Level;

import static gg.mylittleplanet.two_factor_auth.MLP2FA.INSTANCE;

@MLPCommand
public class TwoFactorAuthCommand extends PaperUsageCommandTree {
    private final TwoFactorAuthService twoFactorService = INSTANCE.getTwoFactorAuthService();
    private final Player2FADataManager player2FADataManager = INSTANCE.getPlayer2FADataManager();
    private final TaskScheduler taskScheduler = INSTANCE.getTaskScheduler();
    private final MLPSounds sounds = INSTANCE.getSounds();
    private final PlayerActionCooldownManager cooldownManager = INSTANCE.getPlayerActionCooldownManager();

    public TwoFactorAuthCommand() {
        super("2fa");

        this.then(new LiteralArgument("setup")
                        .executesPlayer((sender, args) -> {
                            if (!this.cooldownManager.addAndHandleActionCooldown(sender, "2fa-setup", 1000))
                                return;

                            final UUID playerId = sender.getUniqueId();

                            taskScheduler.schedule(Tasks.async(INSTANCE, ctx -> {
                                try {
                                    final Player2FAData player2FAData = player2FADataManager.get(playerId);
                                    if (player2FAData != null && player2FAData.isTwoFactorEnabled()) {
                                        sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_ALREADY_SETUP.get()));
                                        sounds.get("player-2fa-already-setup").play(sender);
                                        return;
                                    }

                                    final TwoFactorSetupResult setupResult = twoFactorService.setupTwoFactor(sender.getName());
                                    player2FADataManager.addSetupRequest(playerId, setupResult);

                                    // Convert QR code bytes to BufferedImage
                                    final ByteArrayInputStream inputStream = new ByteArrayInputStream(setupResult.qrCodeBytes());
                                    final BufferedImage qrCodeImage = ImageIO.read(inputStream);

                                    final ItemStack mapItem = QRCodeMapItem.getNew(qrCodeImage, setupResult.secret());

                                    taskScheduler.schedule(Tasks.sync(INSTANCE, ctx2 -> {
                                        // Give the player the map
                                        final PlayerInventory inventory = sender.getInventory();

                                        final int mapSlot = MLPConfig.MAP_SLOT.get();
                                        inventory.setItem(mapSlot, mapItem);
                                        inventory.setHeldItemSlot(mapSlot);

                                        final Location location = sender.getLocation().clone();
                                        location.setPitch(45);

                                        sender.teleportAsync(location);

                                        sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_SETUP_START.get()));
                                        sounds.get("player-2fa-setup-start").play(sender);
                                    }));
                                } catch (QrGenerationException | IOException e) {
                                    sounds.get("player-2fa-failed-to-generate-qr-code").play(sender);
                                    sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_FAILED_TO_GENERATE_QR_CODE.get()));
                                    INSTANCE.getLogger().log(Level.SEVERE, "Failed to generate QR code", e);
                                }
                            }));
                        })
                )
                .then(new LiteralArgument("cancelsetup")
                        .executesPlayer((sender, args) -> {
                            if (!this.cooldownManager.addAndHandleActionCooldown(sender, "2fa-cancel-setup", 1000))
                                return;

                            final UUID playerId = sender.getUniqueId();

                            if (sender.hasPermission(Player2FAData.PERMISSION)) {
                                sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_CANNOT_CANCEL_SETUP.get()));
                                sounds.get("player-2fa-cannot-cancel-setup").play(sender);
                                return;
                            }

                            if (!player2FADataManager.isWaitingForSetup(playerId)) {
                                sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_NOT_WAITING_FOR_SETUP.get()));
                                sounds.get("player-2fa-not-waiting-for-setup").play(sender);
                                return;
                            }

                            player2FADataManager.removeSetupRequest(playerId);
                            // removeQRCodeMapItem(sender);

                            sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_SETUP_CANCELLED.get()));
                            sounds.get("player-2fa-setup-cancelled").play(sender);
                        })
                )
                .thenNestedWithUsage(
                        new LiteralArgument("recovery"),
                        new GreedyStringArgument("recoveryCode")
                                .executesPlayer((sender, args) -> {
                                    if (!this.cooldownManager.addAndHandleActionCooldown(sender, "2fa-recovery", 1000))
                                        return;

                                    taskScheduler.schedule(Tasks.async(INSTANCE, ctx -> {
                                        final UUID playerId = sender.getUniqueId();
                                        String recoveryCode = args.getUnchecked(0);
                                        assert recoveryCode != null;
                                        recoveryCode = recoveryCode.replace(" ", "");

                                        final Player2FAData player2FAData = player2FADataManager.get(playerId);
                                        if (player2FAData == null || !player2FAData.isTwoFactorEnabled()) {
                                            sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_NOT_ENABLED.get()));
                                            sounds.get("player-2fa-not-enabled").play(sender);
                                            return;
                                        }

                                        final boolean success = twoFactorService.verifyRecoveryCode(player2FAData, recoveryCode);
                                        if (success) {
                                            // remove the data and he will need to do the setup again to re-enable 2FA
                                            player2FADataManager.remove(playerId);
                                            player2FADataManager.removeWaitingForVerification(playerId);

                                            sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_RECOVERY_SUCCESS.get()));
                                            sounds.get("player-2fa-recovery-success").play(sender);
                                        } else {
                                            sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_RECOVERY_FAILED.get()));
                                            sounds.get("player-2fa-recovery-failed").play(sender);
                                        }
                                    }));
                                })
                )
                .then(new LiteralArgument("disable")
                        .executesPlayer((sender, args) -> {
                            if (!this.cooldownManager.addAndHandleActionCooldown(sender, "2fa-disable", 1000))
                                return;

                            taskScheduler.schedule(Tasks.async(INSTANCE, ctx -> {
                                final UUID playerId = sender.getUniqueId();

                                final Player2FAData player2FAData = player2FADataManager.get(playerId);
                                if (player2FAData == null || !player2FAData.isTwoFactorEnabled()) {
                                    sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_NOT_ENABLED.get()));
                                    sounds.get("player-2fa-not-enabled").play(sender);
                                    return;
                                }

                                // staff cannot disable 2FA
                                if (sender.hasPermission(Player2FAData.PERMISSION)) {
                                    sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_CANNOT_DISABLE.get()));
                                    sounds.get("player-2fa-cannot-disable").play(sender);
                                    return;
                                }

                                // Disable 2FA
                                twoFactorService.disableTwoFactor(player2FAData);
                                player2FADataManager.saveValue(player2FAData);

                                sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_DISABLED.get()));
                                sounds.get("player-2fa-disabled").play(sender);
                            }));
                        })
                )
                .thenNestedWithUsage(
                        new LiteralArgument("verify"),
                        new AuthCodeArgument()
                                .executesPlayer((sender, args) -> {
                                    if (!this.cooldownManager.addAndHandleActionCooldown(sender, "2fa-verify", 1000))
                                        return;

                                    taskScheduler.schedule(Tasks.async(INSTANCE, ctx -> {
                                        final UUID playerId = sender.getUniqueId();
                                        final String code = args.getUnchecked(0);
                                        assert code != null;

                                        if (player2FADataManager.isWaitingForSetup(playerId)) {
                                            final TwoFactorSetupResult setupResult = player2FADataManager.getSetupRequest(playerId);
                                            assert setupResult != null;

                                            final Player2FAData player2FAData = new Player2FAData(
                                                    playerId,
                                                    sender.getAddress().getAddress().getHostAddress(),
                                                    setupResult.secret(),
                                                    setupResult.recoveryCodes(),
                                                    new ArrayList<>(),
                                                    false
                                            );
                                            if (!twoFactorService.verifyAndEnableTwoFactor(player2FAData, code)) {
                                                sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_INVALID_CODE.get()));
                                                sounds.get("player-2fa-invalid-code").play(sender);
                                                return;
                                            }

                                            player2FADataManager.add(playerId, player2FAData);
                                            player2FADataManager.saveValue(player2FAData);
                                            player2FADataManager.removeSetupRequest(playerId);

                                            sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_SETUP_SUCCESS.get()));
                                            sounds.get("player-2fa-setup-success").play(sender);
                                            new Player2FASuccessfulSetupEvent(playerId, player2FAData).callEvent();
                                            return;
                                        }

                                        final Player2FAData player2FAData = player2FADataManager.getVerificationRequest(playerId);
                                        if (player2FAData == null || !player2FAData.isTwoFactorEnabled()) {
                                            sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_NOT_ENABLED.get()));
                                            sounds.get("player-2fa-not-enabled").play(sender);
                                            return;
                                        }

                                        final boolean success = twoFactorService.verifyTotpCode(player2FAData, code);
                                        if (success) {
                                            player2FAData.setIpAddress(sender.getAddress().getAddress().getHostAddress());
                                            player2FADataManager.saveValue(player2FAData);

                                            sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_VERIFY_SUCCESS.get()));
                                            sounds.get("player-2fa-verify-success").play(sender);
                                            player2FADataManager.removeWaitingForVerification(playerId);
                                        } else {
                                            sender.sendMessage(ColorUtils.color(MLPMessages.PLAYER_2FA_INVALID_CODE.get()));
                                            sounds.get("player-2fa-invalid-code").play(sender);
                                        }
                                    }));
                                })
                )
                .register();
    }
}
