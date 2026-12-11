
package dev.aetherv.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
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
    private static int landingTicks = 0;

    private static final Map<Integer, Integer> lastHitAge = new HashMap<>();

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

        WorldRenderEvents.AFTER_ENTITIES.register(
                AetherVisualsClient::renderWorldVisuals
        );

        HudRenderCallback.EVENT.register((drawContext, tickCounter) ->
                renderHud(MinecraftClient.getInstance(), drawContext));
    }

    // =========================================================
    // TICK
    // =========================================================

    private static void tickEffects(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            lastHitAge.clear();
            landingTicks = 0;
            wasOnGround = true;
            return;
        }

        ClientPlayerEntity player = client.player;

        // Jump landing animation.
        if (CONFIG.jumpCircle && !wasOnGround && player.isOnGround()) {
            landingTicks = 16;
        }

        if (landingTicks > 0) {
            landingTicks--;
        }

        wasOnGround = player.isOnGround();

        if (CONFIG.orbitingStars) {
            emitOrbitingStars(client, player);
        }

        if (CONFIG.hitParticles) {
            LivingEntity target = getTarget(client);

            if (target != null && target.hurtTime > 0) {
                int previousAge = lastHitAge.getOrDefault(
                        target.getId(), -1000
                );

                if (target.age - previousAge >= 8) {
                    emitHitEffect(client, target);
                    lastHitAge.put(target.getId(), target.age);
                }
            }
        }

        if (lastHitAge.size() > 128) {
            lastHitAge.clear();
        }
    }

    // =========================================================
    // TARGET
    // =========================================================

    private static LivingEntity getTarget(MinecraftClient client) {
        if (client.crosshairTarget instanceof EntityHitResult hit) {
            if (hit.getEntity() instanceof LivingEntity living
                    && living.isAlive()
                    && living != client.player
                    && !living.isInvisible()) {
                return living;
            }
        }

        return null;
    }

    // =========================================================
    // WORLD RENDER
    // =========================================================

    private static void renderWorldVisuals(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null) {
            return;
        }

        MatrixStack matrices = context.matrixStack();

        if (matrices == null || context.consumers() == null) {
            return;
        }

        Vec3d camera = context.camera().getPos();

        matrices.push();
        matrices.translate(-camera.x, -camera.y, -camera.z);

        VertexConsumer lines = context.consumers()
                .getBuffer(RenderLayer.getLines());

        ClientPlayerEntity player = client.player;

        if (CONFIG.movementTrail) {
            renderMovementCircle(lines, matrices, player);
        }

        if (CONFIG.jumpCircle && landingTicks > 0) {
            renderJumpCircle(lines, matrices, player);
        }

        if (CONFIG.chinaHat) {
            renderChinaHat(lines, matrices, player);
        }

        LivingEntity target = getTarget(client);

        if (target != null) {
            if (CONFIG.targetAura) {
                renderTargetAura(lines, matrices, target);
            }

            if (CONFIG.targetRing3d) {
                renderTarget3D(lines, matrices, target);
            }
        }

        matrices.pop();
    }

    // =========================================================
    // MOVEMENT - SMOOTH CIRCLE
    // =========================================================

    private static void renderMovementCircle(
            VertexConsumer buffer,
            MatrixStack matrices,
            ClientPlayerEntity player
    ) {
        if (!player.isOnGround()
                || player.isSneaking()
                || player.getVelocity().horizontalLengthSquared() < 0.008) {
            return;
        }

        double x = player.getX();
        double y = player.getY() + 0.035;
        double z = player.getZ();

        double pulse = 1.0 + Math.sin(player.age * 0.12) * 0.025;
        double radius = 0.48 * pulse;

        // Main outer line.
        renderCircle(
                buffer, matrices,
                x, y, z,
                radius,
                64,
                117, 224, 193, 230
        );

        // Soft inner line.
        renderCircle(
                buffer, matrices,
                x, y + 0.008, z,
                radius * 0.82,
                64,
                181, 245, 227, 125
        );

        // Small animated highlight.
        double angle = player.age * 0.075;
        double hx = x + Math.cos(angle) * radius;
        double hz = z + Math.sin(angle) * radius;

        renderCircle(
                buffer, matrices,
                hx, y + 0.012, hz,
                0.035,
                16,
                255, 255, 255, 230
        );
    }

    // =========================================================
    // JUMP CIRCLE - EXPANDING RING
    // =========================================================

    private static void renderJumpCircle(
            VertexConsumer buffer,
            MatrixStack matrices,
            ClientPlayerEntity player
    ) {
        float progress = 1.0f - landingTicks / 16.0f;

        double radius = 0.22 + progress * 0.95;
        int alpha = Math.max(0, (int) (230 * (1.0f - progress)));

        double x = player.getX();
        double y = player.getY() + 0.045;
        double z = player.getZ();

        renderCircle(
                buffer, matrices,
                x, y, z,
                radius,
                64,
                117, 224, 193, alpha
        );

        renderCircle(
                buffer, matrices,
                x, y + 0.008, z,
                radius * 0.78,
                64,
                181, 245, 227, alpha / 2
        );
    }

    // =========================================================
    // CHINA HAT - CONE
    // =========================================================

    private static void renderChinaHat(
            VertexConsumer buffer,
            MatrixStack matrices,
            ClientPlayerEntity player
    ) {
        double x = player.getX();
        double y = player.getY() + player.getHeight() + 0.16;
        double z = player.getZ();

        double radius = 0.72;
        double coneHeight = 0.48;

        double phase = player.age * 0.012;

        // Hat brim.
        renderCircle(
                buffer, matrices,
                x, y, z,
                radius,
                64,
                181, 245, 227, 230
        );

        // Smaller rings create the cone silhouette.
        for (int ring = 1; ring <= 4; ring++) {
            double fraction = ring / 4.0;
            double ringRadius = radius * (1.0 - fraction);
            double ringY = y + coneHeight * fraction;

            renderCircle(
                    buffer, matrices,
                    x, ringY, z,
                    ringRadius,
                    48,
                    117, 224, 193,
                    175 - ring * 22
            );
        }

        // Cone spokes.
        for (int i = 0; i < 32; i++) {
            double angle = Math.PI * 2.0 * i / 32.0 + phase;

            double startX = x + Math.cos(angle) * radius;
            double startZ = z + Math.sin(angle) * radius;

            line(
                    buffer, matrices,
                    startX, y, startZ,
                    x, y + coneHeight, z,
                    181, 245, 227, 190
            );
        }

        // Fine outer brim highlight.
        renderCircle(
                buffer, matrices,
                x, y + 0.012, z,
                radius * 0.96,
                64,
                255, 255, 255, 100
        );
    }

    // =========================================================
    // TARGET AURA - DOUBLE HELIX
    // =========================================================

    private static void renderTargetAura(
            VertexConsumer buffer,
            MatrixStack matrices,
            LivingEntity entity
    ) {
        double x = entity.getX();
        double y = entity.getY();
        double z = entity.getZ();

        double radius = Math.max(0.55, entity.getWidth() * 0.72);
        double height = entity.getHeight();

        double phase = entity.age * 0.065;

        // Bottom and top rings.
        renderCircle(
                buffer, matrices,
                x, y + 0.06, z,
                radius,
                64,
                117, 224, 193, 210
        );

        renderCircle(
                buffer, matrices,
                x, y + height, z,
                radius,
                64,
                181, 245, 227, 200
        );

        // Two animated spiral lines.
        for (int spiral = 0; spiral < 2; spiral++) {
            double previousX = 0;
            double previousY = 0;
            double previousZ = 0;

            for (int step = 0; step <= 100; step++) {
                double t = step / 100.0;
                double angle = phase + t * Math.PI * 4
                        + spiral * Math.PI;

                double px = x + Math.cos(angle) * radius;
                double py = y + 0.08 + t * height * 0.88;
                double pz = z + Math.sin(angle) * radius;

                if (step > 0) {
                    line(
                            buffer, matrices,
                            previousX, previousY, previousZ,
                            px, py, pz,
                            spiral == 0 ? 181 : 117,
                            spiral == 0 ? 245 : 224,
                            spiral == 0 ? 227 : 193,
                            220
                    );
                }

                previousX = px;
                previousY = py;
                previousZ = pz;
            }
        }
    }

    // =========================================================
    // TARGET 3D - ROTATING GEOMETRY
    // =========================================================

    private static void renderTarget3D(
            VertexConsumer buffer,
            MatrixStack matrices,
            LivingEntity entity
    ) {
        double x = entity.getX();
        double y = entity.getY();
        double z = entity.getZ();

        double radius = Math.max(0.62, entity.getWidth() * 0.85);
        double height = entity.getHeight();

        double phase = entity.age * 0.035;

        // Three rotating elliptical rings.
        for (int i = 0; i < 3; i++) {
            double angle = phase + i * Math.PI / 3.0;

            renderEllipse(
                    buffer, matrices,
                    x, y + height * 0.5, z,
                    radius,
                    radius * 0.68,
                    angle,
                    64,
                    181, 245, 227, 205
            );
        }

        // Bottom and top rings.
        renderCircle(
                buffer, matrices,
                x, y + 0.05, z,
                radius,
                64,
                117, 224, 193, 230
        );

        renderCircle(
                buffer, matrices,
                x, y + height, z,
                radius,
                64,
                117, 224, 193, 230
        );

        // Vertical connecting lines.
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2.0 * i / 12.0 + phase;

            double px = x + Math.cos(angle) * radius;
            double pz = z + Math.sin(angle) * radius;

            line(
                    buffer, matrices,
                    px, y + 0.05, pz,
                    px, y + height, pz,
                    181, 245, 227, 145
            );
        }
    }

    // =========================================================
    // GEOMETRY HELPERS
    // =========================================================

    private static void renderCircle(
            VertexConsumer buffer,
            MatrixStack matrices,
            double x,
            double y,
            double z,
            double radius,
            int segments,
            int r,
            int g,
            int b,
            int a
    ) {
        for (int i = 0; i < segments; i++) {
            double angle1 = Math.PI * 2.0 * i / segments;
            double angle2 = Math.PI * 2.0 * (i + 1) / segments;

            double x1 = x + Math.cos(angle1) * radius;
            double z1 = z + Math.sin(angle1) * radius;

            double x2 = x + Math.cos(angle2) * radius;
            double z2 = z + Math.sin(angle2) * radius;

            line(
                    buffer, matrices,
                    x1, y, z1,
                    x2, y, z2,
                    r, g, b, a
            );
        }
    }

    private static void renderEllipse(
            VertexConsumer buffer,
            MatrixStack matrices,
            double x,
            double y,
            double z,
            double radiusX,
            double radiusZ,
            double rotation,
            int segments,
            int r,
            int g,
            int b,
            int a
    ) {
        for (int i = 0; i < segments; i++) {
            double angle1 = Math.PI * 2.0 * i / segments;
            double angle2 = Math.PI * 2.0 * (i + 1) / segments;

            double x1 = Math.cos(angle1) * radiusX;
            double z1 = Math.sin(angle1) * radiusZ;

            double x2 = Math.cos(angle2) * radiusX;
            double z2 = Math.sin(angle2) * radiusZ;

            double rx1 = x1 * Math.cos(rotation) - z1 * Math.sin(rotation);
            double rz1 = x1 * Math.sin(rotation) + z1 * Math.cos(rotation);

            double rx2 = x2 * Math.cos(rotation) - z2 * Math.sin(rotation);
            double rz2 = x2 * Math.sin(rotation) + z2 * Math.cos(rotation);

            line(
                    buffer, matrices,
                    x + rx1, y, z + rz1,
                    x + rx2, y, z + rz2,
                    r, g, b, a
            );
        }
    }

    private static void line(
            VertexConsumer buffer,
            MatrixStack matrices,
            double x1,
            double y1,
            double z1,
            double x2,
            double y2,
            double z2,
            int r,
            int g,
            int b,
            int a
    ) {
        MatrixStack.Entry entry = matrices.peek();

        buffer.vertex(entry, (float) x1, (float) y1, (float) z1)
                .color(r, g, b, a)
                .normal(entry, 0.0f, 1.0f, 0.0f);

        buffer.vertex(entry, (float) x2, (float) y2, (float) z2)
                .color(r, g, b, a)
                .normal(entry, 0.0f, 1.0f, 0.0f);
    }

    // =========================================================
    // ORBITING STARS
    // =========================================================

    private static void emitOrbitingStars(
            MinecraftClient client,
            ClientPlayerEntity player
    ) {
        int d = density();

        if (player.age % Math.max(1, 6 - d / 2) != 0) {
            return;
        }

        double phase = player.age * 0.065;

        for (int i = 0; i < 3; i++) {
            double angle = phase + i * Math.PI * 2.0 / 3.0;

            double radius = 0.76;
            double y = player.getY() + 0.72
                    + Math.sin(phase * 1.4 + i * 2.1) * 0.25;

            double x = player.getX() + Math.cos(angle) * radius;
            double z = player.getZ() + Math.sin(angle) * radius;

            client.world.addParticle(
                    lightMint(0.84f),
                    x, y, z,
                    0, 0.008, 0
            );

            if (player.age % 3 == 0) {
                client.world.addParticle(
                        ParticleTypes.END_ROD,
                        x, y - 0.09, z,
                        0, 0.003, 0
                );
            }
        }
    }

    // =========================================================
    // HIT PARTICLES
    // =========================================================

    private static void emitHitEffect(
            MinecraftClient client,
            LivingEntity entity
    ) {
        ThreadLocalRandom random = ThreadLocalRandom.current();

        double x = entity.getX();
        double y = entity.getBodyY(0.58);
        double z = entity.getZ();

        double radius = Math.max(0.34, entity.getWidth() * 0.52);

        int amount = 8 + density() * 2;

        for (int i = 0; i < amount; i++) {
            double angle = random.nextDouble(Math.PI * 2.0);
            double speed = random.nextDouble(0.012, 0.035);

            client.world.addParticle(
                    lightMint(0.78f),
                    x + random.nextDouble(-0.12, 0.12),
                    y + random.nextDouble(-0.10, 0.10),
                    z + random.nextDouble(-0.12, 0.12),
                    Math.cos(angle) * speed,
                    random.nextDouble(0.015, 0.045),
                    Math.sin(angle) * speed
            );
        }

        client.world.addParticle(
                ParticleTypes.CRIT,
                x, y, z,
                0, 0.025, 0
        );

        client.world.addParticle(
                mint(0.9f),
                x + radius * 0.35,
                y,
                z,
                0.015, 0.02, 0
        );
    }

    // =========================================================
    // HUD - ORIGINALNY STYL, BEZ ZMIAN
    // =========================================================

    private static void renderHud(
            MinecraftClient client,
            net.minecraft.client.gui.DrawContext context
    ) {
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
