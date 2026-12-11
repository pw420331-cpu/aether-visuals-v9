
package dev.aetherv.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class VisualsConfigScreen extends Screen {

    private static final int WHITE = 0xFFF4F6FC;
    private static final int GRAY = 0xFF9BA5B8;
    private static final int MUTED = 0xFF667184;

    // Transparent interface
    private static final int BG = 0x55050910;
    private static final int PANEL = 0xCC0D121D;
    private static final int SIDEBAR = 0xBB090E18;
    private static final int CARD = 0xAA192231;
    private static final int HOVER = 0xCC293447;
    private static final int BORDER = 0x553C485D;

    private int page;

    private int panelX, panelY;
    private int panelW, panelH;

    private int sidebarW = 65;
    private int contentX, contentW;

    private boolean dragging;
    private double dragX, dragY;

    private long lastFrame;
    private float openAnimation;

    private final float[] switchAnimations = new float[9];

    private String search = "";

    private final String[] names = {
            "Movement Trail",
            "Target Aura",
            "Hit Particles",
            "Jump Circle",
            "3D Target Ring",
            "China Hat",
            "Orbiting Stars",
            "Damage Tint"
    };

    private final String[] descriptions = {
            "Particles follow your movement.",
            "An orbit around nearby entities.",
            "Particles generated on hit.",
            "A ring appears when you land.",
            "A marker around your targets.",
            "Floating particles above you.",
            "Stars circle around your player.",
            "A subtle tint when taking damage."
    };

    private final String[] symbols = {
            "✧", "✥", "✦", "◇",
            "✧", "✥", "✦", "◇"
    };

    public VisualsConfigScreen() {
        super(Text.literal("Aether Visuals"));
    }

    private int accent() {
        return WHITE;
    }

    @Override
    protected void init() {

        panelW = Math.min(1050, width - 30);
        panelH = Math.min(570, height - 24);

        if (panelX == 0) {
            panelX = (width - panelW) / 2;
            panelY = (height - panelH) / 2;
        }

        clampPosition();
        updateLayout();

        lastFrame = System.currentTimeMillis();

        for (int i = 0; i < 9; i++) {
            switchAnimations[i] = getToggle(i) ? 1f : 0f;
        }
    }

    private void updateLayout() {
        contentX = panelX + sidebarW + 28;
        contentW = panelW - sidebarW - 55;
    }

    private void clampPosition() {
        panelX = Math.max(0, Math.min(panelX, width - panelW));
        panelY = Math.max(0, Math.min(panelY, height - panelH));
    }

    private float animate(float current, float target,
                          float speed, float dt) {
        return current + (target - current)
                * (1f - (float) Math.exp(-speed * dt));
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
    public void render(DrawContext ctx, int mouseX,
                       int mouseY, float delta) {

        long now = System.currentTimeMillis();

        float dt = Math.min((now - lastFrame) / 1000f, 0.05f);
        lastFrame = now;

        openAnimation = animate(openAnimation, 1f, 8f, dt);

        updateLayout();

        // Transparent world background
        ctx.fill(0, 0, width, height, BG);

        int px = panelX;
        int py = panelY;

        int accent = accent();

        // Main panel
        ctx.fill(px - 1, py - 1,
                px + panelW + 1, py + panelH + 1,
                0x55000000);

        ctx.fill(px, py, px + panelW, py + panelH, PANEL);

        // Top highlight
        ctx.fill(px, py, px + panelW, py + 2, accent);

        // Sidebar
        ctx.fill(px, py + 2,
                px + sidebarW, py + panelH, SIDEBAR);

        ctx.fill(px + sidebarW, py + 10,
                px + sidebarW + 1, py + panelH - 10, BORDER);

        // Logo
        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("✧"),
                px + sidebarW / 2,
                py + 25,
                WHITE
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("A"),
                px + sidebarW / 2,
                py + 42,
                WHITE
        );

        ctx.fill(px + 16, py + 75,
                px + sidebarW - 16, py + 76, BORDER);

        // Navigation
        nav(ctx, mouseX, mouseY, 0, "✧", py + 105);
        nav(ctx, mouseX, mouseY, 1, "▣", py + 151);
        nav(ctx, mouseX, mouseY, 2, "⚙", py + 197);

        // Sidebar footer
        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("•"),
                px + sidebarW / 2,
                py + panelH - 30,
                MUTED
        );

        // Header
        String title = switch (page) {
            case 0 -> "Effects";
            case 1 -> "HUD Settings";
            default -> "Appearance";
        };

        String subtitle = switch (page) {
            case 0 -> "Customize your visual modules.";
            case 1 -> "Configure your Aether HUD.";
            default -> "Personalize your interface.";
        };

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(title),
                contentX,
                py + 24,
                WHITE
        );

        ctx.drawText(
                textRenderer,
                Text.literal(subtitle),
                contentX,
                py + 43,
                GRAY,
                false
        );

        // Brand
        String brand = "A E T H E R   V I S U A L S";

        ctx.drawText(
                textRenderer,
                Text.literal(brand),
                px + panelW - textRenderer.getWidth(brand) - 25,
                py + 27,
                WHITE,
                false
        );

        // Drag hint
        ctx.drawText(
                textRenderer,
                Text.literal("DRAG TO MOVE"),
                px + panelW - 120,
                py + 45,
                MUTED,
                false
        );

        ctx.fill(contentX, py + 72,
                px + panelW - 22, py + 73, BORDER);

        // Pages
        if (page == 0) {
            renderModules(ctx, mouseX, mouseY, dt);
        } else if (page == 1) {
            renderHud(ctx, mouseX, mouseY, dt);
        } else {
            renderAppearance(ctx, mouseX, mouseY);
        }

        // Footer
        ctx.fill(contentX, py + panelH - 43,
                px + panelW - 22, py + panelH - 42, BORDER);

        ctx.drawText(
                textRenderer,
                Text.literal("✧  A E T H E R   V I S U A L S"),
                contentX,
                py + panelH - 29,
                WHITE,
                false
        );

        String close = "RIGHT SHIFT TO CLOSE";

        ctx.drawText(
                textRenderer,
                Text.literal(close),
                px + panelW - textRenderer.getWidth(close) - 24,
                py + panelH - 29,
                GRAY,
                false
        );
    }

    // Navigation
    private void nav(DrawContext ctx, int mx, int my,
                     int id, String icon, int y) {

        int x = panelX + 10;
        int w = sidebarW - 20;

        boolean selected = page == id;
        boolean hovered = inside(mx, my, x, y - 10, w, 36);

        if (selected) {
            ctx.fill(x, y - 10, x + w, y + 26, 0x553C465A);
            ctx.fill(x, y - 10, x + 2, y + 26, WHITE);
        } else if (hovered) {
            ctx.fill(x, y - 10, x + w, y + 26, HOVER);
        }

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(icon),
                x + w / 2,
                y + 2,
                selected ? WHITE : GRAY
        );
    }

    // Modules
    private void renderModules(DrawContext ctx,
                               int mx, int my, float dt) {

        int enabled = 0;
        for (int i = 0; i < 8; i++) {
            if (getToggle(i)) enabled++;
        }

        String count = enabled + "/8 ACTIVE";

        ctx.drawText(
                textRenderer,
                Text.literal(count),
                contentX,
                panelY + 82,
                GRAY,
                false
        );

        int gap = 14;
        int cardW = (contentW - gap) / 2;
        int cardH = 70;
        int startY = panelY + 105;

        for (int i = 0; i < 8; i++) {

            int col = i % 2;
            int row = i / 2;

            int x = contentX + col * (cardW + gap);
            int y = startY + row * (cardH + 12);

            drawModule(ctx, mx, my, x, y,
                    cardW, cardH, i, dt);
        }
    }

    private void drawModule(DrawContext ctx,
                            int mx, int my,
                            int x, int y,
                            int w, int h,
                            int id, float dt) {

        boolean enabled = getToggle(id);
        boolean hovered = inside(mx, my, x, y, w, h);

        switchAnimations[id] = animate(
                switchAnimations[id],
                enabled ? 1f : 0f,
                14f,
                dt
        );

        float a = switchAnimations[id];

        // Card
        ctx.fill(x, y, x + w, y + h,
                hovered ? HOVER : CARD);

        ctx.fill(x, y + h - 1,
                x + w, y + h, BORDER);

        // Crystal icon - no square background
        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(symbols[id]),
                x + 29,
                y + 26,
                enabled ? WHITE : GRAY
        );

        // Module name
        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(names[id]),
                x + 58,
                y + 15,
                WHITE
        );

        // Description clipped to available width
        int descriptionWidth = w - 145;

        String description = textRenderer.trimToWidth(
                descriptions[id], descriptionWidth
        );

        ctx.drawText(
                textRenderer,
                Text.literal(description),
                x + 58,
                y + 35,
                GRAY,
                false
        );

        // Arrow
        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("›"),
                x + w - 65,
                y + 24,
                hovered ? WHITE : MUTED
        );

        // Animated switch
        int sw = 34;
        int sh = 17;

        int sx = x + w - 51;
        int sy = y + (h - sh) / 2;

        ctx.fill(sx, sy, sx + sw, sy + sh,
                mix(0xFF414B5C, 0xFFE9EDF5, a));

        int knobX = sx + 2 + (int)(a * 15);

        ctx.fill(knobX, sy + 2,
                knobX + 13, sy + 15,
                0xFF151B26);
    }

    // HUD
    private void renderHud(DrawContext ctx,
                           int mx, int my, float dt) {

        drawModule(ctx, mx, my,
                contentX, panelY + 105,
                contentW, 70, 8, dt);

        int y = panelY + 200;

        ctx.fill(contentX, y,
                contentX + contentW, y + 145, CARD);

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal("LIVE PREVIEW"),
                contentX + 16,
                y + 15,
                WHITE
        );

        int px = contentX + 18;
        int py = y + 48;

        ctx.fill(px, py, px + 205, py + 76,
                0xBB090E18);

        ctx.fill(px, py, px + 2, py + 76, WHITE);

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal("AETHER VISUALS"),
                px + 13, py + 10, WHITE
        );

        ctx.drawText(
                textRenderer,
                Text.literal("Visuals: Active"),
                px + 13, py + 30, GRAY, false
        );

        ctx.drawText(
                textRenderer,
                Text.literal("FPS: --"),
                px + 13, py + 48, GRAY, false
        );
    }

    // Appearance
    private void renderAppearance(DrawContext ctx,
                                  int mx, int my) {

        drawAction(ctx, mx, my,
                contentX, panelY + 105,
                contentW, 65,
                "Accent Theme",
                AetherVisualsClient.CONFIG.softTheme
                        ? "Violet" : "Mint");

        drawAction(ctx, mx, my,
                contentX, panelY + 185,
                contentW, 65,
                "Particle Density",
                "Level " +
                        AetherVisualsClient.CONFIG.particleDensity
                        + " / 4");
    }

    private void drawAction(DrawContext ctx,
                            int mx, int my,
                            int x, int y, int w, int h,
                            String title, String value) {

        boolean hovered = inside(mx, my, x, y, w, h);

        ctx.fill(x, y, x + w, y + h,
                hovered ? HOVER : CARD);

        ctx.fill(x, y + h - 1,
                x + w, y + h, BORDER);

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(title),
                x + 16, y + 13, WHITE
        );

        ctx.drawText(
                textRenderer,
                Text.literal(value + "   ›"),
                x + w - textRenderer.getWidth(value) - 35,
                y + 25,
                WHITE,
                false
        );
    }

    // Config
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

    private static boolean inside(double mx, double my,
                                  int x, int y, int w, int h) {
        return mx >= x && mx <= x + w
                && my >= y && my <= y + h;
    }

    // Mouse
    @Override
    public boolean mouseClicked(double mx,
                                double my, int button) {

        if (button != 0) {
            return super.mouseClicked(mx, my, button);
        }

        // Drag using the top header area
        if (inside(mx, my, panelX + sidebarW,
                panelY, panelW - sidebarW, 65)) {

            dragging = true;
            dragX = mx - panelX;
            dragY = my - panelY;
            return true;
        }

        int nx = panelX + 10;
        int nw = sidebarW - 20;

        if (inside(mx, my, nx, panelY + 95, nw, 36)) {
            page = 0;
            return true;
        }

        if (inside(mx, my, nx, panelY + 141, nw, 36)) {
            page = 1;
            return true;
        }

        if (inside(mx, my, nx, panelY + 187, nw, 36)) {
            page = 2;
            return true;
        }

        if (page == 0) {

            int gap = 14;
            int cardW = (contentW - gap) / 2;
            int cardH = 70;
            int startY = panelY + 105;

            for (int i = 0; i < 8; i++) {

                int col = i % 2;
                int row = i / 2;

                int x = contentX + col * (cardW + gap);
                int y = startY + row * (cardH + 12);

                if (inside(mx, my, x, y, cardW, cardH)) {
                    toggle(i);
                    return true;
                }
            }
        }

        if (page == 1) {
            if (inside(mx, my, contentX,
                    panelY + 105, contentW, 70)) {
                toggle(8);
                return true;
            }
        }

        if (page == 2) {

            if (inside(mx, my, contentX,
                    panelY + 105, contentW, 65)) {

                AetherVisualsClient.CONFIG.softTheme =
                        !AetherVisualsClient.CONFIG.softTheme;

                AetherVisualsClient.CONFIG.save();
                return true;
            }

            if (inside(mx, my, contentX,
                    panelY + 185, contentW, 65)) {

                AetherVisualsClient.CONFIG.particleDensity =
                        AetherVisualsClient.CONFIG.particleDensity % 4 + 1;

                AetherVisualsClient.CONFIG.save();
                return true;
            }
        }

        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my,
                                int button, double dx, double dy) {

        if (dragging && button == 0) {

            panelX = (int)(mx - dragX);
            panelY = (int)(my - dragY);

            clampPosition();
            updateLayout();

            return true;
        }

        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx,
                                 double my, int button) {

        if (button == 0 && dragging) {
            dragging = false;
            return true;
        }

        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode,
                              int scanCode, int modifiers) {

        if (keyCode == GLFW.GLFW_KEY_ESCAPE ||
                keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {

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
