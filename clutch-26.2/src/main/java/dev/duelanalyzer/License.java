package dev.duelanalyzer;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

/** Per-account license: the key is an Ed25519 signature of the Minecraft account id. */
public final class License {
    private static final String PUBLIC_KEY = "MCowBQYDK2VwAyEACn9BJd02xGmjIiDbd2Wr8XAplxu86mAHO6xLnx58xnk=";

    private static String stored = null;
    private static boolean ok = false;
    private static boolean checked = false;
    private static boolean loaded = false;

    private License() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("duelanalyzer").resolve("license.txt");
    }

    /** The player's account id (UUID without dashes), or "" when not known yet. */
    public static String playerId() {
        try {
            UUID u = Minecraft.getInstance().getUser().getProfileId();
            return u == null ? "" : u.toString().replace("-", "").toLowerCase(Locale.ROOT);
        } catch (Throwable t) {
            return "";
        }
    }

    public static boolean verify(String key, String id) {
        if (key == null || id == null || id.isEmpty()) return false;
        try {
            byte[] sig = Base64.getUrlDecoder().decode(key.trim());
            PublicKey pk = KeyFactory.getInstance("Ed25519")
                    .generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(PUBLIC_KEY)));
            Signature s = Signature.getInstance("Ed25519");
            s.initVerify(pk);
            s.update(id.getBytes(StandardCharsets.UTF_8));
            return s.verify(sig);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean valid() {
        if (ok) return true;
        if (!loaded) {
            loaded = true;
            try {
                Path f = file();
                if (Files.exists(f)) stored = Files.readString(f, StandardCharsets.UTF_8).trim();
            } catch (Throwable t) {
                stored = null;
            }
        }
        if (stored == null || stored.isEmpty() || checked) return false;
        String id = playerId();
        if (id.isEmpty()) return false;
        checked = true;
        ok = verify(stored, id);
        return ok;
    }

    /** Called by /clutch key <key>. Returns true and saves the key when it is valid for this account. */
    public static boolean activate(String key) {
        String id = playerId();
        if (!verify(key, id)) return false;
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), key.trim(), StandardCharsets.UTF_8);
        } catch (Throwable ignored) {
        }
        stored = key.trim();
        ok = true;
        checked = true;
        loaded = true;
        return true;
    }
}
