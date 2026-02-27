package gg.mylittleplanet.two_factor_auth.player;

import gg.mylittleplanet.morphia.annotations.Entity;
import gg.mylittleplanet.morphia.annotations.Id;
import lombok.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Represents the two-factor authentication data for a player.
 * This is the data that is then stored in the database.
 */
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PUBLIC)
@Setter
@Getter
@Entity(value = "players.2fa", useDiscriminator = false)
public class Player2FAData {
    public static final @NotNull String PERMISSION = "mlp.staff.2fa";

    @Id
    private @NotNull UUID playerId;
    private @NotNull String ipAddress;
    private @Nullable String totpSecret;
    private @Nullable List<String> recoveryCodes;
    private @Nullable List<String> usedRecoveryCodes;
    private boolean twoFactorEnabled;
}
