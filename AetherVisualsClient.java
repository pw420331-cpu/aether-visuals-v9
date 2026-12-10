package dev.aetherv.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class AetherVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "aetherv";
    public static final VisualsConfig CONFIG = new VisualsConfig();
    private static KeyBinding openMenu;
    private static boolean wasOnGround = true;
    private static final Map<Integer, Integer> lastHurtAge = new HashMap<>();

    @Override
    public void onInitializeClient() {
        CONFIG.load();
        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aetherv.open_menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.aetherv.general"));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) client.setScreen(new VisualsConfigScreen());
            tickEffects(client);
        });
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> renderHud(MinecraftClient.getInstance(), drawContext));
    }

    private static void tickEffects(MinecraftClient client) {
        if (client.player == null || client.world == null) { lastHurtAge.clear(); return; }
        var player = client.player;
        int density = CONFIG.particleDensity;
        if (CONFIG.chinaHat) emitChinaHat(client, player, density);
        if (CONFIG.orbitingStars) emitOrbitingStars(client, player, density);
        ThreadLocalRandom random = ThreadLocalRandom.current();

        if (CONFIG.movementTrail && player.isOnGround() && !player.isSneaking()
                && player.getVelocity().horizontalLengthSquared() > 0.0025
                && player.age % Math.max(1, 6 - density) == 0) {
            Vec3d velocity = player.getVelocity();
            Vec3d behind = player.getPos().subtract(velocity.normalize().multiply(0.34));
            double spread = density * 0.014;
            client.world.addParticle(ParticleTypes.END_ROD, behind.x, player.getY() + 0.12, behind.z,
                    random.nextDouble(-spread, spread), 0.008, random.nextDouble(-spread, spread));
        }

        if (CONFIG.jumpCircle && !wasOnGround && player.isOnGround()) {
            emitRing(client, player.getX(), player.getY() + 0.06, player.getZ(), 0.78, density * 7,
                    CONFIG.softTheme ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON);
        }
        wasOnGround = player.isOnGround();

        Box scan = player.getBoundingBox().expand(12.0);
        if (CONFIG.targetAura || CONFIG.targetRing3d || CONFIG.hitParticles) {
            int processedTargets = 0;
            for (LivingEntity entity : client.world.getEntitiesByClass(LivingEntity.class, scan,
                    e -> e != player && e.isAlive() && !e.isInvisible())) {
                if (processedTargets++ >= 8) break; // hard cap keeps crowded scenes inexpensive
                if (CONFIG.targetRing3d && entity.age % Math.max(2, 6 - density) == 0) {
                    emitTargetCage(client, entity, density);
                }
                if (CONFIG.targetAura && entity.age % Math.max(2, 7 - density) == 0) {
                    double angle = entity.age * 0.22;
                    double radius = Math.max(0.35, entity.getWidth() * 0.58);
                    double y = entity.getY() + 0.35 + (Math.sin(angle * 0.65) + 1.0) * entity.getHeight() * 0.34;
                    ParticleEffect aura = CONFIG.softTheme ? ParticleTypes.END_ROD : ParticleTypes.ENCHANT;
                    client.world.addParticle(aura, entity.getX() + Math.cos(angle) * radius, y,
                            entity.getZ() + Math.sin(angle) * radius, 0, 0.012, 0);
                }
                if (CONFIG.hitParticles && entity.hurtTime > 0) {
                    int previous = lastHurtAge.getOrDefault(entity.getId(), Integer.MIN_VALUE);
                    if (previous != entity.age) {
                        emitHitBurst(client, entity, density);
                        lastHurtAge.put(entity.getId(), entity.age);
                    }
                }
            }
        }
        if (lastHurtAge.size() > 128) lastHurtAge.clear();
    }


    /** A lightweight, particle-based 3D target marker. No entity is modified. */
    private static void emitTargetCage(MinecraftClient client, LivingEntity entity, int density) {
        int points = 8 + density * 4;
        double radius = Math.max(0.42, entity.getWidth() * 0.62);
        double phase = entity.age * 0.045;
        ParticleEffect particle = CONFIG.softTheme ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON;
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2.0 * i / points + phase;
            double x = entity.getX() + Math.cos(a) * radius;
            double z = entity.getZ() + Math.sin(a) * radius;
            client.world.addParticle(particle, x, entity.getY() + 0.08, z, 0, 0.006, 0);
            client.world.addParticle(particle, x, entity.getBodyY(0.96), z, 0, 0.006, 0);
            if (i % 2 == 0) {
                double y = entity.getY() + entity.getHeight() * (0.18 + 0.64 * (0.5 + 0.5 * Math.sin(phase + a)));
                client.world.addParticle(ParticleTypes.ENCHANT, x, y, z, 0, 0.008, 0);
            }
        }
    }

    /** Decorative floating cone/rim above the local player's head. */
    private static void emitChinaHat(MinecraftClient client, net.minecraft.client.network.ClientPlayerEntity player, int density) {
        if (player.age % Math.max(1, 4 - density / 2) != 0) return;
        int points = 10 + density * 4;
        double radius = 0.68;
        double y = player.getY() + player.getHeight() + 0.18;
        double phase = player.age * 0.035;
        ParticleEffect particle = CONFIG.softTheme ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON;
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2.0 * i / points + phase;
            double x = player.getX() + Math.cos(a) * radius;
            double z = player.getZ() + Math.sin(a) * radius;
            client.world.addParticle(particle, x, y, z, 0, 0.004, 0);
            if (i % 2 == 0) {
                client.world.addParticle(ParticleTypes.ENCHANT,
                        player.getX() + Math.cos(a) * radius * 0.48, y + 0.12,
                        player.getZ() + Math.sin(a) * radius * 0.48, 0, 0.006, 0);
            }
        }
    }

    private static void emitOrbitingStars(MinecraftClient client, net.minecraft.client.network.ClientPlayerEntity player, int density) {
        if (player.age % Math.max(2, 7 - density) != 0) return;
        double angle = player.age * 0.075;
        double radius = 0.82;
        double y = player.getY() + 0.65 + Math.sin(angle * 0.7) * 0.24;
        client.world.addParticle(CONFIG.softTheme ? ParticleTypes.END_ROD : ParticleTypes.ELECTRIC_SPARK,
                player.getX() + Math.cos(angle) * radius, y,
                player.getZ() + Math.sin(angle) * radius, 0, 0.012, 0);
    }

    private static void emitHitBurst(MinecraftClient client, LivingEntity entity, int density) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int count = 3 + density * 2;
        for (int i = 0; i < count; i++) {
            double vx = random.nextDouble(-0.075, 0.075);
            double vy = random.nextDouble(0.025, 0.12);
            double vz = random.nextDouble(-0.075, 0.075);
            client.world.addParticle(CONFIG.softTheme ? ParticleTypes.CRIT : ParticleTypes.ELECTRIC_SPARK,
                    entity.getX() + random.nextDouble(-0.28, 0.28),
                    entity.getBodyY(0.62) + random.nextDouble(-0.18, 0.18),
                    entity.getZ() + random.nextDouble(-0.28, 0.28), vx, vy, vz);
        }
    }

    private static void emitRing(MinecraftClient client, double x, double y, double z, double radius,
                                 int count, ParticleEffect particle) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0 * i / count;
            client.world.addParticle(particle, x + Math.cos(angle) * radius, y,
                    z + Math.sin(angle) * radius, 0, 0.015, 0);
        }
    }

    private static void renderHud(MinecraftClient client, net.minecraft.client.gui.DrawContext context) {
        if (!CONFIG.hud || client.player == null || client.options.hudHidden) return;

        // A crisp, high-contrast HUD: all geometry uses integer GUI coordinates.
        final int x = 12;
        final int y = 12;
        final int width = 224;
        final int height = 68;
        final int accent = CONFIG.softTheme ? 0xFFB69AFF : 0xFF65E6DD;
        final int panel = 0xF5100D1B;
        final int edge = 0xFF51416B;
        final int primary = 0xFFFFFFFF;
        final int secondary = 0xFFD4CDE2;

        if (CONFIG.damageTint && client.player.hurtTime > 0) {
            int alpha = Math.min(42, client.player.hurtTime * 5);
            context.fill(0, 0, context.getScaledWindowWidth(), context.getScaledWindowHeight(),
                    (alpha << 24) | 0x00A34F76);
        }

        // Layered panel, subtle outline and a strong accent rail.
        context.fill(x + 2, y + 2, x + width + 2, y + height + 2, 0x70000000);
        context.fill(x, y, x + width, y + height, panel);
        context.fill(x, y, x + width, y + 1, edge);
        context.fill(x, y + height - 1, x + width, y + height, edge);
        context.fill(x, y, x + 1, y + height, edge);
        context.fill(x + width - 1, y, x + width, y + height, edge);
        context.fill(x, y, x + 4, y + height, accent);

        // Brand and live status.
        context.drawText(client.textRenderer, Text.literal("AETHER"),
                x + 13, y + 9, primary, false);
        context.drawText(client.textRenderer, Text.literal("VISUALS CLIENT"),
                x + 52, y + 10, secondary, false);
        context.fill(x + 13, y + 23, x + width - 13, y + 24, 0xFF40334F);

        int enabled = 0;
        if (CONFIG.targetAura) enabled++;
        if (CONFIG.targetRing3d) enabled++;
        if (CONFIG.hitParticles) enabled++;
        if (CONFIG.jumpCircle) enabled++;
        if (CONFIG.chinaHat) enabled++;
        if (CONFIG.orbitingStars) enabled++;
        if (CONFIG.movementTrail) enabled++;

        String status = enabled == 0 ? "READY  •  NO EFFECTS ACTIVE"
                : "ACTIVE VISUALS  •  " + enabled;
        context.drawText(client.textRenderer, Text.literal(status),
                x + 13, y + 31, accent, false);

        // FPS is separated into its own high-contrast block for quick reading.
        int fps = client.getCurrentFps();
        String fpsValue = fps + " FPS";
        int fpsWidth = client.textRenderer.getWidth(fpsValue);
        context.fill(x + width - fpsWidth - 24, y + 43,
                x + width - 12, y + 59, 0xFF292039);
        context.fill(x + width - fpsWidth - 24, y + 43,
                x + width - 22, y + 59, accent);
        context.drawText(client.textRenderer, Text.literal(fpsValue),
                x + width - fpsWidth - 19, y + 47, primary, false);

        context.drawText(client.textRenderer, Text.literal("DARK PURPLE"),
                x + 13, y + 49, secondary, false);
    }
}
