
package dev.aetherv.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class VisualsConfigScreen extends Screen {

    // COLORS
    private static final int BG = 0xE9080B12;
    private static final int PANEL = 0xFF111722;
    private static final int SIDEBAR = 0xFF0B111B;
    private static final int CARD = 0xFF192230;
    private static final int HOVER = 0xFF222D3C;
    private static final int BORDER = 0x403D4A5E;

    private static final int WHITE = 0xFFF5F6FA;
    private static final int GRAY = 0xFF9BA5B5;
    private static final int MUTED = 0xFF657184;

    private int page;

    private int panelX, panelY, panelW, panelH;
    private int sidebarW, contentX, contentW;

    private long lastFrame;

    private final float[] switchAnimations = new float[9];

    private int accent() {
        return 0xFFB49AFF;
    }

    public VisualsConfigScreen() {
        super(Text.literal("Aether Visuals"));
    }

    @Override
    protected void init() {

        panelW = Math.min(1100, width - 30);
        panelH = Math.min(650, height - 24);

        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        sidebarW = 72;

        contentX = panelX + sidebarW + 28;
        contentW = panelW - sidebarW - 52;

        lastFrame = System.currentTimeMillis();

        for (int i = 0; i < 9; i++) {
            switchAnimations[i] = getToggle(i) ? 1f : 0f;
        }
    }

    // ==========================================
    // ANIMATION
    // ==========================================

    private float animate(float current, float target,
                          float speed, float delta) {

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

    // ==========================================
    // ROUNDED RECTANGLE
    // ==========================================

    private void drawRounded(
            DrawContext ctx,
            int x,
            int y,
            int w,
            int h,
            int radius,
            int color
    ) {

        if (w <= 0 || h <= 0) return;

        radius = Math.max(0, Math.min(radius,
                Math.min(w / 2, h / 2)));

        for (int i = 0; i < h; i++) {

            float top = i < radius
                    ? radius - i - 0.5f : 0;

            float bottom = i >= h - radius
                    ? i - (h - radius) + 0.5f : 0;

            float distance = Math.max(top, bottom);

            int inset = 0;

            if (distance > 0) {
                inset = (int) Math.ceil(
                        radius - Math.sqrt(
                                Math.max(0,
                                        radius * radius - distance * distance)
                        )
                );
            }

            if (x + inset < x + w - inset) {
                ctx.fill(
                        x + inset,
                        y + i,
                        x + w - inset,
                        y + i + 1,
                        color
                );
            }
        }
    }

    // ==========================================
    // MAIN RENDER
    // ==========================================

    @Override
    public void render(
            DrawContext ctx,
            int mouseX,
            int mouseY,
            float delta
    ) {

        long now = System.currentTimeMillis();

        float dt = Math.min(
                (now - lastFrame) / 1000f,
                0.05f
        );

        lastFrame = now;

        int accent = accent();

        // Background
        ctx.fill(0, 0, width, height, BG);

        // Main panel
        drawRounded(
                ctx,
                panelX,
                panelY,
                panelW,
                panelH,
                8,
                PANEL
        );

        // Top accent
        ctx.fill(
                panelX + 8,
                panelY,
                panelX + panelW - 8,
                panelY + 3,
                accent
        );

        // Sidebar
        ctx.fill(
                panelX,
                panelY + 3,
                panelX + sidebarW,
                panelY + panelH - 3,
                SIDEBAR
        );

        ctx.fill(
                panelX + sidebarW,
                panelY + 15,
                panelX + sidebarW + 1,
                panelY + panelH - 15,
                BORDER
        );

        // Logo
        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("A"),
                panelX + sidebarW / 2,
                panelY + 27,
                accent
        );

        ctx.fill(
                panelX + 15,
                panelY + 68,
                panelX + sidebarW - 15,
                panelY + 69,
                BORDER
        );

        // Navigation
        nav(ctx, mouseX, mouseY, 0, "✦", panelY + 115);
        nav(ctx, mouseX, mouseY, 1, "▣", panelY + 177);
        nav(ctx, mouseX, mouseY, 2, "⚙", panelY + 239);

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("•"),
                panelX + sidebarW / 2,
                panelY + panelH - 30,
                MUTED
        );

        // Header
        String title = switch (page) {
            case 0 -> "Effects";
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
                panelY + 22,
                WHITE
        );

        ctx.drawText(
                textRenderer,
                Text.literal(subtitle),
                contentX,
                panelY + 40,
                GRAY,
                false
        );

        // Module counter
        if (page == 0) {

            String counter = "8/8";

            drawRounded(
                    ctx,
                    contentX + 130,
                    panelY + 14,
                    54,
                    29,
                    5,
                    CARD
            );

            ctx.drawCenteredTextWithShadow(
                    textRenderer,
                    Text.literal(counter),
                    contentX + 157,
                    panelY + 24,
                    WHITE
            );
        }

        // Brand
        String brand = "AETHER VISUALS";

        ctx.drawText(
                textRenderer,
                Text.literal(brand),
                panelX + panelW - textRenderer.getWidth(brand) - 25,
                panelY + 26,
                accent,
                false
        );

        ctx.fill(
                contentX,
                panelY + 59,
                panelX + panelW - 22,
                panelY + 60,
                BORDER
        );

        // Pages
        if (page == 0) {
            renderModules(ctx, mouseX, mouseY, dt);
        } else if (page == 1) {
            renderHud(ctx, mouseX, mouseY, dt);
        } else {
            renderAppearance(ctx, mouseX, mouseY);
        }

        // Footer
        ctx.fill(
                contentX,
                panelY + panelH - 55,
                panelX + panelW - 22,
                panelY + panelH - 54,
                BORDER
        );

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal("✦  A E T H E R   V I S U A L S"),
                contentX,
                panelY + panelH - 35,
                accent
        );

        String close = "RIGHT SHIFT TO CLOSE";

        ctx.drawText(
                textRenderer,
                Text.literal(close),
                panelX + panelW - textRenderer.getWidth(close) - 25,
                panelY + panelH - 35,
                MUTED,
                false
        );
    }

    // ==========================================
    // NAVIGATION
    // ==========================================

    private void nav(
            DrawContext ctx,
            int mouseX,
            int mouseY,
            int id,
            String icon,
            int y
    ) {

        int x = panelX + 10;
        int w = sidebarW - 20;

        boolean selected = page == id;
        boolean hovered = inside(mouseX, mouseY, x, y - 16, w, 46);

        if (selected) {

            drawRounded(
                    ctx,
                    x,
                    y - 16,
                    w,
                    46,
                    6,
                    0xFF29253C
            );

            ctx.fill(
                    x,
                    y - 16,
                    x + 3,
                    y + 30,
                    accent()
            );

        } else if (hovered) {

            drawRounded(
                    ctx,
                    x,
                    y - 16,
                    w,
                    46,
                    6,
                    CARD
            );
        }

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(icon),
                x + w / 2,
                y,
                selected ? accent() : GRAY
        );
    }

    // ==========================================
    // MODULES
    // ==========================================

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
                "Orbit around nearby entities.",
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

        int gap = 14;

        int cardW = (contentW - gap) / 2;
        int cardH = 64;

        int startY = panelY + 78;

        for (int i = 0; i < 8; i++) {

            int col = i % 2;
            int row = i / 2;

            int x = contentX + col * (cardW + gap);
            int y = startY + row * (cardH + 12);

            drawModule(
                    ctx,
                    mouseX,
                    mouseY,
                    x,
                    y,
                    cardW,
                    cardH,
                    i,
                    names[i],
                    descriptions[i],
                    icons[i],
                    dt
            );
        }
    }

    // ==========================================
    // SINGLE MODULE CARD
    // ==========================================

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

        boolean hovered = inside(
                mouseX, mouseY,
                x, y, w, h
        );

        // Smooth switch animation
        switchAnimations[id] = animate(
                switchAnimations[id],
                enabled ? 1f : 0f,
                13f,
                dt
        );

        float animation = switchAnimations[id];

        // Rounded card
        drawRounded(
                ctx,
                x,
                y,
                w,
                h,
                9,
                hovered ? HOVER : CARD
        );

        // Bottom border
        ctx.fill(
                x + 10,
                y + h - 1,
                x + w - 10,
                y + h,
                BORDER
        );

        // Icon background
        drawRounded(
                ctx,
                x + 12,
                y + 13,
                38,
                38,
                8,
                0xFF252D3B
        );

        // Icon
        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(icon),
                x + 31,
                y + 26,
                enabled ? WHITE : GRAY
        );

        // Title
        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(title),
                x + 62,
                y + 13,
                WHITE
        );

        // Description - prevents text from covering the switch
        int switchWidth = 40;
        int descriptionWidth = Math.max(
                20,
                w - 62 - switchWidth - 90
        );

        String trimmedDescription =
                textRenderer.trimToWidth(
                        description,
                        descriptionWidth
                );

        ctx.drawText(
                textRenderer,
                Text.literal(trimmedDescription),
                x + 62,
                y + 34,
                GRAY,
                false
        );

        // Arrow
        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("›"),
                x + w - 69,
                y + 23,
                hovered ? WHITE : MUTED
        );

        // White minimalist switch
        int sw = 36;
        int sh = 19;

        int sx = x + w - 51;
        int sy = y + (h - sh) / 2;

        int trackColor = mix(
                0xFF414B5A,
                0xFFF0F2F6,
                animation
        );

        drawRounded(
                ctx,
                sx,
                sy,
                sw,
                sh,
                10,
                trackColor
        );

        // Animated knob
        int knobX = sx + 2 + (int)(animation * 15);

        int knobColor = mix(
                0xFFB9C1CD,
                0xFF303846,
                animation
        );

        drawRounded(
                ctx,
                knobX,
                sy + 3,
                13,
                13,
                7,
                knobColor
        );
    }

    // ==========================================
    // HUD
    // ==========================================

    private void renderHud(
            DrawContext ctx,
            int mouseX,
            int mouseY,
            float dt
    ) {

        drawModule(
                ctx,
                mouseX,
                mouseY,
                contentX,
                panelY + 78,
                contentW,
                64,
                8,
                "Minimal HUD",
                "Display the Aether status panel in-game.",
                "▣",
                dt
        );

        int y = panelY + 165;

        drawRounded(
                ctx,
                contentX,
                y,
                contentW,
                155,
                9,
                CARD
        );

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal("LIVE PREVIEW"),
                contentX + 16,
                y + 15,
                WHITE
        );

        // Preview panel
        int px = contentX + 18;
        int py = y + 48;

        drawRounded(
                ctx,
                px,
                py,
                210,
                80,
                8,
                SIDEBAR
        );

        ctx.fill(
                px,
                py + 8,
                px + 2,
                py + 72,
                accent()
        );

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal("AETHER VISUALS"),
                px + 13,
                py + 10,
                accent()
        );

        ctx.drawText(
                textRenderer,
                Text.literal("Visuals: Active"),
                px + 13,
                py + 31,
                WHITE,
                false
        );

        ctx.drawText(
                textRenderer,
                Text.literal("FPS: --"),
                px + 13,
                py + 49,
                GRAY,
                false
        );
    }

    // ==========================================
    // APPEARANCE
    // ==========================================

    private void renderAppearance(
            DrawContext ctx,
            int mouseX,
            int mouseY
    ) {

        drawAction(
                ctx,
                mouseX,
                mouseY,
                contentX,
                panelY + 78,
                contentW,
                70,
                "Accent Theme",
                AetherVisualsClient.CONFIG.softTheme
                        ? "Violet" : "Mint",
                "Change the interface accent color."
        );

        drawAction(
                ctx,
                mouseX,
                mouseY,
                contentX,
                panelY + 162,
                contentW,
                70,
                "Particle Density",
                "Level "
                        + AetherVisualsClient.CONFIG.particleDensity
                        + " / 4",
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

        boolean hovered = inside(
                mouseX, mouseY,
                x, y, w, h
        );

        drawRounded(
                ctx,
                x, y, w, h,
                9,
                hovered ? HOVER : CARD
        );

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(title),
                x + 16,
                y + 14,
                WHITE
        );

        ctx.drawText(
                textRenderer,
                Text.literal(description),
                x + 16,
                y + 34,
                GRAY,
                false
        );

        drawRounded(
                ctx,
                x + w - 145,
                y + 18,
                125,
                34,
                7,
                0xFF252D3B
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(value + "  ›"),
                x + w - 82,
                y + 30,
                accent()
        );
    }

    // ==========================================
    // CONFIG
    // ==========================================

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

            default -> {
                return;
            }
        }

        c.save();
    }

    // ==========================================
    // MOUSE
    // ==========================================

    private static boolean inside(
            double mx,
            double my,
            int x,
            int y,
            int w,
            int h
    ) {

        return mx >= x && mx <= x + w
                && my >= y && my <= y + h;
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

        int nx = panelX + 10;
        int nw = sidebarW - 20;

        // Navigation
        if (inside(mouseX, mouseY,
                nx, panelY + 99, nw, 46)) {

            page = 0;
            return true;
        }

        if (inside(mouseX, mouseY,
                nx, panelY + 161, nw, 46)) {

            page = 1;
            return true;
        }

        if (inside(mouseX, mouseY,
                nx, panelY + 223, nw, 46)) {

            page = 2;
            return true;
        }

        // Modules
        if (page == 0) {

            int gap = 14;
            int cardW = (contentW - gap) / 2;
            int cardH = 64;
            int startY = panelY + 78;

            for (int i = 0; i < 8; i++) {

                int col = i % 2;
                int row = i / 2;

                int x = contentX + col * (cardW + gap);
                int y = startY + row * (cardH + 12);

                if (inside(mouseX, mouseY,
                        x, y, cardW, cardH)) {

                    toggle(i);
                    return true;
                }
            }
        }

        // HUD
        if (page == 1) {

            if (inside(
                    mouseX,
                    mouseY,
                    contentX,
                    panelY + 78,
                    contentW,
                    64
            )) {

                toggle(8);
                return true;
            }
        }

        // Appearance
        if (page == 2) {

            if (inside(
                    mouseX,
                    mouseY,
                    contentX,
                    panelY + 78,
                    contentW,
                    70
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
                    panelY + 162,
                    contentW,
                    70
            )) {

                AetherVisualsClient.CONFIG.particleDensity =
                        AetherVisualsClient.CONFIG.particleDensity % 4 + 1;

                AetherVisualsClient.CONFIG.save();

                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    // ==========================================
    // KEYBOARD
    // ==========================================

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

        return super.keyPressed(
                keyCode,
                scanCode,
                modifiers
        );
    }

    // ==========================================
    // GAME
    // ==========================================

    @Override
    public boolean shouldPause() {
        return false;
    }
}
