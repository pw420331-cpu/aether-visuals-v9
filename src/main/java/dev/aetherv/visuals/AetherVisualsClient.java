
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

    // HUD animation
    private static float hudAlpha = 0.0f;
    private static float hudOffset = -14.0f;
    private static float hudScale = 0.96f;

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

    // =========================
    // NEW AETHER HUD
    // =========================

    private static void renderHud(
            MinecraftClient client,
            net.minecraft.client.gui.DrawContext context
    ) {
        boolean visible = CONFIG.hud
                && client.player != null
                && !client.options.hudHidden;

        float targetAlpha = visible ? 1.0f : 0.0f;

        hudAlpha += (targetAlpha - hudAlpha) * 0.22f;
        hudOffset += ((visible ? 0.0f : -14.0f) - hudOffset) * 0.22f;
        hudScale += ((visible ? 1.0f : 0.96f) - hudScale) * 0.22f;

        if (hudAlpha < 0.008f || client.player == null) return;

        final int x = 14;
        final int y = 14 + Math.round(hudOffset);
        final int width = 232;
        final int height = 82;

        final int muted = 0xFF9299AD;

        float pulse = (float) (
                (Math.sin(System.nanoTime() / 700_000_000.0) + 1.0) * 0.5
        );

        int baseAccent = CONFIG.softTheme
                ? 0xFFAA91FF
                : 0xFF55D8C5;

        int brightAccent = CONFIG.softTheme
                ? 0xFFD0BDFF
                : 0xFF9AF3E2;

        int accent = blendHudColor(baseAccent, brightAccent, pulse);

        int activeCount = 0;

        if (CONFIG.movementTrail) activeCount++;
        if (CONFIG.targetAura) activeCount++;
        if (CONFIG.hitParticles) activeCount++;
        if (CONFIG.jumpCircle) activeCount++;
        if (CONFIG.targetRing3d) activeCount++;
        if (CONFIG.chinaHat) activeCount++;
        if (CONFIG.orbitingStars) activeCount++;
        if (CONFIG.damageTint) activeCount++;

        if (CONFIG.damageTint && client.player.hurtTime > 0) {
            int alpha = Math.min(38, client.player.hurtTime * 4);

            context.fill(
                    0, 0,
                    context.getScaledWindowWidth(),
                    context.getScaledWindowHeight(),
                    withHudAlpha((alpha << 24) | 0x00A34F76, hudAlpha)
            );
        }

        context.getMatrices().push();

        context.getMatrices().translate(
                x + width / 2.0,
                y + height / 2.0,
                0.0
        );

        context.getMatrices().scale(hudScale, hudScale, 1.0f);

        context.getMatrices().translate(
                -(x + width / 2.0),
                -(y + height / 2.0),
                0.0
        );

        // Shadow
        context.fill(
                x - 3, y - 3,
                x + width + 3, y + height + 3,
                withHudAlpha(0x70000000, hudAlpha)
        );

        // Main glass panel
        context.fill(
                x, y,
                x + width, y + height,
                withHudAlpha(0xF5101320, hudAlpha)
        );

        // Border
        int border = withHudAlpha(0xFF353B50, hudAlpha);

        context.fill(x, y, x + width, y + 1, border);
        context.fill(x, y + height - 1, x + width, y + height, border);
        context.fill(x, y, x + 1, y + height, border);
        context.fill(x + width - 1, y, x + width, y + height, border);

        // Animated accent
        context.fill(
                x + 1, y + 1,
                x + width - 1, y + 3,
                withHudAlpha(accent, hudAlpha)
        );

        context.fill(
                x + 1, y + 3,
                x + 4, y + height - 1,
                withHudAlpha(accent, hudAlpha)
        );

        // Brand
        context.drawTextWithShadow(
                client.textRenderer,
                Text.literal("AETHER"),
                x + 13, y + 11,
                withHudAlpha(0xFFF4F2FF, hudAlpha)
        );

        context.drawText(
                client.textRenderer,
                Text.literal("VISUALS"),
                x + 59, y + 11,
                withHudAlpha(accent, hudAlpha),
                false
        );

        context.drawText(
                client.textRenderer,
                Text.literal("CLIENT  /  1.2"),
                x + 13, y + 24,
                withHudAlpha(muted, hudAlpha),
                false
        );

        // FPS panel
        context.fill(
                x + width - 65, y + 10,
                x + width - 11, y + 34,
                withHudAlpha(0xFF252A3A, hudAlpha)
        );

        context.drawCenteredTextWithShadow(
                client.textRenderer,
                Text.literal(client.getCurrentFps() + " FPS"),
                x + width - 38, y + 18,
                withHudAlpha(0xFFF1F2FA, hudAlpha)
        );

        // Separator
        context.fill(
                x + 12, y + 40,
                x + width - 12, y + 41,
                withHudAlpha(0x553F465A, hudAlpha)
        );

        // Active modules
        context.drawText(
                client.textRenderer,
                Text.literal("ACTIVE MODULES"),
                x + 13, y + 49,
                withHudAlpha(muted, hudAlpha),
                false
        );

        context.drawTextWithShadow(
                client.textRenderer,
                Text.literal(Integer.toString(activeCount)),
                x + 13, y + 62,
                withHudAlpha(accent, hudAlpha)
        );

        // LIVE indicator
        context.fill(
                x + width - 58, y + 52,
                x + width - 51, y + 59,
                withHudAlpha(0xFF75E0C1, hudAlpha)
        );

        context.drawText(
                client.textRenderer,
                Text.literal("LIVE"),
                x + width - 46, y + 50,
                withHudAlpha(0xFFE5E8F2, hudAlpha),
                false
        );

        // Coordinates
        var pos = client.player.getBlockPos();

        String coordinates = "XYZ  "
                + pos.getX() + " / "
                + pos.getY() + " / "
                + pos.getZ();

        context.drawText(
                client.textRenderer,
                Text.literal(coordinates),
                x + 91, y + 64,
                withHudAlpha(muted, hudAlpha),
                false
        );

        // Bottom animation bar
        context.fill(
                x + 13, y + height - 7,
                x + width - 13, y + height - 5,
                withHudAlpha(0xFF292E40, hudAlpha)
        );

        context.fill(
                x + 13, y + height - 7,
                x + 13 + Math.round((width - 26) * hudAlpha),
                y + height - 5,
                withHudAlpha(accent, hudAlpha)
        );

        context.getMatrices().pop();
    }

    private static int withHudAlpha(int color, float opacity) {
        int originalAlpha = (color >>> 24) & 0xFF;

        int alpha = Math.max(
                0,
                Math.min(255, Math.round(originalAlpha * opacity))
        );

        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    private static int blendHudColor(
            int from,
            int to,
            float amount
    ) {
        float t = Math.max(0.0f, Math.min(1.0f, amount));

        int a = Math.round(
                ((from >>> 24) & 0xFF) * (1.0f - t)
                        + ((to >>> 24) & 0xFF) * t
        );

        int r = Math.round(
                ((from >>> 16) & 0xFF) * (1.0f - t)
                        + ((to >>> 16) & 0xFF) * t
        );

        int g = Math.round(
                ((from >>> 8) & 0xFF) * (1.0f - t)
                        + ((to >>> 8) & 0xFF) * t
        );

        int b = Math.round(
                (from & 0xFF) * (1.0f - t)
                        + (to & 0xFF) * t
        );

        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
