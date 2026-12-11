
package dev.aetherv.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class VisualsConfigScreen extends Screen {

    private static final int BG = 0xE9080B12;
    private static final int PANEL = 0xE9111621;
    private static final int SIDEBAR = 0xE90B1019;
    private static final int CARD = 0xB8202937;
    private static final int HOVER = 0xD12B3545;
    private static final int BORDER = 0x403D4A5E;
    private static final int WHITE = 0xFFF3F5FA;
    private static final int GRAY = 0xFF9BA5B5;
    private static final int MUTED = 0xFF657184;

    private int page;
    private int panelX, panelY, panelW, panelH;
    private int sidebarW, contentX, contentW;

    private long lastFrame;
    private float openAnimation;
    private float[] switchAnimations = new float[9];

    private int accent() {
        return AetherVisualsClient.CONFIG.softTheme
                ? 0xFFB49AFF : 0xFF62DCCF;
    }

    public VisualsConfigScreen() {
        super(Text.literal("Aether Visuals"));
    }

    @Override
    protected void init() {
        panelW = Math.min(850, width - 30);
        panelH = Math.min(430, height - 24);

        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        sidebarW = 58;
        contentX = panelX + sidebarW + 22;
        contentW = panelW - sidebarW - 40;

        lastFrame = System.currentTimeMillis();

        for (int i = 0; i < 9; i++) {
            switchAnimations[i] = getToggle(i) ? 1f : 0f;
        }
    }

    private float animate(float current, float target, float speed, float delta) {
        return current + (target - current)
                * (1f - (float) Math.exp(-speed * delta));
    }

    private int mix(int a, int b, float t) {
        t = Math.max(0, Math.min(1, t));

        int aa = (a >>> 24) & 255;
        int ar = (a >>> 16) & 255;
        int ag = (a >>> 8) & 255;
        int ab = a & 255;

        int ba = (b >>> 24) & 255;
        int br = (b >>> 16) & 255;
        int bg = (b >>> 8) & 255;
        int bb = b & 255;

        return ((int)(aa + (ba - aa) * t) << 24)
                | ((int)(ar + (br - ar) * t) << 16)
                | ((int)(ag + (bg - ag) * t) << 8)
                | (int)(ab + (bb - ab) * t);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {

        long now = System.currentTimeMillis();
        float dt = Math.min((now - lastFrame) / 1000f, 0.05f);
        lastFrame = now;

        openAnimation = animate(openAnimation, 1f, 7f, dt);

        int accent = accent();

        // Background
        ctx.fill(0, 0, width, height, BG);

        // Panel opening animation
        float scale = 0.96f + openAnimation * 0.04f;

        int w = (int)(panelW * scale);
        int h = (int)(panelH * scale);

        int px = panelX + (panelW - w) / 2;
        int py = panelY + (panelH - h) / 2;

        // Main window
        ctx.fill(px - 1, py - 1, px + w + 1, py + h + 1, 0xFF05070C);
        ctx.fill(px, py, px + w, py + h, PANEL);

        // Sidebar
        ctx.fill(px, py, px + sidebarW, py + h, SIDEBAR);
        ctx.fill(px + sidebarW, py + 12,
                px + sidebarW + 1, py + h - 12, BORDER);

        // Logo
        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("A"),
                px + sidebarW / 2,
                py + 20,
                accent
        );

        ctx.fill(px + 16, py + 47,
                px + sidebarW - 16, py + 48, BORDER);

        // Navigation
        nav(ctx, mouseX, mouseY, 0, "✦", py + 72);
        nav(ctx, mouseX, mouseY, 1, "▣", py + 116);
        nav(ctx, mouseX, mouseY, 2, "⚙", py + 160);

        // Sidebar bottom
        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("•"),
                px + sidebarW / 2,
                py + h - 25,
                MUTED
        );

        // Header
        String title = switch (page) {
            case 0 -> "Visual Modules";
            case 1 -> "HUD Settings";
            default -> "Appearance";
        };

        String subtitle = switch (page) {
            case 0 -> "Manage your Aether visual modules.";
            case 1 -> "Customize your in-game HUD.";
            default -> "Customize your interface.";
        };

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(title),
                contentX,
                panelY + 17,
                WHITE
        );

        ctx.drawText(
                textRenderer,
                Text.literal(subtitle),
                contentX,
                panelY + 33,
                GRAY,
                false
        );

        // Header right
        String brand = "AETHER VISUALS";

        ctx.drawText(
                textRenderer,
                Text.literal(brand),
                panelX + panelW - textRenderer.getWidth(brand) - 20,
                panelY + 20,
                accent,
                false
        );

        ctx.fill(contentX, panelY + 52,
                panelX + panelW - 17, panelY + 53, BORDER);

        // Content
        if (page == 0) {
            renderModules(ctx, mouseX, mouseY, dt);
        } else if (page == 1) {
            renderHud(ctx, mouseX, mouseY, dt);
        } else {
            renderAppearance(ctx, mouseX, mouseY);
        }

        // Footer
        String footer = "AETHER VISUALS  /  SETTINGS";

        ctx.drawText(
                textRenderer,
                Text.literal(footer),
                contentX,
                panelY + panelH - 17,
                MUTED,
                false
        );

        String close = "RIGHT SHIFT  ·  ESC";

        ctx.drawText(
                textRenderer,
                Text.literal(close),
                panelX + panelW - textRenderer.getWidth(close) - 18,
                panelY + panelH - 17,
                MUTED,
                false
        );
    }

    private void nav(
            DrawContext ctx,
            int mouseX,
            int mouseY,
            int id,
            String icon,
            int y
    ) {
        int x = panelX + 9;
        int w = sidebarW - 18;

        boolean selected = page == id;
        boolean hovered = inside(mouseX, mouseY, x, y - 7, w, 30);

        if (selected) {
            ctx.fill(x, y - 7, x + w, y + 23, 0xFF252E3D);
            ctx.fill(x, y - 7, x + 2, y + 23, accent());
        } else if (hovered) {
            ctx.fill(x, y - 7, x + w, y + 23, CARD);
        }

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(icon),
                x + w / 2,
                y + 2,
                selected ? accent() : GRAY
        );
    }

    // =====================================================
    // MODULES
    // =====================================================

    private void renderModules(
            DrawContext ctx,
            int mouseX,
            int mouseY,
            float dt
    ) {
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
                "An orbit around nearby entities.",
                "Particles generated on hit.",
                "A ring appears when you land.",
                "A marker around your targets.",
                "Floating particles above you.",
                "Stars circle around your player.",
                "A subtle tint when taking damage."
        };

        String[] icons = {
                "✧", "✥", "✦", "◉",
                "◎", "✧", "✦", "◈"
        };

        int gap = 9;
        int cardW = (contentW - gap) / 2;
        int cardH = 54;
        int startY = panelY + 65;

        for (int i = 0; i < 8; i++) {
            int col = i % 2;
            int row = i / 2;

            int x = contentX + col * (cardW + gap);
            int y = startY + row * (cardH + 8);

            drawModule(
                    ctx, mouseX, mouseY,
                    x, y, cardW, cardH,
                    i, names[i], descriptions[i], icons[i], dt
            );
        }
    }

    private void drawModule(
            DrawContext ctx,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            int id,
            String title,
            String description,
            String icon,
            float dt
    ) {
        boolean enabled = getToggle(id);
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);

        switchAnimations[id] = animate(
                switchAnimations[id],
                enabled ? 1f : 0f,
                13f,
                dt
        );

        float animation = switchAnimations[id];

        // Card
        ctx.fill(
                x, y, x + w, y + h,
                hovered ? HOVER : CARD
        );

        // Border
        ctx.fill(x, y + h - 1, x + w, y + h, BORDER);

        // Icon background
        ctx.fill(
                x + 10, y + 12,
                x + 40, y + 42,
                0x442E394B
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(icon),
                x + 25,
                y + 22,
                enabled ? accent() : GRAY
        );

        // Title
        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(title),
                x + 48,
                y + 11,
                WHITE
        );

        // Description
        ctx.drawText(
                textRenderer,
                Text.literal(description),
                x + 48,
                y + 27,
                GRAY,
                false
        );

        // Small arrow
        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("›"),
                x + w - 61,
                y + 18,
                hovered ? WHITE : MUTED
        );

        // Switch
        int sw = 34;
        int sh = 17;

        int sx = x + w - 48;
        int sy = y + (h - sh) / 2;

        ctx.fill(
                sx, sy,
                sx + sw, sy + sh,
                mix(0xFF394253, 0xFF327C6C, animation)
        );

        int knobX = sx + 2 + (int)(animation * 15);

        ctx.fill(
                knobX, sy + 2,
                knobX + 13, sy + 15,
                0xFFF4F6FA
        );
    }

    // =====================================================
    // HUD
    // =====================================================

    private void renderHud(
            DrawContext ctx,
            int mouseX,
            int mouseY,
            float dt
    ) {
        drawModule(
                ctx, mouseX, mouseY,
                contentX, panelY + 65,
                contentW, 54,
                8,
                "Minimal HUD",
                "Display the Aether status panel in-game.",
                "▣",
                dt
        );

        int y = panelY + 135;

        ctx.fill(contentX, y,
                contentX + contentW, y + 120, CARD);

        ctx.fill(contentX, y + 119,
                contentX + contentW, y + 120, BORDER);

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal("LIVE PREVIEW"),
                contentX + 14,
                y + 12,
                WHITE
        );

        int px = contentX + 15;
        int py = y + 39;

        ctx.fill(px, py, px + 190, py + 65, 0xE90B1019);
        ctx.fill(px, py, px + 2, py + 65, accent());

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal("AETHER"),
                px + 12, py + 8, accent()
        );

        ctx.drawText(
                textRenderer,
                Text.literal("Visuals: Active"),
                px + 12, py + 25, WHITE, false
        );

        ctx.drawText(
                textRenderer,
                Text.literal("FPS: --"),
                px + 12, py + 41, GRAY, false
        );
    }

    // =====================================================
    // APPEARANCE
    // =====================================================

    private void renderAppearance(
            DrawContext ctx,
            int mouseX,
            int mouseY
    ) {
        drawAction(
                ctx, mouseX, mouseY,
                contentX, panelY + 65,
                contentW, 62,
                "Accent Theme",
                AetherVisualsClient.CONFIG.softTheme ? "Violet" : "Mint",
                "Change the interface accent color."
        );

        drawAction(
                ctx, mouseX, mouseY,
                contentX, panelY + 138,
                contentW, 62,
                "Particle Density",
                "Level " + AetherVisualsClient.CONFIG.particleDensity + " / 4",
                "Change visual particle intensity."
        );
    }

    private void drawAction(
            DrawContext ctx,
            int mouseX,
            int mouseY,
            int x,
            int y,
            int w,
            int h,
            String title,
            String value,
            String description
    ) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);

        ctx.fill(x, y, x + w, y + h, hovered ? HOVER : CARD);
        ctx.fill(x, y + h - 1, x + w, y + h, BORDER);

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(title),
                x + 14, y + 12, WHITE
        );

        ctx.drawText(
                textRenderer,
                Text.literal(description),
                x + 14, y + 31, GRAY, false
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(value + "   ›"),
                x + w - 75,
                y + 24,
                accent()
        );
    }

    // =====================================================
    // CONFIG
    // =====================================================

    private boolean getToggle(int id) {
        var c = AetherVisualsClient.CONFIG;

        return switch (id) {
            case 0 -> c.movementTrail;
            case 1 -> c.targetAura;
            case 2 -> c.hitParticles;
            case 3 -> c.jumpCircle;
            case 4 -> c.targetRing3d;
            case 5 -> c.chinaHat;
            case 6 -> c.orbitingStars;
            case 7 -> c.damageTint;
            case 8 -> c.hud;
            default -> false;
        };
    }

    private void toggle(int id) {
        var c = AetherVisualsClient.CONFIG;

        switch (id) {
            case 0 -> c.movementTrail = !c.movementTrail;
            case 1 -> c.targetAura = !c.targetAura;
            case 2 -> c.hitParticles = !c.hitParticles;
            case 3 -> c.jumpCircle = !c.jumpCircle;
            case 4 -> c.targetRing3d = !c.targetRing3d;
            case 5 -> c.chinaHat = !c.chinaHat;
            case 6 -> c.orbitingStars = !c.orbitingStars;
            case 7 -> c.damageTint = !c.damageTint;
            case 8 -> c.hud = !c.hud;
            default -> { return; }
        }

        c.save();
    }

    private static boolean inside(
            double mx, double my,
            int x, int y, int w, int h
    ) {
        return mx >= x && mx <= x + w
                && my >= y && my <= y + h;
    }

    // =====================================================
    // MOUSE
    // =====================================================

    @Override
    public boolean mouseClicked(
            double mouseX,
            double mouseY,
            int button
    ) {
        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        int nx = panelX + 9;
        int nw = sidebarW - 18;

        if (inside(mouseX, mouseY, nx, panelY + 65, nw, 30)) {
            page = 0;
            return true;
        }

        if (inside(mouseX, mouseY, nx, panelY + 109, nw, 30)) {
            page = 1;
            return true;
        }

        if (inside(mouseX, mouseY, nx, panelY + 153, nw, 30)) {
            page = 2;
            return true;
        }

        if (page == 0) {
            int gap = 9;
            int cardW = (contentW - gap) / 2;
            int cardH = 54;
            int startY = panelY + 65;

            for (int i = 0; i < 8; i++) {
                int col = i % 2;
                int row = i / 2;

                int x = contentX + col * (cardW + gap);
                int y = startY + row * (cardH + 8);

                if (inside(mouseX, mouseY, x, y, cardW, cardH)) {
                    toggle(i);
                    return true;
                }
            }
        }

        if (page == 1) {
            if (inside(
                    mouseX, mouseY,
                    contentX, panelY + 65,
                    contentW, 54
            )) {
                toggle(8);
                return true;
            }
        }

        if (page == 2) {
            if (inside(
                    mouseX, mouseY,
                    contentX, panelY + 65,
                    contentW, 62
            )) {
                AetherVisualsClient.CONFIG.softTheme =
                        !AetherVisualsClient.CONFIG.softTheme;

                AetherVisualsClient.CONFIG.save();
                return true;
            }

            if (inside(
                    mouseX, mouseY,
                    contentX, panelY + 138,
                    contentW, 62
            )) {
                AetherVisualsClient.CONFIG.particleDensity =
                        AetherVisualsClient.CONFIG.particleDensity % 4 + 1;

                AetherVisualsClient.CONFIG.save();
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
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
