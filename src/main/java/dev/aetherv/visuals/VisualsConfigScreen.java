
package dev.aetherv.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class VisualsConfigScreen extends Screen {

    private static final int PANEL = 0xF0101420;
    private static final int SIDEBAR = 0xFF0C101A;
    private static final int CARD = 0xFF191F2D;
    private static final int CARD_HOVER = 0xFF222B3D;
    private static final int BORDER = 0xFF30394B;
    private static final int TEXT = 0xFFF3F5FC;
    private static final int MUTED = 0xFF8995AA;

    private int page = 0;

    private int panelX, panelY, panelW, panelH;
    private int sidebarW, contentX, contentW;

    private long lastFrame;
    private float openAnimation = 0f;
    private float pageAnimation = 1f;

    private final float[] toggleAnimations = new float[9];

    private int accent() {
        return AetherVisualsClient.CONFIG.softTheme
                ? 0xFFB49AFF
                : 0xFF62DCCF;
    }

    public VisualsConfigScreen() {
        super(Text.literal("Aether Visuals"));
    }

    @Override
    protected void init() {
        panelW = Math.min(760, width - 30);
        panelH = Math.min(450, height - 30);

        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        sidebarW = 76;
        contentX = panelX + sidebarW + 24;
        contentW = panelW - sidebarW - 48;

        lastFrame = System.currentTimeMillis();

        for (int i = 0; i < toggleAnimations.length; i++) {
            toggleAnimations[i] = getToggle(i) ? 1f : 0f;
        }
    }

    private float smooth(float current, float target, float speed, float delta) {
        float factor = 1f - (float) Math.exp(-speed * delta);
        return current + (target - current) * factor;
    }

    private int blend(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));

        int aa = (a >>> 24) & 255;
        int ar = (a >>> 16) & 255;
        int ag = (a >>> 8) & 255;
        int ab = a & 255;

        int ba = (b >>> 24) & 255;
        int br = (b >>> 16) & 255;
        int bg = (b >>> 8) & 255;
        int bb = b & 255;

        int ca = (int) (aa + (ba - aa) * t);
        int cr = (int) (ar + (br - ar) * t);
        int cg = (int) (ag + (bg - ag) * t);
        int cb = (int) (ab + (bb - ab) * t);

        return (ca << 24) | (cr << 16) | (cg << 8) | cb;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {

        long now = System.currentTimeMillis();
        float frameDelta = Math.min((now - lastFrame) / 1000f, 0.05f);
        lastFrame = now;

        openAnimation = smooth(openAnimation, 1f, 8f, frameDelta);
        pageAnimation = smooth(pageAnimation, 1f, 10f, frameDelta);

        int accent = accent();

        // Background
        context.fill(0, 0, width, height, 0xC9080B12);

        // Opening animation
        float scale = 0.94f + openAnimation * 0.06f;

        int animatedW = (int) (panelW * scale);
        int animatedH = (int) (panelH * scale);

        int px = panelX + (panelW - animatedW) / 2;
        int py = panelY + (panelH - animatedH) / 2;

        // Main panel
        context.fill(px - 2, py - 2,
                px + animatedW + 2, py + animatedH + 2,
                0xFF070910);

        context.fill(px, py,
                px + animatedW, py + animatedH,
                PANEL);

        // Accent top line
        context.fill(px, py,
                px + animatedW, py + 2,
                accent);

        // Sidebar
        context.fill(px, py + 2,
                px + sidebarW, py + animatedH,
                SIDEBAR);

        context.fill(px + sidebarW, py + 18,
                px + sidebarW + 1, py + animatedH - 18,
                BORDER);

        // Logo
        context.fill(px + 18, py + 17,
                px + 58, py + 57,
                0xFF202A3A);

        context.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("A"),
                px + 38,
                py + 31,
                accent
        );

        // Navigation
        navItem(context, mouseX, mouseY, 0, "✦", py + 82, accent);
        navItem(context, mouseX, mouseY, 1, "▣", py + 132, accent);
        navItem(context, mouseX, mouseY, 2, "⚙", py + 182, accent);

        context.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("V 1.0"),
                px + sidebarW / 2,
                py + animatedH - 28,
                MUTED
        );

        // Header
        String heading = switch (page) {
            case 0 -> "Visual Modules";
            case 1 -> "HUD Settings";
            default -> "Appearance";
        };

        String description = switch (page) {
            case 0 -> "Manage your visual effects and modules.";
            case 1 -> "Customize your in-game information display.";
            default -> "Personalize your Aether experience.";
        };

        context.drawTextWithShadow(
                textRenderer,
                Text.literal(heading),
                contentX,
                panelY + 22,
                TEXT
        );

        context.drawText(
                textRenderer,
                Text.literal(description),
                contentX,
                panelY + 40,
                MUTED,
                false
        );

        context.fill(contentX, panelY + 61,
                panelX + panelW - 22, panelY + 62,
                BORDER);

        // Content transition
        context.getMatrices().push();

        context.getMatrices().translate(
                (1f - pageAnimation) * 12f,
                0,
                0
        );

        int contentAlpha = (int) (255 * pageAnimation);

        if (page == 0) {
            renderModules(context, mouseX, mouseY);
        } else if (page == 1) {
            renderHud(context, mouseX, mouseY);
        } else {
            renderAppearance(context, mouseX, mouseY);
        }

        context.getMatrices().pop();

        // Footer
        int footerY = panelY + panelH - 22;

        context.drawText(
                textRenderer,
                Text.literal("AETHER VISUALS  /  PREMIUM INTERFACE"),
                contentX,
                footerY,
                MUTED,
                false
        );

        String close = "RIGHT SHIFT  ·  ESC TO CLOSE";

        context.drawText(
                textRenderer,
                Text.literal(close),
                panelX + panelW - textRenderer.getWidth(close) - 18,
                footerY,
                MUTED,
                false
        );
    }

    private void navItem(
            DrawContext context,
            int mouseX,
            int mouseY,
            int id,
            String symbol,
            int y,
            int accent
    ) {
        int x = panelX + 12;
        int w = sidebarW - 24;
        boolean selected = page == id;
        boolean hovered = inside(mouseX, mouseY, x, y - 10, w, 38);

        if (selected) {
            context.fill(x, y - 10, x + w, y + 28, 0xFF222B3C);
            context.fill(x, y - 10, x + 3, y + 28, accent);
        } else if (hovered) {
            context.fill(x, y - 10, x + w, y + 28, CARD_HOVER);
        }

        context.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(symbol),
                x + w / 2,
                y + 3,
                selected ? accent : MUTED
        );
    }

    private void renderModules(
            DrawContext context,
            int mouseX,
            int mouseY
    ) {
        int gapX = 12;
        int cardW = (contentW - gapX) / 2;
        int cardH = 64;
        int gapY = 10;
        int startY = panelY + 77;

        String[] names = {
                "Movement Trail",
                "Target Aura",
                "Hit Particles",
                "Jump Circle",
                "3D Target Ring",
                "China Hat",
                "Orbiting Stars",
                "Damage Tint"
        };

        String[] descriptions = {
                "Particles follow your movement.",
                "Orbit effect around nearby entities.",
                "Particles generated on hit.",
                "Ring effect when landing.",
                "3D marker around targets.",
                "Floating particle ring above you.",
                "Stars orbit around your player.",
                "Soft visual damage effect."
        };

        for (int i = 0; i < 8; i++) {
            int col = i % 2;
            int row = i / 2;

            int x = contentX + col * (cardW + gapX);
            int y = startY + row * (cardH + gapY);

            drawToggleCard(
                    context,
                    mouseX,
                    mouseY,
                    x,
                    y,
                    cardW,
                    cardH,
                    i,
                    names[i],
                    descriptions[i],
                    getToggle(i)
            );
        }
    }

    private void renderHud(
            DrawContext context,
            int mouseX,
            int mouseY
    ) {
        drawToggleCard(
                context,
                mouseX,
                mouseY,
                contentX,
                panelY + 77,
                contentW,
                64,
                8,
                "Minimal HUD",
                "Show the Aether status panel in-game.",
                AetherVisualsClient.CONFIG.hud
        );

        int y = panelY + 157;

        context.fill(contentX, y,
                contentX + contentW, y + 128,
                CARD);

        context.fill(contentX, y,
                contentX + 3, y + 128,
                accent());

        context.drawTextWithShadow(
                textRenderer,
                Text.literal("HUD PREVIEW"),
                contentX + 16,
                y + 14,
                TEXT
        );

        int previewX = contentX + 16;
        int previewY = y + 43;

        context.fill(previewX, previewY,
                previewX + 180, previewY + 65,
                0xE90B101B);

        context.fill(previewX, previewY,
                previewX + 2, previewY + 65,
                accent());

        context.drawTextWithShadow(
                textRenderer,
                Text.literal("AETHER"),
                previewX + 12,
                previewY + 9,
                accent()
        );

        context.drawText(
                textRenderer,
                Text.literal("Visuals: Active"),
                previewX + 12,
                previewY + 25,
                TEXT,
                false
        );

        context.drawText(
                textRenderer,
                Text.literal("FPS: 144"),
                previewX + 12,
                previewY + 40,
                MUTED,
                false
        );
    }

    private void renderAppearance(
            DrawContext context,
            int mouseX,
            int mouseY
    ) {
        drawActionCard(
                context,
                mouseX,
                mouseY,
                contentX,
                panelY + 77,
                contentW,
                72,
                "Accent Theme",
                AetherVisualsClient.CONFIG.softTheme ? "Violet" : "Mint",
                "Change the interface accent color.",
                "CHANGE",
                0
        );

        drawActionCard(
                context,
                mouseX,
                mouseY,
                contentX,
                panelY + 164,
                contentW,
                72,
                "Particle Density",
                "Level " + AetherVisualsClient.CONFIG.particleDensity + " / 4",
                "Adjust visual particle intensity.",
                "CYCLE",
                1
        );
    }

    private void drawToggleCard(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            int id,
            String title,
            String description,
            boolean enabled
    ) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);

        float target = enabled ? 1f : 0f;

        int background = hovered ? CARD_HOVER : CARD;

        context.fill(x, y, x + w, y + h, background);

        context.fill(x, y,
                x + 2, y + h,
                enabled ? accent() : BORDER);

        context.drawTextWithShadow(
                textRenderer,
                Text.literal("✦"),
                x + 13,
                y + 13,
                enabled ? accent() : MUTED
        );

        context.drawTextWithShadow(
                textRenderer,
                Text.literal(title),
                x + 30,
                y + 12,
                TEXT
        );

        context.drawText(
                textRenderer,
                Text.literal(description),
                x + 30,
                y + 32,
                MUTED,
                false
        );

        // Animated switch
        int switchW = 34;
        int switchH = 18;

        int sx = x + w - switchW - 14;
        int sy = y + (h - switchH) / 2;

        float animation = toggleAnimations[id];

        int offColor = 0xFF343E50;
        int onColor = 0xFF286D60;

        context.fill(
                sx,
                sy,
                sx + switchW,
                sy + switchH,
                blend(offColor, onColor, animation)
        );

        int knobX = sx + 3 + (int) (animation * 15);

        context.fill(
                knobX,
                sy + 3,
                knobX + 12,
                sy + 15,
                0xFFF5F7FC
        );
    }

    private void drawActionCard(
            DrawContext context,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            String title,
            String value,
            String description,
            String action,
            int id
    ) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);

        context.fill(
                x,
                y,
                x + w,
                y + h,
                hovered ? CARD_HOVER : CARD
        );

        context.fill(x, y, x + 2, y + h, accent());

        context.drawTextWithShadow(
                textRenderer,
                Text.literal(title),
                x + 15,
                y + 12,
                TEXT
        );

        context.drawText(
                textRenderer,
                Text.literal(description),
                x + 15,
                y + 32,
                MUTED,
                false
        );

        int bx = x + w - 130;

        context.fill(
                bx,
                y + 17,
                bx + 112,
                y + 49,
                hovered ? 0xFF38465D : 0xFF2A3548
        );

        context.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(value),
                bx + 56,
                y + 22,
                accent()
        );
    }

    private boolean getToggle(int id) {
        var config = AetherVisualsClient.CONFIG;

        return switch (id) {
            case 0 -> config.movementTrail;
            case 1 -> config.targetAura;
            case 2 -> config.hitParticles;
            case 3 -> config.jumpCircle;
            case 4 -> config.targetRing3d;
            case 5 -> config.chinaHat;
            case 6 -> config.orbitingStars;
            case 7 -> config.damageTint;
            case 8 -> config.hud;
            default -> false;
        };
    }

    private static boolean inside(
            double mouseX,
            double mouseY,
            int x,
            int y,
            int w,
            int h
    ) {
        return mouseX >= x
                && mouseX <= x + w
                && mouseY >= y
                && mouseY <= y + h;
    }

    @Override
    public void tick() {
        super.tick();

        float delta = 1f / 20f;

        for (int i = 0; i < toggleAnimations.length; i++) {
            float target = getToggle(i) ? 1f : 0f;

            toggleAnimations[i] = smooth(
                    toggleAnimations[i],
                    target,
                    12f,
                    delta
            );
        }
    }

    @Override
    public boolean mouseClicked(
            double mouseX,
            double mouseY,
            int button
    ) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        int navX = panelX + 12;
        int navW = sidebarW - 24;

        if (inside(mouseX, mouseY, navX, panelY + 72, navW, 38)) {
            changePage(0);
            return true;
        }

        if (inside(mouseX, mouseY, navX, panelY + 122, navW, 38)) {
            changePage(1);
            return true;
        }

        if (inside(mouseX, mouseY, navX, panelY + 172, navW, 38)) {
            changePage(2);
            return true;
        }

        if (page == 0) {
            int gapX = 12;
            int cardW = (contentW - gapX) / 2;
            int cardH = 64;
            int gapY = 10;
            int startY = panelY + 77;

            for (int i = 0; i < 8; i++) {
                int col = i % 2;
                int row = i / 2;

                int x = contentX + col * (cardW + gapX);
                int y = startY + row * (cardH + gapY);

                if (inside(mouseX, mouseY, x, y, cardW, cardH)) {
                    toggle(i);
                    return true;
                }
            }
        }

        if (page == 1) {
            if (inside(
                    mouseX,
                    mouseY,
                    contentX,
                    panelY + 77,
                    contentW,
                    64
            )) {
                toggle(8);
                return true;
            }
        }

        if (page == 2) {
            if (inside(
                    mouseX,
                    mouseY,
                    contentX,
                    panelY + 77,
                    contentW,
                    72
            )) {
                AetherVisualsClient.CONFIG.softTheme =
                        !AetherVisualsClient.CONFIG.softTheme;

                AetherVisualsClient.CONFIG.save();
                return true;
            }

            if (inside(
                    mouseX,
                    mouseY,
                    contentX,
                    panelY + 164,
                    contentW,
                    72
            )) {
                AetherVisualsClient.CONFIG.particleDensity =
                        AetherVisualsClient.CONFIG.particleDensity % 4 + 1;

                AetherVisualsClient.CONFIG.save();
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void changePage(int newPage) {
        if (page == newPage) return;

        page = newPage;
        pageAnimation = 0f;
    }

    private void toggle(int id) {
        var config = AetherVisualsClient.CONFIG;

        switch (id) {
            case 0 -> config.movementTrail = !config.movementTrail;
            case 1 -> config.targetAura = !config.targetAura;
            case 2 -> config.hitParticles = !config.hitParticles;
            case 3 -> config.jumpCircle = !config.jumpCircle;
            case 4 -> config.targetRing3d = !config.targetRing3d;
            case 5 -> config.chinaHat = !config.chinaHat;
            case 6 -> config.orbitingStars = !config.orbitingStars;
            case 7 -> config.damageTint = !config.damageTint;
            case 8 -> config.hud = !config.hud;
            default -> {
                return;
            }
        }

        config.save();
    }

    @Override
    public boolean keyPressed(
            int keyCode,
            int scanCode,
            int modifiers
    ) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE
                || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
