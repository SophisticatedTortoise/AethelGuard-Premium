package me.aethelster.aethelguard;

import org.bukkit.Bukkit;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;

import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CustomHeadUtil {
    private static final Pattern TEXTURE_URL_PATTERN =
            Pattern.compile("https?://textures\\.minecraft\\.net/texture/[A-Za-z0-9]+");

    private CustomHeadUtil() {
    }

    public static void applyTexture(SkullMeta meta, String value) {
        String textureUrl = textureUrl(value);
        if (textureUrl.isBlank()) return;

        try {
            PlayerProfile profile = Bukkit.createPlayerProfile(UUID.nameUUIDFromBytes(value.getBytes(StandardCharsets.UTF_8)));
            URL url = URI.create(textureUrl).toURL();
            profile.getTextures().setSkin(url);
            meta.setOwnerProfile(profile);
        } catch (Exception ignored) {
        }
    }

    private static String textureUrl(String base64) {
        if (base64 == null || base64.isBlank()) return "";
        try {
            String decoded = new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
            Matcher matcher = TEXTURE_URL_PATTERN.matcher(decoded);
            return matcher.find() ? matcher.group() : "";
        } catch (IllegalArgumentException ignored) {
            return "";
        }
    }
}
