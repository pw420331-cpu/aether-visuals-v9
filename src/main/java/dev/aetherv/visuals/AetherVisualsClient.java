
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

    private static float hudAlpha = 0.0f;
    private static float hudScale = 0.96f;
    private static float hudSlide = -8.0f;

    private static final Map<Integer, Integer> lastHurtAge = new HashMap<>();

    @Override
    public void onInitializeClient() {
        CONFIG.load();

        openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aetherv.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.aetherv.general"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                client.setScreen(new VisualsConfigScreen());
            }

            tickEffects(client);
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) ->
                renderHud(MinecraftClient.getInstance(), drawContext)
        );
    }

    private static void tickEffects(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            lastHurtAge.clear();
            return;
        }

        var player = client.player;
        int density = CONFIG.particleDensity;

        if (CONFIG.chinaHat) emitChinaHat(client, player, density);
        if (CONFIG.orbitingStars) emitOrbitingStars(client, player, density);

        ThreadLocalRandom random = ThreadLocalRandom.current();

        if (CONFIG.movementTrail && player.isOnGround()
                && !player.isSneaking()
                && player.getVelocity().horizontalLengthSquared() > 0.0025
                && player.age % Math.max(1, 6 - density) == 0) {

            Vec3d velocity = player.getVelocity();
            Vec3d behind = player.getPos().subtract(
                    velocity.normalize().multiply(0.34)
            );

            double spread = density * 0.014;

            client.world.addParticle(
                    ParticleTypes.END_ROD,
                    behind.x,
                    player.getY() + 0.12,
                    behind.z,
                    random.nextDouble(-spread, spread),
                    0.008,
                    random.nextDouble(-spread, spread)
            );
        }

        if (CONFIG.jumpCircle && !wasOnGround && player.isOnGround()) {
            emitRing(
                    client,
                    player.getX(),
                    player.getY() + 0.06,
                    player.getZ(),
                    0.78,
                    density * 7,
                    CONFIG.softTheme
                            ? ParticleTypes.END_ROD
                            : ParticleTypes.WAX_ON
            );
        }

        wasOnGround = player.isOnGround();

        Box scan = player.getBoundingBox().expand(12.0);

        if (CONFIG.targetAura || CONFIG.targetRing3d || CONFIG.hitParticles) {
            int processedTargets = 0;

            for (LivingEntity entity : client.world.getEntitiesByClass(
                    LivingEntity.class,
                    scan,
                    e -> e != player && e.isAlive() && !e.isInvisible()
            )) {
                if (processedTargets++ >= 8) break;

                if (CONFIG.targetRing3d
                        && entity.age % Math.max(2, 6 - density) == 0) {
                    emitTargetCage(client, entity, density);
                }

                if (CONFIG.targetAura
                        && entity.age % Math.max(2, 7 - density) == 0) {

                    double angle = entity.age * 0.22;
                    double radius = Math.max(0.35, entity.getWidth() * 0.58);

                    double y = entity.getY() + 0.35
                            + (Math.sin(angle * 0.65) + 1.0)
                            * entity.getHeight() * 0.34;

                    ParticleEffect aura = CONFIG.softTheme
                            ? ParticleTypes.END_ROD
                            : ParticleTypes.ENCHANT;

                    client.world.addParticle(
                            aura,
                            entity.getX() + Math.cos(angle) * radius,
                            y,
                            entity.getZ() + Math.sin(angle) * radius,
                            0,
                            0.012,
                            0
                    );
                }

                if (CONFIG.hitParticles && entity.hurtTime > 0) {
                    int previous = lastHurtAge.getOrDefault(
                            entity.getId(),
                            Integer.MIN_VALUE
                    );

                    if (previous != entity.age) {
                        emitHitBurst(client, entity, density);
                        lastHurtAge.put(entity.getId(), entity.age);
                    }
                }
            }
        }

        if (lastHurtAge.size() > 128) {
            lastHurtAge.clear();
        }
    }

    private static void emitTargetCage(
            MinecraftClient client,
            LivingEntity entity,
            int density
    ) {
        int points = 8 + density * 4;
        double radius = Math.max(0.42, entity.getWidth() * 0.62);
        double phase = entity.age * 0.045;

        ParticleEffect particle = CONFIG.softTheme
                ? ParticleTypes.END_ROD
                : ParticleTypes.WAX_ON;

        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2.0 * i / points + phase;

            double x = entity.getX() + Math.cos(a) * radius;
            double z = entity.getZ() + Math.sin(a) * radius;

            client.world.addParticle(
                    particle, x, entity.getY() + 0.08, z,
                    0, 0.006, 0
            );

            client.world.addParticle(
                    particle, x, entity.getBodyY(0.96), z,
                    0, 0.006, 0
            );

            if (i % 2 == 0) {
                double y = entity.getY() + entity.getHeight()
                        * (0.18 + 0.64 * (0.5 + 0.5 * Math.sin(phase + a)));

                client.world.addParticle(
                        ParticleTypes.ENCHANT, x, y, z,
                        0, 0.008, 0
                );
            }
        }
    }

    private static void emitChinaHat(
            MinecraftClient client,
            net.minecraft.client.network.ClientPlayerEntity player,
            int density
    ) {
        if (player.age % Math.max(1, 4 - density / 2) != 0) return;

        int points = 10 + density * 4;
        double radius = 0.68;
        double y = player.getY() + player.getHeight() + 0.18;
        double phase = player.age * 0.035;

        ParticleEffect particle = CONFIG.softTheme
                ? ParticleTypes.END_ROD
                : ParticleTypes.WAX_ON;

        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2.0 * i / points + phase;

            double x = player.getX() + Math.cos(a) * radius;
            double z = player.getZ() + Math.sin(a) * radius;

            client.world.addParticle(
                    particle, x, y, z,
                    0, 0.004, 0
            );

            if (i % 2 == 0) {
                client.world.addParticle(
                        ParticleTypes.ENCHANT,
                        player.getX() + Math.cos(a) * radius * 0.48,
                        y + 0.12,
                        player.getZ() + Math.sin(a) * radius * 0.48,
                        0, 0.006, 0
                );
            }
        }
    }

    private static void emitOrbitingStars(
            MinecraftClient client,
            net.minecraft.client.network.ClientPlayerEntity player,
            int density
    ) {
        if (player.age % Math.max(2, 7 - density) != 0) return;

        double angle = player.age * 0.075;
        double radius = 0.82;
        double y = player.getY() + 0.65
                + Math.sin(angle * 0.7) * 0.24;

        client.world.addParticle(
                CONFIG.softTheme
                        ? ParticleTypes.END_ROD
                        : ParticleTypes.ELECTRIC_SPARK,
                player.getX() + Math.cos(angle) * radius,
                y,
                player.getZ() + Math.sin(angle) * radius,
                0, 0.012, 0
        );
    }

    private static void emitHitBurst(
            MinecraftClient client,
            LivingEntity entity,
            int density
    ) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int count = 3 + density * 2;

        for (int i = 0; i < count; i++) {
            double vx = random.nextDouble(-0.075, 0.075);
            double vy = random.nextDouble(0.025, 0.12);
            double vz = random.nextDouble(-0.075, 0.075);

            client.world.addParticle(
                    CONFIG.softTheme
                            ? ParticleTypes.CRIT
                            : ParticleTypes.ELECTRIC_SPARK,
                    entity.getX() + random.nextDouble(-0.28, 0.28),
                    entity.getBodyY(0.62) + random.nextDouble(-0.18, 0.18),
                    entity.getZ() + random.nextDouble(-0.28, 0.28),
                    vx, vy, vz
            );
        }
    }

    private static void emitRing(
            MinecraftClient client,
            double x,
            double y,
            double z,
            double radius,
            int count,
            ParticleEffect particle
    ) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0 * i / count;

            client.world.addParticle(
                    particle,
                    x + Math.cos(angle) * radius,
                    y,
                    z + Math.sin(angle) * radius,
                    0, 0.015, 0
            );
        }
    }

    private static int withAlpha(int color, float opacity) {
        int originalAlpha = (color >>> 24) & 0xFF;

        int alpha = Math.max(
                0,
                Math.min(255, Math.round(originalAlpha * opacity))
        );

        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    private static void renderHud(
            MinecraftClient client,
            net.minecraft.client.gui.DrawContext context
    ) {
        boolean shouldShow = CONFIG.hud
                && client.player != null
                && !client.options.hudHidden;

        float targetAlpha = shouldShow ? 1.0f : 0.0f;

        hudAlpha += (targetAlpha - hudAlpha) * 0.22f;
        hudScale += ((shouldShow ? 1.0f : 0.96f) - hudScale) * 0.22f;
        hudSlide += ((shouldShow ? 0.0f : -8.0f) - hudSlide) * 0.22f;

        if (hudAlpha < 0.008f) return;

        int x = 12;
        int y = 12 + Math.round(hudSlide);
        int width = 218;
        int height = 68;
        int muted = 0xFF9BA2B5;

        double pulse = (Math.sin(System.currentTimeMillis() / 850.0) + 1.0) * 0.5;

        int accent = CONFIG.softTheme
                ? blendColor(0xFF9B83FF, 0xFFC5A8FF, (float) pulse)
                : blendColor(0xFF55CDBD, 0xFF8AF0D8, (float) pulse);

        if (CONFIG.damageTint && client.player != null
                && client.player.hurtTime > 0) {

            int alpha = Math.min(38, client.player.hurtTime * 4);

            context.fill(
                    0, 0,
                    context.getScaledWindowWidth(),
                    context.getScaledWindowHeight(),
                    withAlpha((alpha << 24) | 0x00A34F76, hudAlpha)
            );
        }

        context.getMatrices().push();

        context.getMatrices().translate(
                x + width / 2.0f,
                y + height / 2.0f,
                0.0f
        );

        context.getMatrices().scale(hudScale, hudScale, 1.0f);

        context.getMatrices().translate(
                -(x + width / 2.0f),
                -(y + height / 2.0f),
                0.0f
        );

        // Shadow
        context.fill(
                x - 2, y - 2,
                x + width + 2, y + height + 2,
                withAlpha(0x55000000, hudAlpha)
        );

        // Border
        context.fill(
                x - 1, y - 1,
                x + width + 1, y + height + 1,
                withAlpha(0xFF34394B, hudAlpha)
        );

        // Main glass panel
        context.fill(
                x, y,
                x + width, y + height,
                withAlpha(0xEF111522, hudAlpha)
        );

        // Accent line
        context.fill(
                x, y,
                x + width, y + 2,
                withAlpha(accent, hudAlpha)
        );

        context.fill(
                x, y + 2,
                x + 3, y + height,
                withAlpha(accent, hudAlpha)
        );

        // Separator
        context.fill(
                x + 11, y + 32,
                x + width - 11, y + 33,
                withAlpha(0x553D4355, hudAlpha)
        );

        // Title
        context.drawTextWithShadow(
                client.textRenderer,
                Text.literal("AETHER"),
                x + 12, y + 10,
                withAlpha(0xFFF4F2FF, hudAlpha)
        );

        context.drawText(
                client.textRenderer,
                Text.literal("VISUALS"),
                x + 58, y + 10,
                withAlpha(accent, hudAlpha),
                false
        );

        // Active modules counter
        int activeCount = 0;

        if (CONFIG.movementTrail) activeCount++;
        if (CONFIG.targetAura) activeCount++;
        if (CONFIG.hitParticles) activeCount++;
        if (CONFIG.jumpCircle) activeCount++;
        if (CONFIG.targetRing3d) activeCount++;
        if (CONFIG.chinaHat) activeCount++;
        if (CONFIG.orbitingStars) activeCount++;
        if (CONFIG.damageTint) activeCount++;

        // FPS
        int fps = client.getCurrentFps();

        context.fill(
                x + width - 57, y + 8,
                x + width - 10, y + 25,
                withAlpha(0xFF292D40, hudAlpha)
        );

        context.drawCenteredTextWithShadow(
                client.textRenderer,
                Text.literal(fps + " FPS"),
                x + width - 33, y + 12,
                withAlpha(0xFFE2E5F0, hudAlpha)
        );

        // Module status
        context.drawText(
                client.textRenderer,
                Text.literal(activeCount +
                        (activeCount == 1
                                ? " MODULE ACTIVE"
                                : " MODULES ACTIVE")),
                x + 12, y + 41,
                withAlpha(muted, hudAlpha),
                false
        );

        context.fill(
                x + width - 19, y + 42,
                x + width - 13, y + 48,
                withAlpha(
                        activeCount > 0
                                ? 0xFF75E0C1
                                : 0xFF73798A,
                        hudAlpha
                )
        );

        context.drawText(
                client.textRenderer,
                Text.literal("LIVE"),
                x + width - 49, y + 41,
                withAlpha(accent, hudAlpha),
                false
        );

        // Coordinates
        var pos = client.player.getBlockPos();

        String coordinates = "XYZ  "
                + pos.getX() + "  "
                + pos.getY() + "  "
                + pos.getZ();

        context.drawText(
                client.textRenderer,
                Text.literal(coordinates),
                x + 12, y + 54,
                withAlpha(0xFF777F94, hudAlpha),
                false
        );

        context.getMatrices().pop();
    }

    private static int blendColor(int from, int to, float amount) {
        float t = Math.max(0.0f, Math.min(1.0f, amount));

        int a = (int) (
                ((from >>> 24) & 0xFF) * (1.0f - t)
                        + ((to >>> 24) & 0xFF) * t
        );

        int r = (int) (
                ((from >>> 16) & 0xFF) * (1.0f - t)
                        + ((to >>> 16) & 0xFF) * t
        );

        int g = (int) (
                ((from >>> 8) & 0xFF) * (1.0f - t)
                        + ((to >>> 8) & 0xFF) * t
        );

        int b = (int) (
                (from & 0xFF) * (1.0f - t)
                        + (to & 0xFF) * t
        );

        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
