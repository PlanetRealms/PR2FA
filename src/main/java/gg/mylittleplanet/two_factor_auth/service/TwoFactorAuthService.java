package gg.mylittleplanet.two_factor_auth.service;

import dev.samstevens.totp.exceptions.QrGenerationException;
import gg.mylittleplanet.two_factor_auth.player.Player2FAData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Class which is responsible for managing the actual 2FA logic. Generating secrets, verifying codes.
 */
public class TwoFactorAuthService {
    private final @NotNull TotpManager totpManager;
    private final @NotNull String issuerName;
    
    public TwoFactorAuthService(final @NotNull String issuerName) {
        this.totpManager = new TotpManager();
        this.issuerName = issuerName;
    }

    /**
     * Sets up two-factor authentication for a player.
     * Generates a new secret, QR code data URI, and recovery codes.
     *
     * @param playerName The name of the player setting up 2FA.
     * @return A TwoFactorSetupResult containing the secret, QR code data URI, QR code bytes, and recovery codes.
     * @throws QrGenerationException If there is an error generating the QR code.
     */
    public @NotNull TwoFactorSetupResult setupTwoFactor(final @NotNull String playerName) throws QrGenerationException {
        final String secret = totpManager.generateSecret();
        final String qrCodeDataUri = totpManager.generateQrCodeDataUri(secret, playerName, issuerName);
        final byte[] qrCodeBytes = totpManager.generateQrCodeBytes(secret, playerName, issuerName);
        final List<String> recoveryCodes = totpManager.generateRecoveryCodes();
        
        return new TwoFactorSetupResult(secret, qrCodeDataUri, qrCodeBytes, recoveryCodes);
    }

    /**
     * Verifies the provided code against the player's 2FA data.
     * If valid, enables 2FA for the player.
     *
     * @param mfaData The player's 2FA data.
     * @param code The code to verify.
     * @return true if the code is valid and 2FA is enabled, false otherwise.
     */
    public boolean verifyAndEnableTwoFactor(final @NotNull Player2FAData mfaData, final @NotNull String code) {
        if (mfaData.getTotpSecret() == null)
            return false;

        final boolean isValid = totpManager.verifyCode(mfaData.getTotpSecret(), code);
        if (isValid) {
            mfaData.setTwoFactorEnabled(true);
            return true;
        }
        return false;
    }

    /**
     * Verifies the provided TOTP code against the player's 2FA data.
     *
     * @param mfaData The player's 2FA data.
     * @param code The TOTP code to verify.
     * @return true if the code is valid, false otherwise.
     */
    public boolean verifyTotpCode(final @NotNull Player2FAData mfaData, final @NotNull String code) {
        if (!mfaData.isTwoFactorEnabled() || mfaData.getTotpSecret() == null)
            return false;
        
        return totpManager.verifyCode(mfaData.getTotpSecret(), code);
    }

    /**
     * Verifies a recovery code against the player's 2FA data.
     * If valid, marks the recovery code as used.
     *
     * @param mfaData The player's 2FA data.
     * @param recoveryCode The recovery code to verify.
     * @return true if the recovery code is valid and not already used, false otherwise.
     */
    public boolean verifyRecoveryCode(final @NotNull Player2FAData mfaData, final @NotNull String recoveryCode) {
        if (!mfaData.isTwoFactorEnabled() || mfaData.getRecoveryCodes() == null)
            return false;
        
        if (mfaData.getUsedRecoveryCodes().contains(recoveryCode))
            return false; // Already used
        
        if (mfaData.getRecoveryCodes().contains(recoveryCode)) {
            mfaData.getUsedRecoveryCodes().add(recoveryCode);
            return true;
        }
        
        return false;
    }

    /**
     * Disables two-factor authentication for a player.
     * Clears the TOTP secret, recovery codes, and used recovery codes.
     *
     * @param mfaData The player's 2FA data.
     */
    public void disableTwoFactor(final @NotNull Player2FAData mfaData) {
        mfaData.setTwoFactorEnabled(false);
        mfaData.setTotpSecret(null);
        mfaData.setRecoveryCodes(null);
        mfaData.setUsedRecoveryCodes(null);
    }

    /**
     * Regenerates recovery codes for a player.
     * If 2FA is not enabled, returns null.
     *
     * @param mfaData The player's 2FA data.
     * @return A list of new recovery codes, or null if 2FA is not enabled.
     */
    public @Nullable List<String> regenerateRecoveryCodes(final @NotNull Player2FAData mfaData) {
        if (!mfaData.isTwoFactorEnabled()) return null;

        final List<String> newRecoveryCodes = totpManager.generateRecoveryCodes();
        mfaData.setRecoveryCodes(newRecoveryCodes);
        mfaData.setUsedRecoveryCodes(new ArrayList<>());
        
        return newRecoveryCodes;
    }

    /**
     * Gets the count of remaining recovery codes for a player.
     * If 2FA is not enabled or recovery codes are not set, returns 0.
     *
     * @param mfaData The player's 2FA data.
     * @return The count of remaining recovery codes.
     */
    public int getRemainingRecoveryCodesCount(final @NotNull Player2FAData mfaData) {
        if (mfaData.getRecoveryCodes() == null || mfaData.getUsedRecoveryCodes() == null)
            return 0;

        return mfaData.getRecoveryCodes().size() - mfaData.getUsedRecoveryCodes().size();
    }
}