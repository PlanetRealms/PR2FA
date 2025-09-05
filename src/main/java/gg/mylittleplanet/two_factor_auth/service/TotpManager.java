package gg.mylittleplanet.two_factor_auth.service;

import dev.samstevens.totp.code.*;
import dev.samstevens.totp.exceptions.CodeGenerationException;
import dev.samstevens.totp.exceptions.QrGenerationException;
import dev.samstevens.totp.qr.QrData;
import dev.samstevens.totp.qr.QrGenerator;
import dev.samstevens.totp.qr.ZxingPngQrGenerator;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.secret.SecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import dev.samstevens.totp.time.TimeProvider;
import org.apache.commons.codec.binary.Base64;
import org.jetbrains.annotations.NotNull;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

public class TotpManager {

    // Constants for different authenticator app compatibility
    public static final class Config {
        public static final int DEFAULT_CODE_DIGITS = 6;
        public static final int DEFAULT_TIME_PERIOD = 30;
        public static final HashingAlgorithm DEFAULT_ALGORITHM = HashingAlgorithm.SHA1;
        public static final int RECOVERY_CODE_LENGTH = 8;
        public static final int RECOVERY_CODES_COUNT = 10;
    }

    private final SecureRandom random = new SecureRandom();

    private final SecretGenerator secretGenerator;
    private final QrGenerator qrGenerator;
    private final CodeGenerator codeGenerator;
    private final CodeVerifier codeVerifier;
    private final TimeProvider timeProvider;

    public TotpManager() {
        this.secretGenerator = new DefaultSecretGenerator(16);
        this.qrGenerator = new ZxingPngQrGenerator();
        this.timeProvider = new SystemTimeProvider();
        this.codeGenerator = new DefaultCodeGenerator(Config.DEFAULT_ALGORITHM, Config.DEFAULT_CODE_DIGITS);
        this.codeVerifier = new DefaultCodeVerifier(this.codeGenerator, this.timeProvider);
    }

    /**
     * Generate a new secret for TOTP
     */
    public @NotNull String generateSecret() {
        return secretGenerator.generate();
    }

    /**
     * Generate QR code data URI for authenticator apps
     */
    public @NotNull String generateQrCodeDataUri(final @NotNull String secret,
                                                 final @NotNull String label,
                                                 final @NotNull String issuer) throws QrGenerationException {
        final QrData data = new QrData.Builder()
                .label(label)
                .secret(secret)
                .issuer(issuer)
                .algorithm(Config.DEFAULT_ALGORITHM)
                .digits(Config.DEFAULT_CODE_DIGITS)
                .period(Config.DEFAULT_TIME_PERIOD)
                .build();

        final byte[] qrCodeImage = qrGenerator.generate(data);
        final String base64Image = Base64.encodeBase64String(qrCodeImage);
        return "data:image/png;base64," + base64Image;
    }

    /**
     * Generate QR code as byte array (for Minecraft map conversion)
     */
    public byte @NotNull [] generateQrCodeBytes(final @NotNull String secret,
                                                final @NotNull String label,
                                                final @NotNull String issuer) throws QrGenerationException {
        final QrData data = new QrData.Builder()
                .label(label)
                .secret(secret)
                .issuer(issuer)
                .algorithm(Config.DEFAULT_ALGORITHM)
                .digits(Config.DEFAULT_CODE_DIGITS)
                .period(Config.DEFAULT_TIME_PERIOD)
                .build();

        return qrGenerator.generate(data);
    }

    /**
     * Verify TOTP code with time discrepancy
     */
    public boolean verifyCode(final @NotNull String secret, final @NotNull String code) {
        return codeVerifier.isValidCode(secret, code);
    }

    /**
     * Verify TOTP code with custom time discrepancy
     */
    public boolean verifyCode(final @NotNull String secret, final @NotNull String code, final int discrepancy) {
        final DefaultCodeVerifier customVerifier = new DefaultCodeVerifier(codeGenerator, timeProvider);
        customVerifier.setTimePeriod(Config.DEFAULT_TIME_PERIOD);
        customVerifier.setAllowedTimePeriodDiscrepancy(discrepancy);

        return customVerifier.isValidCode(secret, code);
    }

    /**
     * Generate current TOTP code for testing
     */
    public @NotNull String generateCurrentCode(final @NotNull String secret) throws CodeGenerationException {
        return codeGenerator.generate(secret, timeProvider.getTime());
    }

    /**
     * Generate recovery codes
     */
    public @NotNull List<String> generateRecoveryCodes() {
        final List<String> recoveryCodes = new ArrayList<>();

        for (int i = 0; i < Config.RECOVERY_CODES_COUNT; i++) {
            final StringBuilder code = new StringBuilder();
            for (int j = 0; j < Config.RECOVERY_CODE_LENGTH; j++)
                code.append(random.nextInt(10));
            recoveryCodes.add(code.toString());
        }

        return recoveryCodes;
    }
}