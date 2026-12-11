package dev.aetherv.visuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

public final class AetherVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "aetherv";
    public static final VisualsConfig CONFIG = new VisualsConfig();

    private static KeyBinding openMenu;
    private static boolean wasOnGround = true;
    private static int landingTicks;
    private static final int LANDING_DURATION = 18;

    private static final ArrayDeque<Vec3d> movementHistory = new ArrayDeque<>();
    private static final Map<Integer, Integer> hitEffectTicks = new HashMap<>();
    private static int targetHudEntityId = -1;
    private static float targetHudHealth = 0.0f;

    private static final int MINT = 0x75E0C1;
    private static final int PALE = 0xB5F5E3;
    private static final int WHITE = 0xF4FFFC;
    private static final int DEEP = 0x39B99B;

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
            movementHistory.clear();
            hitEffectTicks.clear();
            landingTicks = 0;
            wasOnGround = true;
            return;
        }

        ClientPlayerEntity player = client.player;
        boolean grounded = player.isOnGround();

        if (CONFIG.jumpCircle && !wasOnGround && grounded) {
            landingTicks = LANDING_DURATION;
        }

        if (landingTicks > 0) {
            landingTicks--;
        }

        wasOnGround = grounded;

        if (CONFIG.movementTrail && grounded && !player.isSneaking()
                && player.getVelocity().horizontalLengthSquared() > 0.002) {

            movementHistory.addFirst(player.getPos().add(0, 0.035, 0));

            while (movementHistory.size() > 18) {
                movementHistory.removeLast();
            }

        } else if (!CONFIG.movementTrail) {
            movementHistory.clear();

        } else if (player.age % 3 == 0 && !movementHistory.isEmpty()) {
            movementHistory.removeLast();
        }

        if (CONFIG.hitParticles) {
            LivingEntity target = getTarget(client);

            if (target != null && target.hurtTime > 0 && target.age % 3 == 0) {
                hitEffectTicks.put(target.getId(), 9);
            }
        }

        hitEffectTicks.replaceAll((id, ticks) -> ticks - 1);
        hitEffectTicks.values().removeIf(ticks -> ticks <= 0);

        if (hitEffectTicks.size() > 64) {
            hitEffectTicks.clear();
        }
    }

    // =========================================================
    // TARGET
    // =========================================================

    private static LivingEntity getTarget(MinecraftClient client) {
        if (client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof LivingEntity living
                && living.isAlive()
                && living != client.player
                && !living.isInvisible()) {

            return living;
        }

        return null;
    }

    private static AbstractClientPlayerEntity getTargetPlayer(
            MinecraftClient client
    ) {
        if (client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof AbstractClientPlayerEntity target
                && target.isAlive()
                && target != client.player
                && !target.isInvisible()) {

            return target;
        }

        return null;
    }

    // =========================================================
    // WORLD RENDER
    // =========================================================

    private static void renderWorldVisuals(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player == null || client.world == null
                || context.matrixStack() == null
                || context.consumers() == null) {
            return;
        }

        MatrixStack matrices = context.matrixStack();
        Vec3d camera = context.camera().getPos();

        VertexConsumer lines = context.consumers()
                .getBuffer(RenderLayer.getLines());

        ClientPlayerEntity player = client.player;

        matrices.push();
        matrices.translate(-camera.x, -camera.y, -camera.z);

        if (CONFIG.movementTrail) {
            renderMovementTrail(lines, matrices);
        }

        if (CONFIG.jumpCircle && landingTicks > 0) {
            renderLanding(lines, matrices, player);
        }

        if (CONFIG.chinaHat) {
            renderWireframeHat(lines, matrices, player);
        }

        if (CONFIG.orbitingStars) {
            renderOrbitingDiamonds(lines, matrices, player);
        }

        LivingEntity target = getTarget(client);

        if (target != null) {
            if (CONFIG.targetAura) {
                renderTargetHelix(lines, matrices, target);
            }

            if (CONFIG.targetRing3d) {
                renderTargetCage(lines, matrices, target);
            }
        }

        for (Map.Entry<Integer, Integer> entry : hitEffectTicks.entrySet()) {
            var entity = client.world.getEntityById(entry.getKey());

            if (entity instanceof LivingEntity living && living.isAlive()) {
                renderHitGeometry(lines, matrices, living, entry.getValue());
            }
        }

        matrices.pop();
    }

    // =========================================================
    // MOVEMENT TRAIL
    // =========================================================

    private static void renderMovementTrail(
            VertexConsumer out,
            MatrixStack matrices
    ) {
        if (movementHistory.size() < 2) return;

        Vec3d previous = null;
        int index = 0;

        for (Vec3d point : movementHistory) {
            if (previous != null) {
                int alpha = Math.max(25, 205 - index * 10);

                line(out, matrices,
                        previous.x, previous.y, previous.z,
                        point.x, point.y, point.z,
                        117, 224, 193, alpha);
            }

            previous = point;
            index++;
        }
    }

    // =========================================================
    // JUMP CIRCLE
    // =========================================================

    private static void renderLanding(
            VertexConsumer out,
            MatrixStack matrices,
            ClientPlayerEntity player
    ) {
        double progress = 1.0 - landingTicks / (double) LANDING_DURATION;
        double radius = 0.25 + progress * 1.12;
        int alpha = (int) (220 * (1.0 - progress));

        double x = player.getX();
        double y = player.getY() + 0.045;
        double z = player.getZ();

        circle(out, matrices, x, y, z,
                radius, 72, 117, 224, 193, alpha);

        circle(out, matrices, x, y + 0.008, z,
                radius * 0.76, 72, 181, 245, 227, alpha / 2);

        circle(out, matrices, x, y + 0.014, z,
                radius * 0.52, 56, 244, 255, 252, alpha / 3);
    }

    // =========================================================
    // CHINA HAT
    // =========================================================

    private static void renderWireframeHat(
            VertexConsumer out,
            MatrixStack matrices,
            ClientPlayerEntity player
    ) {
        double x = player.getX();
        double z = player.getZ();
        double y = player.getY() + player.getHeight() + 0.18;

        double radius = 0.72;
        double height = 0.43;
        double rotation = player.age * 0.006;

        circle(out, matrices, x, y, z,
                radius, 72, 181, 245, 227, 225);

        circle(out, matrices, x, y + 0.012, z,
                radius * 0.94, 72, 255, 255, 255, 115);

        for (int i = 0; i < 24; i++) {
            double a = Math.PI * 2 * i / 24.0 + rotation;

            double sx = x + Math.cos(a) * radius;
            double sz = z + Math.sin(a) * radius;

            line(out, matrices,
                    sx, y, sz,
                    x, y + height, z,
                    117, 224, 193, 205);
        }

        for (int ring = 1; ring <= 3; ring++) {
            double t = ring / 4.0;

            circle(out, matrices,
                    x, y + height * t, z,
                    radius * (1.0 - t),
                    64, 181, 245, 227, 145);
        }
    }

    // =========================================================
    // ORBITING DIAMONDS
    // =========================================================

    private static void renderOrbitingDiamonds(
            VertexConsumer out,
            MatrixStack matrices,
            ClientPlayerEntity player
    ) {
        double phase = player.age * 0.035;

        for (int i = 0; i < 3; i++) {
            double a = phase + i * Math.PI * 2 / 3.0;

            double cx = player.getX() + Math.cos(a) * 0.92;
            double cz = player.getZ() + Math.sin(a) * 0.92;

            double cy = player.getY() + 0.85
                    + Math.sin(phase * 1.4 + i) * 0.12;

            diamond(out, matrices, cx, cy, cz,
                    0.19, 0.25,
                    i == 0 ? 244 : 181,
                    i == 0 ? 255 : 245,
                    i == 0 ? 252 : 227,
                    225, phase + i);
        }
    }

    // =========================================================
    // TARGET AURA
    // =========================================================

    private static void renderTargetHelix(
            VertexConsumer out,
            MatrixStack matrices,
            LivingEntity entity
    ) {
        double x = entity.getX();
        double y = entity.getY();
        double z = entity.getZ();

        double radius = Math.max(0.52, entity.getWidth() * 0.72);
        double height = entity.getHeight();
        double phase = entity.age * 0.045;

        circle(out, matrices, x, y + 0.055, z,
                radius, 64, 117, 224, 193, 225);

        circle(out, matrices, x, y + height, z,
                radius, 64, 181, 245, 227, 190);

        for (int strand = 0; strand < 2; strand++) {
            Vec3d prev = null;

            for (int step = 0; step <= 96; step++) {
                double t = step / 96.0;

                double a = phase + t * Math.PI * 4
                        + strand * Math.PI;

                Vec3d p = new Vec3d(
                        x + Math.cos(a) * radius,
                        y + 0.08 + t * height * 0.86,
                        z + Math.sin(a) * radius
                );

                if (prev != null) {
                    line(out, matrices,
                            prev.x, prev.y, prev.z,
                            p.x, p.y, p.z,
                            strand == 0 ? 181 : 117,
                            strand == 0 ? 245 : 224,
                            strand == 0 ? 227 : 193,
                            225);
                }

                prev = p;
            }
        }
    }

    // =========================================================
    // TARGET 3D CAGE
    // =========================================================

    private static void renderTargetCage(
            VertexConsumer out,
            MatrixStack matrices,
            LivingEntity entity
    ) {
        double x = entity.getX();
        double y = entity.getY();
        double z = entity.getZ();

        double radius = Math.max(0.62, entity.getWidth() * 0.86);
        double h = entity.getHeight();
        double phase = entity.age * 0.025;

        for (int i = 0; i < 3; i++) {
            ellipse(out, matrices,
                    x, y + h * 0.5, z,
                    radius, Math.max(0.3, h * 0.48),
                    phase + i * Math.PI / 3,
                    64, 181, 245, 227, 185);
        }

        circle(out, matrices, x, y + 0.04, z,
                radius, 64, 117, 224, 193, 220);

        circle(out, matrices, x, y + h, z,
                radius, 64, 117, 224, 193, 220);

        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI * 2 / 12.0 + phase;

            double px = x + Math.cos(a) * radius;
            double pz = z + Math.sin(a) * radius;

            line(out, matrices,
                    px, y + 0.04, pz,
                    px, y + h, pz,
                    181, 245, 227, 150);
        }
    }

    // =========================================================
    // HIT GEOMETRY
    // =========================================================

    private static void renderHitGeometry(
            VertexConsumer out,
            MatrixStack matrices,
            LivingEntity entity,
            int ticks
    ) {
        double progress = 1.0 - ticks / 9.0;

        double x = entity.getX();
        double y = entity.getBodyY(0.55);
        double z = entity.getZ();

        double r = Math.max(0.36, entity.getWidth() * 0.62)
                * (1.0 + progress * 0.35);

        int alpha = (int) (230 * (1.0 - progress * 0.7));

        circle(out, matrices, x, y, z,
                r, 40, 244, 255, 252, alpha);

        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + entity.age * 0.04;

            double sx = x + Math.cos(a) * r;
            double sz = z + Math.sin(a) * r;

            double ex = x + Math.cos(a) * (r + 0.22);
            double ez = z + Math.sin(a) * (r + 0.22);

            line(out, matrices,
                    sx, y, sz, ex, y, ez,
                    117, 224, 193, alpha);

            line(out, matrices,
                    ex, y - 0.10, ez,
                    ex, y + 0.10, ez,
                    181, 245, 227, alpha);
        }
    }

    // =========================================================
    // DIAMOND GEOMETRY
    // =========================================================

    private static void diamond(
            VertexConsumer out,
            MatrixStack matrices,
            double x, double y, double z,
            double rx, double ry,
            int r, int g, int b, int alpha,
            double rotation
    ) {
        Vec3d[] p = new Vec3d[4];

        for (int i = 0; i < 4; i++) {
            double a = rotation + i * Math.PI / 2;

            p[i] = new Vec3d(
                    x + Math.cos(a) * rx,
                    y,
                    z + Math.sin(a) * rx
            );
        }

        Vec3d top = new Vec3d(x, y + ry, z);
        Vec3d bottom = new Vec3d(x, y - ry, z);

        for (int i = 0; i < 4; i++) {
            Vec3d a = p[i];
            Vec3d b1 = p[(i + 1) % 4];

            line(out, matrices,
                    a.x, a.y, a.z,
                    b1.x, b1.y, b1.z,
                    r, g, b, alpha);

            line(out, matrices,
                    a.x, a.y, a.z,
                    top.x, top.y, top.z,
                    r, g, b, alpha);

            line(out, matrices,
                    a.x, a.y, a.z,
                    bottom.x, bottom.y, bottom.z,
                    r, g, b, alpha);
        }
    }

    // =========================================================
    // CIRCLE
    // =========================================================

    private static void circle(
            VertexConsumer out,
            MatrixStack matrices,
            double x, double y, double z,
            double radius,
            int segments,
            int r, int g, int b, int alpha
    ) {
        segments = Math.max(12, Math.min(160,
                segments + (CONFIG.particleDensity - 2) * 16));

        for (int i = 0; i < segments; i++) {
            double a1 = Math.PI * 2 * i / segments;
            double a2 = Math.PI * 2 * (i + 1) / segments;

            line(out, matrices,
                    x + Math.cos(a1) * radius,
                    y,
                    z + Math.sin(a1) * radius,

                    x + Math.cos(a2) * radius,
                    y,
                    z + Math.sin(a2) * radius,

                    r, g, b, alpha);
        }
    }

    // =========================================================
    // ELLIPSE
    // =========================================================

    private static void ellipse(
            VertexConsumer out,
            MatrixStack matrices,
            double x, double y, double z,
            double rx, double rz,
            double rotation,
            int segments,
            int r, int g, int b, int alpha
    ) {
        segments = Math.max(12, Math.min(160,
                segments + (CONFIG.particleDensity - 2) * 16));

        for (int i = 0; i < segments; i++) {
            double a1 = Math.PI * 2 * i / segments;
            double a2 = Math.PI * 2 * (i + 1) / segments;

            double x1 = Math.cos(a1) * rx;
            double z1 = Math.sin(a1) * rz;

            double x2 = Math.cos(a2) * rx;
            double z2 = Math.sin(a2) * rz;

            double ax = x1 * Math.cos(rotation) - z1 * Math.sin(rotation);
            double az = x1 * Math.sin(rotation) + z1 * Math.cos(rotation);

            double bx = x2 * Math.cos(rotation) - z2 * Math.sin(rotation);
            double bz = x2 * Math.sin(rotation) + z2 * Math.cos(rotation);

            line(out, matrices,
                    x + ax, y, z + az,
                    x + bx, y, z + bz,
                    r, g, b, alpha);
        }
    }

    // =========================================================
    // LINE
    // =========================================================

    private static void line(
            VertexConsumer out,
            MatrixStack matrices,
            double x1, double y1, double z1,
            double x2, double y2, double z2,
            int r, int g, int b, int a
    ) {
        MatrixStack.Entry entry = matrices.peek();

        float dx = (float) (x2 - x1);
        float dy = (float) (y2 - y1);
        float dz = (float) (z2 - z1);

        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (length > 1.0e-5f) {
            dx /= length;
            dy /= length;
            dz /= length;
        }

        out.vertex(entry, (float) x1, (float) y1, (float) z1)
                .color(r, g, b, a)
                .normal(entry, dx, dy, dz);

        out.vertex(entry, (float) x2, (float) y2, (float) z2)
                .color(r, g, b, a)
                .normal(entry, dx, dy, dz);
    }

    // =========================================================
    // TARGET HUD
    // =========================================================

    private static void renderTargetHud(
            MinecraftClient client,
            net.minecraft.client.gui.DrawContext context
    ) {
        AbstractClientPlayerEntity target = getTargetPlayer(client);

        if (target == null) {
            targetHudEntityId = -1;
            targetHudHealth = 0.0f;
            return;
        }

        if (targetHudEntityId != target.getId()) {
            targetHudEntityId = target.getId();
            targetHudHealth = target.getHealth();
        }

        targetHudHealth +=
                (target.getHealth() - targetHudHealth) * 0.24f;

        int width = 196;
        int height = 58;

        int x = (context.getScaledWindowWidth() - width) / 2;
        int y = context.getScaledWindowHeight() - 112;

        int accent = CONFIG.softTheme
                ? 0xFFB5F5E3
                : 0xFF75E0C1;

        context.fill(x - 2, y - 2,
                x + width + 2, y + height + 2, 0x66000000);

        context.fill(x, y,
                x + width, y + height, 0xE9111420);

        context.fill(x, y,
                x + width, y + 2, accent);

        context.fill(x, y + 2,
                x + 3, y + height, accent);

        // Player head
        context.fill(x + 8, y + 9,
                x + 42, y + 43, 0xFF303747);

        PlayerSkinDrawer.draw(
                context,
                target.getSkinTextures(),
                x + 9, y + 10, 32
        );

        // Player name
        String name = target.getName().getString();

        if (name.length() > 18) {
            name = name.substring(0, 17) + "…";
        }

        context.drawTextWithShadow(
                client.textRenderer,
                Text.literal(name),
                x + 50, y + 9,
                0xFFF4F8F7
        );

        // Health
        float maxHealth = Math.max(1.0f, target.getMaxHealth());

        float actualHealth = Math.max(
                0.0f,
                Math.min(maxHealth, target.getHealth())
        );

        float ratio = Math.max(
                0.0f,
                Math.min(1.0f, targetHudHealth / maxHealth)
        );

        int healthColor = ratio > 0.60f
                ? 0xFF75E0C1
                : ratio > 0.30f
                ? 0xFFFFC56E
                : 0xFFEF7185;

        String healthText = String.format(
                java.util.Locale.ROOT,
                "%.1f / %.1f HP",
                actualHealth,
                maxHealth
        );

        context.drawText(
                client.textRenderer,
                Text.literal(healthText),
                x + 50, y + 24,
                0xFFB8C0D0,
                false
        );

        // Health bar
        int barX = x + 50;
        int barY = y + 42;
        int barWidth = width - 62;

        context.fill(
                barX, barY,
                barX + barWidth, barY + 7,
                0xFF343B49
        );

        int filled = Math.max(
                0,
                Math.min(barWidth, Math.round(barWidth * ratio))
        );

        if (filled > 0) {
            context.fill(
                    barX, barY,
                    barX + filled, barY + 7,
                    healthColor
            );

            context.fill(
                    barX, barY,
                    barX + filled, barY + 1,
                    0x66FFFFFF
            );
        }

        context.drawText(
                client.textRenderer,
                Text.literal("TARGET"),
                x + width - 48, y + 9,
                accent,
                false
        );
    }

    // =========================================================
    // MAIN HUD
    // =========================================================

    private static void renderHud(
            MinecraftClient client,
            net.minecraft.client.gui.DrawContext context
    ) {
        if (client.player == null || client.options.hudHidden) {
            return;
        }

        renderTargetHud(client, context);

        if (!CONFIG.hud) {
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

        // Damage tint
        if (CONFIG.damageTint && client.player.hurtTime > 0) {
            int alpha = Math.min(38, client.player.hurtTime * 4);

            context.fill(
                    0, 0,
                    context.getScaledWindowWidth(),
                    context.getScaledWindowHeight(),
                    (alpha << 24) | 0x00A34F76
            );
        }

        // Shadow
        context.fill(
                x - 2, y - 2,
                x + width + 2, y + height + 2,
                0x55000000
        );

        // Background
        context.fill(
                x, y,
                x + width, y + height,
                0xE9111420
        );

        // Accent edges
        context.fill(x, y, x + width, y + 2, accent);
        context.fill(x, y + 2, x + 3, y + height, accent);

        // Header
        context.drawTextWithShadow(
                client.textRenderer,
                Text.literal("AETHER"),
                x + 11, y + 9,
                0xFFF4F8F7
        );

        context.drawText(
                client.textRenderer,
                Text.literal("VISUALS"),
                x + 57, y + 9,
                accent,
                false
        );

        // FPS
        context.fill(
                x + width - 52, y + 7,
                x + width - 10, y + 24,
                0xFF292D40
        );

        context.drawCenteredTextWithShadow(
                client.textRenderer,
                Text.literal(client.getCurrentFps() + " FPS"),
                x + width - 31, y + 12,
                0xFFE2E5F0
        );

        // Divider
        context.fill(
                x + 10, y + 31,
                x + width - 10, y + 32,
                0x553D4355
        );

        int active = 0;

        if (CONFIG.movementTrail) active++;
        if (CONFIG.targetAura) active++;
        if (CONFIG.hitParticles) active++;
        if (CONFIG.jumpCircle) active++;
        if (CONFIG.targetRing3d) active++;
        if (CONFIG.chinaHat) active++;
        if (CONFIG.orbitingStars) active++;
        if (CONFIG.damageTint) active++;

        context.drawText(
                client.textRenderer,
                Text.literal(active + " VISUALS ACTIVE"),
                x + 11, y + 41,
                muted,
                false
        );

        context.fill(
                x + width - 18, y + 41,
                x + width - 12, y + 47,
                active > 0 ? 0xFF75E0C1 : 0xFF73798A
        );

        context.drawText(
                client.textRenderer,
                Text.literal("LIVE"),
                x + width - 49, y + 40,
                accent,
                false
        );
    }
}
message.txt
29 KB
