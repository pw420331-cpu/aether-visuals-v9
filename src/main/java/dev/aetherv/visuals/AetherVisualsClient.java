
package dev.aetherv.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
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

    private static final int MINT = 0x75E0C1;
    private static final int MINT_LIGHT = 0xB5F5E3;
    private static final int MINT_DARK = 0x39B99B;

    private static DustParticleEffect dust(int color, float scale) {
        return new DustParticleEffect(
                new Vector3f(
                        ((color >> 16) & 255) / 255.0f,
                        ((color >> 8) & 255) / 255.0f,
                        (color & 255) / 255.0f
                ),
                scale
        );
    }

    private static DustParticleEffect mint(float scale) {
        return dust(MINT, scale);
    }

    private static DustParticleEffect lightMint(float scale) {
        return dust(MINT_LIGHT, scale);
    }

    private static DustParticleEffect darkMint(float scale) {
        return dust(MINT_DARK, scale);
    }

    private static int density() {
        return Math.max(1, Math.min(5, CONFIG.particleDensity));
    }

    @Override
    public void onInitializeClient() {
        CONFIG.load();

        openMenu = KeyBindingHelper.registerKeyBinding(
                new KeyBinding(
                        "key.aetherv.open_menu",
                        InputUtil.Type.KEYSYM,
                        GLFW.GLFW_KEY_RIGHT_SHIFT,
                        "category.aetherv.general"
                )
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                client.setScreen(new VisualsConfigScreen());
            }

            tickEffects(client);
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) ->
                renderHud(MinecraftClient.getInstance(), drawContext));
    }

    private static void tickEffects(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            lastHurtAge.clear();
            return;
        }

        ClientPlayerEntity player = client.player;
        int d = density();

        if (CONFIG.chinaHat) {
            emitChinaHat(client, player, d);
        }

        if (CONFIG.orbitingStars) {
            emitOrbitingStars(client, player, d);
        }

        if (CONFIG.movementTrail) {
            emitFootstepEffect(client, player, d);
        }

        // Landing animation
        if (CONFIG.jumpCircle && !wasOnGround && player.isOnGround()) {
            emitLandingEffect(client, player, d);
        }

        wasOnGround = player.isOnGround();

        Box scan = player.getBoundingBox().expand(12.0);

        if (CONFIG.targetAura || CONFIG.targetRing3d || CONFIG.hitParticles) {

            int processedTargets = 0;

            for (LivingEntity entity : client.world.getEntitiesByClass(
                    LivingEntity.class,
                    scan,
                    e -> e != player && e.isAlive() && !e.isInvisible())) {

                if (processedTargets++ >= 8) {
                    break;
                }

                if (CONFIG.targetAura) {
                    emitTargetAura(client, entity, d);
                }

                if (CONFIG.targetRing3d) {
                    emitTargetGeometry(client, entity, d);
                }

                if (CONFIG.hitParticles && entity.hurtTime > 0) {
                    int previous = lastHurtAge.getOrDefault(
                            entity.getId(),
                            Integer.MIN_VALUE
                    );

                    if (previous != entity.age) {
                        emitHitEffect(client, entity, d);
                        lastHurtAge.put(entity.getId(), entity.age);
                    }
                }
            }
        }

        if (lastHurtAge.size() > 128) {
            lastHurtAge.clear();
        }
    }

    // =========================================================
    // MOVEMENT - FOOTSTEP SPARKLES
    // =========================================================

    private static void emitFootstepEffect(
            MinecraftClient client,
            ClientPlayerEntity player,
            int d) {

        if (!player.isOnGround()
                || player.isSneaking()
                || player.getVelocity().horizontalLengthSquared() < 0.008) {
            return;
        }

        if (player.age % Math.max(3, 8 - d) != 0) {
            return;
        }

        ThreadLocalRandom random = ThreadLocalRandom.current();

        double side = random.nextBoolean() ? 0.16 : -0.16;

        double yaw = Math.toRadians(player.getYaw());

        double offsetX = Math.cos(yaw) * side;
        double offsetZ = Math.sin(yaw) * side;

        double x = player.getX() + offsetX;
        double z = player.getZ() + offsetZ;
        double y = player.getY() + 0.08;

        // Small footstep cluster instead of a continuous trail.
        for (int i = 0; i < d + 2; i++) {
            double px = x + random.nextDouble(-0.13, 0.13);
            double pz = z + random.nextDouble(-0.13, 0.13);

            client.world.addParticle(
                    i % 2 == 0 ? lightMint(0.65f) : mint(0.48f),
                    px,
                    y + random.nextDouble(0.0, 0.08),
                    pz,
                    random.nextDouble(-0.008, 0.008),
                    0.008,
                    random.nextDouble(-0.008, 0.008)
            );
        }
    }

    // =========================================================
    // JUMP CIRCLE - DOUBLE LANDING PULSE
    // =========================================================

    private static void emitLandingEffect(
            MinecraftClient client,
            ClientPlayerEntity player,
            int d) {

        double x = player.getX();
        double y = player.getY() + 0.055;
        double z = player.getZ();

        emitExpandingRing(client, x, y, z, 0.55, 14 + d * 3);
        emitExpandingRing(client, x, y + 0.012, z, 0.88, 18 + d * 3);

        ThreadLocalRandom random = ThreadLocalRandom.current();

        for (int i = 0; i < d * 3; i++) {
            double angle = random.nextDouble(Math.PI * 2.0);
            double radius = random.nextDouble(0.15, 0.65);

            client.world.addParticle(
                    lightMint(0.65f),
                    x + Math.cos(angle) * radius,
                    y + 0.04,
                    z + Math.sin(angle) * radius,
                    Math.cos(angle) * 0.012,
                    0.035,
                    Math.sin(angle) * 0.012
            );
        }
    }

    private static void emitExpandingRing(
            MinecraftClient client,
            double x,
            double y,
            double z,
            double radius,
            int points) {

        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0 * i / points;

            double dx = Math.cos(angle);
            double dz = Math.sin(angle);

            client.world.addParticle(
                    mint(0.68f),
                    x + dx * radius,
                    y,
                    z + dz * radius,
                    dx * 0.018,
                    0.012,
                    dz * 0.018
            );
        }
    }

    // =========================================================
    // TARGET AURA - DOUBLE HELIX
    // =========================================================

    private static void emitTargetAura(
            MinecraftClient client,
            LivingEntity entity,
            int d) {

        if (entity.age % Math.max(1, 6 - d) != 0) {
            return;
        }

        double phase = entity.age * 0.12;
        double radius = Math.max(0.40, entity.getWidth() * 0.60);

        for (int i = 0; i < 2; i++) {
            double angle = phase + i * Math.PI;

            double height = 0.18
                    + (0.5 + 0.5 * Math.sin(phase * 0.7 + i * Math.PI))
                    * entity.getHeight() * 0.76;

            double x = entity.getX() + Math.cos(angle) * radius;
            double z = entity.getZ() + Math.sin(angle) * radius;

            client.world.addParticle(
                    i == 0 ? lightMint(0.85f) : mint(0.68f),
                    x,
                    entity.getY() + height,
                    z,
                    0,
                    0.014,
                    0
            );
        }

        // Tiny secondary sparkle.
        if (entity.age % 4 == 0) {
            double angle = -phase * 0.72;
            double innerRadius = radius * 0.52;

            client.world.addParticle(
                    ParticleTypes.ENCHANT,
                    entity.getX() + Math.cos(angle) * innerRadius,
                    entity.getY() + entity.getHeight() * 0.52,
                    entity.getZ() + Math.sin(angle) * innerRadius,
                    0,
                    0.006,
                    0
            );
        }
    }

    // =========================================================
    // TARGET 3D - DOUBLE GEOMETRIC RING
    // =========================================================

    private static void emitTargetGeometry(
            MinecraftClient client,
            LivingEntity entity,
            int d) {

        if (entity.age % Math.max(2, 6 - d) != 0) {
            return;
        }

        int points = 12 + d * 3;

        double radius = Math.max(0.43, entity.getWidth() * 0.68);
        double phase = entity.age * 0.035;

        double bottomY = entity.getY() + 0.08;
        double topY = entity.getBodyY(0.94);

        for (int i = 0; i < points; i++) {
            double angle = Math.PI * 2.0 * i / points;

            double x1 = entity.getX() + Math.cos(angle + phase) * radius;
            double z1 = entity.getZ() + Math.sin(angle + phase) * radius;

            double x2 = entity.getX()
                    + Math.cos(angle - phase * 0.65) * radius * 0.78;

            double z2 = entity.getZ()
                    + Math.sin(angle - phase * 0.65) * radius * 0.78;

            // Bottom ring.
            client.world.addParticle(
                    mint(0.70f),
                    x1,
                    bottomY,
                    z1,
                    0,
                    0.006,
                    0
            );

            // Top ring.
            client.world.addParticle(
                    lightMint(0.72f),
                    x2,
                    topY,
                    z2,
                    0,
                    0.006,
                    0
            );

            // Floating vertical details.
            if (i % 3 == 0) {
                double y = bottomY
                        + (topY - bottomY)
                        * (0.5 + 0.5 * Math.sin(phase * 2.0 + angle));

                client.world.addParticle(
                        lightMint(0.55f),
                        x1,
                        y,
                        z1,
                        0,
                        0.009,
                        0
                );
            }
        }
    }

    // =========================================================
    // CHINA HAT - LAYERED CONE
    // =========================================================

    private static void emitChinaHat(
            MinecraftClient client,
            ClientPlayerEntity player,
            int d) {

        if (player.age % Math.max(1, 5 - d / 2) != 0) {
            return;
        }

        double phase = player.age * 0.025;

        double baseY = player.getY() + player.getHeight() + 0.16;

        int points = 16 + d * 3;

        // Three independent cone layers.
        for (int layer = 0; layer < 3; layer++) {

            double layerRadius = 0.28 + layer * 0.19;
            double layerY = baseY - layer * 0.045;

            for (int i = 0; i < points; i++) {

                double angle = Math.PI * 2.0 * i / points
                        + phase * (layer % 2 == 0 ? 1 : -1);

                double x = player.getX() + Math.cos(angle) * layerRadius;
                double z = player.getZ() + Math.sin(angle) * layerRadius;

                ParticleEffect particle = layer == 0
                        ? lightMint(0.65f)
                        : mint(0.55f);

                client.world.addParticle(
                        particle,
                        x,
                        layerY,
                        z,
                        0,
                        0.003,
                        0
                );
            }
        }

        // Small floating center details.
        if (player.age % 3 == 0) {
            client.world.addParticle(
                    ParticleTypes.ENCHANT,
                    player.getX(),
                    baseY + 0.035,
                    player.getZ(),
                    0,
                    0.008,
                    0
            );
        }
    }

    // =========================================================
    // ORBITING STARS - THREE INDEPENDENT ORBITS
    // =========================================================

    private static void emitOrbitingStars(
            MinecraftClient client,
            ClientPlayerEntity player,
            int d) {

        if (player.age % Math.max(1, 5 - d / 2) != 0) {
            return;
        }

        double phase = player.age * 0.065;

        for (int i = 0; i < 3; i++) {

            double angle = phase + i * Math.PI * 2.0 / 3.0;

            double radius = 0.77 + Math.sin(phase + i) * 0.07;

            double height = 0.70
                    + Math.sin(phase * 1.4 + i * 2.1) * 0.27;

            double x = player.getX() + Math.cos(angle) * radius;
            double z = player.getZ() + Math.sin(angle) * radius;
            double y = player.getY() + height;

            client.world.addParticle(
                    lightMint(0.88f),
                    x,
                    y,
                    z,
                    0,
                    0.009,
                    0
            );

            // A small sparkle follows each star.
            if (player.age % 3 == 0) {
                client.world.addParticle(
                        ParticleTypes.ENCHANT,
                        x,
                        y - 0.10,
                        z,
                        0,
                        0.004,
                        0
                );
            }
        }
    }

    // =========================================================
    // HIT EFFECT - IMPACT BLOOM, RING AND SPARKS
    // =========================================================

    private static void emitHitEffect(
            MinecraftClient client,
            LivingEntity entity,
            int d) {

        ThreadLocalRandom random = ThreadLocalRandom.current();

        double cx = entity.getX();
        double cy = entity.getBodyY(0.58);
        double cz = entity.getZ();

        double radius = Math.max(0.34, entity.getWidth() * 0.52);

        // 1. Main impact ring.
        int points = 12 + d * 3;

        for (int i = 0; i < points; i++) {

            double angle = Math.PI * 2.0 * i / points;

            double dx = Math.cos(angle);
            double dz = Math.sin(angle);

            client.world.addParticle(
                    lightMint(0.88f),
                    cx + dx * radius,
                    cy,
                    cz + dz * radius,
                    dx * 0.014,
                    0.018,
                    dz * 0.014
            );
        }

        // 2. Central flash.
        for (int i = 0; i < 4 + d; i++) {

            double angle = random.nextDouble(Math.PI * 2.0);
            double r = random.nextDouble(0.04, radius * 0.42);

            client.world.addParticle(
                    mint(0.85f),
                    cx + Math.cos(angle) * r,
                    cy + random.nextDouble(-0.10, 0.10),
                    cz + Math.sin(angle) * r,
                    random.nextDouble(-0.01, 0.01),
                    0.025,
                    random.nextDouble(-0.01, 0.01)
            );
        }

        // 3. Bright sparks flying away from the impact.
        for (int i = 0; i < 3 + d * 2; i++) {

            double angle = random.nextDouble(Math.PI * 2.0);

            double speed = random.nextDouble(0.018, 0.045);

            client.world.addParticle(
                    ParticleTypes.CRIT,
                    cx + random.nextDouble(-0.16, 0.16),
                    cy + random.nextDouble(-0.12, 0.12),
                    cz + random.nextDouble(-0.16, 0.16),
                    Math.cos(angle) * speed,
                    random.nextDouble(0.025, 0.075),
                    Math.sin(angle) * speed
            );
        }

        // 4. Soft mint particles.
        for (int i = 0; i < 3 + d; i++) {

            double angle = random.nextDouble(Math.PI * 2.0);
            double r = random.nextDouble(0.10, radius * 0.70);

            client.world.addParticle(
                    darkMint(0.65f),
                    cx + Math.cos(angle) * r,
                    cy + random.nextDouble(-0.14, 0.14),
                    cz + Math.sin(angle) * r,
                    Math.cos(angle) * 0.009,
                    0.014,
                    Math.sin(angle) * 0.009
            );
        }

        // 5. Vanilla enchantment sparkle.
        client.world.addParticle(
                ParticleTypes.ENCHANT,
                cx,
                cy + 0.08,
                cz,
                0,
                0.025,
                0
        );
    }

    // =========================================================
    // HUD - PREMIUM MINT
    // =========================================================

    private static void renderHud(
            MinecraftClient client,
            net.minecraft.client.gui.DrawContext context) {

        if (!CONFIG.hud
                || client.player == null
                || client.options.hudHidden) {
            return;
        }

        int x = 12;
        int y = 12;

        int width = 190;
        int height = 60;

        int accent = CONFIG.softTheme
                ? 0xFFB5F5E3
                : 0xFF75E0C1;

        int muted = 0xFF9BA2B5;

        // Damage screen tint.
        if (CONFIG.damageTint && client.player.hurtTime > 0) {

            int alpha = Math.min(38, client.player.hurtTime * 4);

            context.fill(
                    0,
                    0,
                    context.getScaledWindowWidth(),
                    context.getScaledWindowHeight(),
                    (alpha << 24) | 0x00A34F76
            );
        }

        // Panel shadow.
        context.fill(
                x - 2,
                y - 2,
                x + width + 2,
                y + height + 2,
                0x55000000
        );

        // Main background.
        context.fill(
                x,
                y,
                x + width,
                y + height,
                0xE9111420
        );

        // Accent edges.
        context.fill(x, y, x + width, y + 2, accent);
        context.fill(x, y + 2, x + 3, y + height, accent);

        // Header.
        context.drawTextWithShadow(
                client.textRenderer,
                Text.literal("AETHER"),
                x + 11,
                y + 9,
                0xFFF4F8F7
        );

        context.drawText(
                client.textRenderer,
                Text.literal("VISUALS"),
                x + 57,
                y + 9,
                accent,
                false
        );

        // FPS badge.
        context.fill(
                x + width - 52,
                y + 7,
                x + width - 10,
                y + 24,
                0xFF292D40
        );

        context.drawCenteredTextWithShadow(
                client.textRenderer,
                Text.literal(client.getCurrentFps() + " FPS"),
                x + width - 31,
                y + 12,
                0xFFE2E5F0
        );

        // Divider.
        context.fill(
                x + 10,
                y + 31,
                x + width - 10,
                y + 32,
                0x553D4355
        );

        int activeCount = 0;

        if (CONFIG.movementTrail) activeCount++;
        if (CONFIG.targetAura) activeCount++;
        if (CONFIG.hitParticles) activeCount++;
        if (CONFIG.jumpCircle) activeCount++;
        if (CONFIG.targetRing3d) activeCount++;
        if (CONFIG.chinaHat) activeCount++;
        if (CONFIG.orbitingStars) activeCount++;
        if (CONFIG.damageTint) activeCount++;

        context.drawText(
                client.textRenderer,
                Text.literal(activeCount + " VISUALS ACTIVE"),
                x + 11,
                y + 41,
                muted,
                false
        );

        // Live indicator.
        context.fill(
                x + width - 18,
                y + 41,
                x + width - 12,
                y + 47,
                activeCount > 0 ? 0xFF75E0C1 : 0xFF73798A
        );

        context.drawText(
                client.textRenderer,
                Text.literal("LIVE"),
                x + width - 49,
                y + 40,
                accent,
                false
        );
    }
}
