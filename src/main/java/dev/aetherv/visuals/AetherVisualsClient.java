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
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public final class AetherVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "aetherv";
    public static final VisualsConfig CONFIG = new VisualsConfig();
    private static KeyBinding openMenu;
    private static boolean wasOnGround = true;
    private static final Map<Integer, Integer> lastHurtAge = new HashMap<>();

    // Premium Mint palette
    private static final int MINT = 0x75E0C1;
    private static final int MINT_LIGHT = 0xB5F5E3;

    private static DustParticleEffect mintParticle(float scale) {
        return new DustParticleEffect(new Vector3f(
                ((MINT >> 16) & 255) / 255.0f,
                ((MINT >> 8) & 255) / 255.0f,
                (MINT & 255) / 255.0f), scale);
    }

    private static DustParticleEffect lightMintParticle(float scale) {
        return new DustParticleEffect(new Vector3f(
                ((MINT_LIGHT >> 16) & 255) / 255.0f,
                ((MINT_LIGHT >> 8) & 255) / 255.0f,
                (MINT_LIGHT & 255) / 255.0f), scale);
    }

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
                renderHud(MinecraftClient.getInstance(), drawContext));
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

        // Movement Trail
        if (CONFIG.movementTrail
                && player.isOnGround()
                && !player.isSneaking()
                && player.getVelocity().horizontalLengthSquared() > 0.0025
                && player.age % Math.max(1, 6 - density) == 0) {

            Vec3d velocity = player.getVelocity();
            Vec3d behind = player.getPos().subtract(
                    velocity.normalize().multiply(0.34));

            double spread = density * 0.014;

            client.world.addParticle(
                    mintParticle(0.72f),
                    behind.x,
                    player.getY() + 0.12,
                    behind.z,
                    random.nextDouble(-spread, spread),
                    0.012,
                    random.nextDouble(-spread, spread)
            );
        }

        // Jump Circle
        if (CONFIG.jumpCircle && !wasOnGround && player.isOnGround()) {
            emitRing(
                    client,
                    player.getX(),
                    player.getY() + 0.06,
                    player.getZ(),
                    0.78,
                    density * 7,
                    mintParticle(0.9f)
            );
        }

        wasOnGround = player.isOnGround();

        Box scan = player.getBoundingBox().expand(12.0);

        if (CONFIG.targetAura || CONFIG.targetRing3d || CONFIG.hitParticles) {
            int processedTargets = 0;

            for (LivingEntity entity : client.world.getEntitiesByClass(
                    LivingEntity.class,
                    scan,
                    e -> e != player && e.isAlive() && !e.isInvisible())) {

                if (processedTargets++ >= 8) break;

                // 3D Target Ring
                if (CONFIG.targetRing3d
                        && entity.age % Math.max(2, 6 - density) == 0) {
                    emitTargetCage(client, entity, density);
                }

                // Target Aura
                if (CONFIG.targetAura
                        && entity.age % Math.max(2, 7 - density) == 0) {

                    double angle = entity.age * 0.22;
                    double radius = Math.max(0.35, entity.getWidth() * 0.58);

                    double y = entity.getY() + 0.35
                            + (Math.sin(angle * 0.65) + 1.0)
                            * entity.getHeight() * 0.34;

                    ParticleEffect aura = mintParticle(0.76f);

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

                // Hit Particles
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

    // 3D Target Marker
    private static void emitTargetCage(
            MinecraftClient client,
            LivingEntity entity,
            int density) {

        int points = 8 + density * 4;
        double radius = Math.max(0.42, entity.getWidth() * 0.62);
        double phase = entity.age * 0.045;

        ParticleEffect particle = mintParticle(0.78f);

        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2.0 * i / points + phase;

            double x = entity.getX() + Math.cos(a) * radius;
            double z = entity.getZ() + Math.sin(a) * radius;

            client.world.addParticle(
                    particle,
                    x,
                    entity.getY() + 0.08,
                    z,
                    0,
                    0.006,
                    0
            );

            client.world.addParticle(
                    particle,
                    x,
                    entity.getBodyY(0.96),
                    z,
                    0,
                    0.006,
                    0
            );

            if (i % 2 == 0) {
                double y = entity.getY()
                        + entity.getHeight()
                        * (0.18 + 0.64 * (0.5 + 0.5 * Math.sin(phase + a)));

                client.world.addParticle(
                        lightMintParticle(0.62f),
                        x,
                        y,
                        z,
                        0,
                        0.008,
                        0
                );
            }
        }
    }

    // China Hat
    private static void emitChinaHat(
            MinecraftClient client,
            net.minecraft.client.network.ClientPlayerEntity player,
            int density) {

        if (player.age % Math.max(1, 4 - density / 2) != 0) return;

        int points = 10 + density * 4;
        double radius = 0.68;
        double y = player.getY() + player.getHeight() + 0.18;
        double phase = player.age * 0.035;

        ParticleEffect particle = mintParticle(0.78f);

        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2.0 * i / points + phase;

            double x = player.getX() + Math.cos(a) * radius;
            double z = player.getZ() + Math.sin(a) * radius;

            client.world.addParticle(
                    particle,
                    x,
                    y,
                    z,
                    0,
                    0.004,
                    0
            );

            if (i % 2 == 0) {
                client.world.addParticle(
                        lightMintParticle(0.58f),
                        player.getX() + Math.cos(a) * radius * 0.48,
                        y + 0.12,
                        player.getZ() + Math.sin(a) * radius * 0.48,
                        0,
                        0.006,
                        0
                );
            }
        }
    }

    // Orbiting Stars
    private static void emitOrbitingStars(
            MinecraftClient client,
            net.minecraft.client.network.ClientPlayerEntity player,
            int density) {

        if (player.age % Math.max(2, 7 - density) != 0) return;

        double angle = player.age * 0.075;
        double radius = 0.82;
        double y = player.getY() + 0.65
                + Math.sin(angle * 0.7) * 0.24;

        client.world.addParticle(
                lightMintParticle(0.82f),
                player.getX() + Math.cos(angle) * radius,
                y,
                player.getZ() + Math.sin(angle) * radius,
                0,
                0.012,
                0
        );
    }

    // Hit Particles
    private static void emitHitBurst(
            MinecraftClient client,
            LivingEntity entity,
            int density) {

        ThreadLocalRandom random = ThreadLocalRandom.current();
        int count = 2 + density * 2;

        for (int i = 0; i < count; i++) {
            double vx = random.nextDouble(-0.075, 0.075);
            double vy = random.nextDouble(0.025, 0.12);
            double vz = random.nextDouble(-0.075, 0.075);

            client.world.addParticle(
                    i % 3 == 0
                            ? lightMintParticle(0.82f)
                            : mintParticle(0.68f),

                    entity.getX() + random.nextDouble(-0.28, 0.28),
                    entity.getBodyY(0.62) + random.nextDouble(-0.18, 0.18),
                    entity.getZ() + random.nextDouble(-0.28, 0.28),

                    vx,
                    vy,
                    vz
            );
        }
    }

    // Ring Effect
    private static void emitRing(
            MinecraftClient client,
            double x,
            double y,
            double z,
            double radius,
            int count,
            ParticleEffect particle) {

        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2.0 * i / count;

            client.world.addParticle(
                    particle,
                    x + Math.cos(angle) * radius,
                    y,
                    z + Math.sin(angle) * radius,
                    0,
                    0.015,
                    0
            );
        }
    }

    // HUD
    private static void renderHud(
            MinecraftClient client,
            net.minecraft.client.gui.DrawContext context) {

        if (!CONFIG.hud || client.player == null || client.options.hudHidden) {
            return;
        }

        int x = 12;
        int y = 12;
        int width = 190;
        int height = 58;

        int accent = CONFIG.softTheme ? 0xFFB49AFF : 0xFF62DCCF;
        int muted = 0xFF9BA2B5;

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

        // HUD Panel
        context.fill(
                x - 1,
                y - 1,
                x + width + 1,
                y + height + 1,
                0x66000000
        );

        context.fill(x, y, x + width, y + height, 0xE9111420);
        context.fill(x, y, x + width, y + 2, accent);
        context.fill(x, y + 2, x + 3, y + height, accent);

        context.fill(
                x + 10,
                y + 31,
                x + width - 10,
                y + 32,
                0x553D4355
        );

        context.drawTextWithShadow(
                client.textRenderer,
                Text.literal("AETHER"),
                x + 11,
                y + 9,
                0xFFF4F2FF
        );

        context.drawText(
                client.textRenderer,
                Text.literal("VISUALS"),
                x + 57,
                y + 9,
                accent,
                false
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

        int fps = client.getCurrentFps();

        context.fill(
                x + width - 52,
                y + 7,
                x + width - 10,
                y + 24,
                0xFF292D40
        );

        context.drawCenteredTextWithShadow(
                client.textRenderer,
                Text.literal(fps + " FPS"),
                x + width - 31,
                y + 12,
                0xFFE2E5F0
        );

        context.drawText(
                client.textRenderer,
                Text.literal(activeCount
                        + (activeCount == 1
                        ? " MODULE ACTIVE"
                        : " MODULES ACTIVE")),
                x + 11,
                y + 39,
                muted,
                false
        );

        context.fill(
                x + width - 18,
                y + 40,
                x + width - 12,
                y + 46,
                activeCount > 0 ? 0xFF75E0C1 : 0xFF73798A
        );

        context.drawText(
                client.textRenderer,
                Text.literal("LIVE"),
                x + width - 49,
                y + 39,
                accent,
                false
        );
    }
}
