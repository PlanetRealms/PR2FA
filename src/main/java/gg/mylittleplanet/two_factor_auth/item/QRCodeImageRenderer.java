package gg.mylittleplanet.two_factor_auth.item;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;
import org.bukkit.map.MinecraftFont;
import org.jetbrains.annotations.NotNull;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.lang.ref.SoftReference;

/**
 * Renders a QR code (BufferedImage) and a code string directly onto a Minecraft map.
 */
public class QRCodeImageRenderer extends MapRenderer {
    private final SoftReference<BufferedImage> cacheImage;
    private final String codeText;
    private boolean hasRendered = false;

    /**
     * @param bufferedImage QR code image
     * @param codeText The string (code) to render at the bottom of the map
     */
    public QRCodeImageRenderer(@NotNull BufferedImage bufferedImage, @NotNull String codeText) {
        this.cacheImage = new SoftReference<>(resize(bufferedImage, new Dimension(128, 128)));
        this.codeText = codeText;
    }

    @Override
    public void render(@NotNull MapView view, @NotNull MapCanvas canvas, @NotNull Player player) {
        if (this.hasRendered)
            return;

        BufferedImage img = this.cacheImage.get();
        if (img != null) {
            // Draw QR code at the top
            canvas.drawImage(0, 0, img);

            canvas.drawText(8, 2, MinecraftFont.Font, "2FA Setup");

            // Draw the code text at the bottom of the QR code
            // Assuming the QR code image has some padding at the bottom
            canvas.drawText(8, img.getHeight() - 10, MinecraftFont.Font, codeText);

            this.hasRendered = true;
        } else {
            player.sendMessage(Component.text(
                    "Attempted to render the image, but the cached image was null!",
                    NamedTextColor.RED));
            this.hasRendered = true;
        }
    }


    /**
     * Scales the image to the specified size.
     */
    private BufferedImage resize(BufferedImage image, Dimension size) {
        BufferedImage resized = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = resized.createGraphics();
        g.drawImage(image, 0, 0, size.width, size.height, null);
        g.dispose();
        return resized;
    }
}