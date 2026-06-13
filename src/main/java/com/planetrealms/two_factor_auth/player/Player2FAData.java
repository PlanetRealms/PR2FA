package com.planetrealms.two_factor_auth.player;

import com.planetrealms.morphia.annotations.Entity;
import com.planetrealms.morphia.annotations.Id;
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
    public static final @NotNull String PERMISSION = "pr.staff.2fa";

    @Id
    private @NotNull UUID playerId;
    private @NotNull String ipAddress;
    private @Nullable String totpSecret;
    private @Nullable List<String> recoveryCodes;
    private @Nullable List<String> usedRecoveryCodes;
    private boolean twoFactorEnabled;
}
