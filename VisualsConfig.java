package dev.aetherv.visuals;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class VisualsConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("aether-visuals.properties");

    public boolean movementTrail = true;
    public boolean hud = true;
    public boolean softTheme = true;
    public boolean targetAura = true;
    public boolean hitParticles = true;
    public boolean jumpCircle = true;
    public boolean targetRing3d = true;
    public boolean chinaHat = true;
    public boolean orbitingStars = true;
    public boolean damageTint = true;
    public int particleDensity = 2;

    public void load() {
        if (!Files.exists(FILE)) { save(); return; }
        Properties p = new Properties();
        try (InputStream input = Files.newInputStream(FILE)) {
            p.load(input);
            movementTrail = bool(p, "movementTrail", true);
            hud = bool(p, "hud", true);
            softTheme = bool(p, "softTheme", true);
            targetAura = bool(p, "targetAura", true);
            hitParticles = bool(p, "hitParticles", true);
            jumpCircle = bool(p, "jumpCircle", true);
            targetRing3d = bool(p, "targetRing3d", true);
            chinaHat = bool(p, "chinaHat", true);
            orbitingStars = bool(p, "orbitingStars", true);
            damageTint = bool(p, "damageTint", true);
            particleDensity = Math.max(1, Math.min(4, Integer.parseInt(p.getProperty("particleDensity", "2"))));
        } catch (IOException | NumberFormatException ignored) { /* Keep safe defaults. */ }
    }

    private static boolean bool(Properties p, String key, boolean fallback) {
        return Boolean.parseBoolean(p.getProperty(key, Boolean.toString(fallback)));
    }

    public void save() {
        Properties p = new Properties();
        p.setProperty("movementTrail", Boolean.toString(movementTrail));
        p.setProperty("hud", Boolean.toString(hud));
        p.setProperty("softTheme", Boolean.toString(softTheme));
        p.setProperty("targetAura", Boolean.toString(targetAura));
        p.setProperty("hitParticles", Boolean.toString(hitParticles));
        p.setProperty("jumpCircle", Boolean.toString(jumpCircle));
        p.setProperty("targetRing3d", Boolean.toString(targetRing3d));
        p.setProperty("chinaHat", Boolean.toString(chinaHat));
        p.setProperty("orbitingStars", Boolean.toString(orbitingStars));
        p.setProperty("damageTint", Boolean.toString(damageTint));
        p.setProperty("particleDensity", Integer.toString(particleDensity));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) { p.store(output, "Aether Visuals settings"); }
        } catch (IOException ignored) { /* In-memory settings remain usable. */ }
    }
}
