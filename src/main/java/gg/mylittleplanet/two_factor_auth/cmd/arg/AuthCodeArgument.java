package gg.mylittleplanet.two_factor_auth.cmd.arg;

import gg.mylittleplanet.commandapi.arguments.CustomArgument;
import gg.mylittleplanet.commandapi.arguments.GreedyStringArgument;
import gg.mylittleplanet.two_factor_auth.config.MLPMessages;
import gg.mylittleplanet.toolkit.utils.ColorUtils;

import java.util.regex.Pattern;

/**
 * Custom argument for handling authentication codes.
 * This argument expects a 6-digit code, which can contain spaces.
 * It throws an exception if the code does not match the expected format.
 */
public class AuthCodeArgument extends CustomArgument<String, String> {
    private static final Pattern SIX_DIGIT_PATTERN = Pattern.compile("\\d{6}");

    public AuthCodeArgument() {
        super(new GreedyStringArgument("code"), info -> {
            // code is always 6 characters long, but can contain spaces
            final String code = info.currentInput().replace(" ", "");
            if (!SIX_DIGIT_PATTERN.matcher(code).matches()) {
                throw CustomArgumentException.fromAdventureComponent(ColorUtils.color(
                        MLPMessages.PLAYER_2FA_INVALID_CODE_FORMAT.getValue()
                ));
            }
            return code;
        });
    }
}
