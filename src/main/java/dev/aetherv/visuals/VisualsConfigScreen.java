
package dev.aetherv.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class VisualsConfigScreen extends Screen {

    // COLORS
    private static final int BACKGROUND = 0xE9080B13;
    private static final int PANEL = 0xFF101520;
    private static final int SIDEBAR = 0xFF0B101A;
    private static final int CARD = 0xFF171E2B;
    private static final int CARD_HOVER = 0xFF202A3A;
    private static final int BORDER = 0xFF293345;
    private static final int WHITE = 0xFFF4F6FC;
    private static final int GRAY = 0xFF9BA8BD;
    private static final int MUTED = 0xFF66738A;
    private static final int GREEN = 0xFF36BDA5;

    private int page = 0;

    private int panelX, panelY, panelW, panelH;
    private int sidebarW, contentX, contentW;

    private float[] animations = new float[9];

    private String search = "";
    private boolean searching = false;

    private long lastFrame;

    public VisualsConfigScreen() {
        super(Text.literal("Aether Visuals"));
    }

    private int accent() {
        return AetherVisualsClient.CONFIG.softTheme
                ? 0xFFB58AFF : 0xFF65DCCB;
    }

    @Override
    protected void init() {
        panelW = Math.min(1050, width - 20);
        panelH = Math.min(500, height - 20);

        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        sidebarW = 66;

        contentX = panelX + sidebarW + 26;
        contentW = panelW - sidebarW - 48;

        lastFrame = System.currentTimeMillis();

        for (int i = 0; i < 9; i++) {
            animations[i] = getToggle(i) ? 1f : 0f;
        }
    }

    // ANIMATION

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

    private static boolean inside(double mx, double my,
                                  int x, int y, int w, int h) {
        return mx >= x && mx <= x + w
                && my >= y && my <= y + h;
    }

    // MAIN RENDER

    @Override
    public void render(DrawContext ctx, int mouseX,
                       int mouseY, float delta) {

        long now = System.currentTimeMillis();
        float dt = Math.min((now - lastFrame) / 1000f, 0.05f);
        lastFrame = now;

        int accent = accent();

        // Background
        ctx.fill(0, 0, width, height, BACKGROUND);

        // Main panel
        ctx.fill(panelX - 1, panelY - 1,
                panelX + panelW + 1, panelY + panelH + 1,
                0xFF05070B);

        ctx.fill(panelX, panelY,
                panelX + panelW, panelY + panelH, PANEL);

        // Accent top line
        ctx.fill(panelX, panelY,
                panelX + panelW, panelY + 2, accent);

        // Sidebar
        renderSidebar(ctx, mouseX, mouseY);

        // Header
        renderHeader(ctx, mouseX, mouseY);

        // Content
        if (page == 0) {
            renderEffects(ctx, mouseX, mouseY, dt);
        } else if (page == 1) {
            renderHud(ctx, mouseX, mouseY, dt);
        } else {
            renderAppearance(ctx, mouseX, mouseY);
        }

        // Footer
        ctx.fill(contentX, panelY + panelH - 43,
                panelX + panelW - 20,
                panelY + panelH - 42, BORDER);

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal("✦  A E T H E R   V I S U A L S"),
                contentX,
                panelY + panelH - 27,
                accent
        );

        String close = "RIGHT SHIFT TO CLOSE";

        ctx.drawText(
                textRenderer,
                Text.literal(close),
                panelX + panelW - textRenderer.getWidth(close) - 22,
                panelY + panelH - 27,
                MUTED,
                false
        );
    }

    // SIDEBAR

    private void renderSidebar(DrawContext ctx,
                               int mouseX, int mouseY) {

        ctx.fill(panelX, panelY,
                panelX + sidebarW, panelY + panelH, SIDEBAR);

        ctx.fill(panelX + sidebarW, panelY + 15,
                panelX + sidebarW + 1,
                panelY + panelH - 15, BORDER);

        // AETHER LOGO
        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("A"),
                panelX + sidebarW / 2,
                panelY + 24,
                accent()
        );

        ctx.fill(panelX + 17, panelY + 62,
                panelX + sidebarW - 17,
                panelY + 63, BORDER);

        // Navigation
        drawNav(ctx, mouseX, mouseY, 0, "✦", panelY + 91);
        drawNav(ctx, mouseX, mouseY, 1, "▣", panelY + 137);
        drawNav(ctx, mouseX, mouseY, 2, "⚙", panelY + 183);

        ctx.fill(panelX + 17, panelY + 220,
                panelX + sidebarW - 17,
                panelY + 221, BORDER);

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("•"),
                panelX + sidebarW / 2,
                panelY + panelH - 31,
                MUTED
        );
    }

    private void drawNav(DrawContext ctx, int mouseX,
                         int mouseY, int id,
                         String icon, int y) {

        int x = panelX + 9;
        int w = sidebarW - 18;
        int h = 36;

        boolean selected = page == id;
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);

        if (selected) {
            ctx.fill(x, y, x + w, y + h, 0xFF25253C);
            ctx.fill(x, y, x + 3, y + h, accent());
        } else if (hovered) {
            ctx.fill(x, y, x + w, y + h, CARD_HOVER);
        }

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(icon),
                x + w / 2,
                y + 12,
                selected ? accent() : GRAY
        );
    }

    // HEADER

    private void renderHeader(DrawContext ctx,
                             int mouseX, int mouseY) {

        String heading = switch (page) {
            case 0 -> "Effects";
            case 1 -> "HUD";
            default -> "Appearance";
        };

        String count = getEnabledCount() + "/8";

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(heading),
                contentX,
                panelY + 23,
                WHITE
        );

        int titleWidth = textRenderer.getWidth(heading);

        ctx.fill(contentX + titleWidth + 13,
                panelY + 21,
                contentX + titleWidth + 57,
                panelY + 44, CARD_HOVER);

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(count),
                contentX + titleWidth + 35,
                panelY + 28,
                GRAY
        );

        // Search field
        int searchW = Math.min(245, Math.max(150, contentW / 3));
        int searchX = panelX + panelW - searchW - 83;
        int searchY = panelY + 16;

        boolean hover = inside(mouseX, mouseY,
                searchX, searchY, searchW, 34);

        ctx.fill(searchX, searchY,
                searchX + searchW, searchY + 34,
                hover || searching ? CARD_HOVER : CARD);

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal("⌕"),
                searchX + 11,
                searchY + 10,
                GRAY
        );

        String searchText = search.isEmpty()
                ? "Search..."
                : search;

        int available = searchW - 43;

        searchText = textRenderer.trimToWidth(
                searchText, available
        );

        ctx.drawText(
                textRenderer,
                Text.literal(searchText),
                searchX + 36,
                searchY + 12,
                search.isEmpty() ? MUTED : WHITE,
                false
        );

        // Search cursor
        if (searching && (System.currentTimeMillis() / 500) % 2 == 0) {
            int cursorX = searchX + 36
                    + textRenderer.getWidth(searchText);

            if (cursorX < searchX + searchW - 8) {
                ctx.fill(cursorX, searchY + 9,
                        cursorX + 1, searchY + 24, accent());
            }
        }

        // Close button
        int closeX = panelX + panelW - 55;

        ctx.fill(closeX, searchY,
                closeX + 35, searchY + 34,
                inside(mouseX, mouseY, closeX, searchY, 35, 34)
                        ? CARD_HOVER : CARD);

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("×"),
                closeX + 17,
                searchY + 10,
                WHITE
        );

        ctx.fill(contentX, panelY + 62,
                panelX + panelW - 20,
                panelY + 63, BORDER);
    }

    // EFFECTS

    private static final String[] NAMES = {
            "Movement Trail",
            "Target Aura",
            "Hit Particles",
            "Jump Circle",
            "3D Target Ring",
            "China Hat",
            "Orbiting Stars",
            "Damage Tint"
    };

    private static final String[] DESCRIPTIONS = {
            "Particles follow your movement.",
            "Orbit around nearby entities.",
            "Particles generated on hit.",
            "A ring appears when you land.",
            "A marker around your targets.",
            "Floating particles above you.",
            "Stars circle around your player.",
            "A subtle tint when taking damage."
    };

    private static final String[] ICONS = {
            "✧", "✥", "✦", "◉",
            "◎", "✧", "✦", "◈"
    };

    private int[] getVisibleModules() {
        int[] temp = new int[8];
        int count = 0;

        for (int i = 0; i < 8; i++) {
            if (search.isEmpty()
                    || NAMES[i].toLowerCase().contains(search.toLowerCase())
                    || DESCRIPTIONS[i].toLowerCase().contains(search.toLowerCase())) {
                temp[count++] = i;
            }
        }

        int[] result = new int[count];
        System.arraycopy(temp, 0, result, 0, count);
        return result;
    }

    private int cardHeight() {
        return Math.max(42, Math.min(62, (panelH - 160) / 4));
    }

    private void renderEffects(DrawContext ctx,
                               int mouseX, int mouseY, float dt) {

        int[] visible = getVisibleModules();

        int gapX = 14;
        int gapY = 10;

        int cardW = (contentW - gapX) / 2;
        int cardH = cardHeight();

        int startY = panelY + 77;

        for (int i = 0; i < visible.length; i++) {

            int id = visible[i];

            int col = i % 2;
            int row = i / 2;

            int x = contentX + col * (cardW + gapX);
            int y = startY + row * (cardH + gapY);

            drawModule(
                    ctx, mouseX, mouseY,
                    x, y, cardW, cardH,
                    id, NAMES[id],
                    DESCRIPTIONS[id], ICONS[id], dt
            );
        }

        if (visible.length == 0) {
            ctx.drawCenteredTextWithShadow(
                    textRenderer,
                    Text.literal("No modules found"),
                    contentX + contentW / 2,
                    panelY + 160,
                    GRAY
            );
        }
    }

    // MODULE CARD

    private void drawModule(
            DrawContext ctx,
            int mouseX, int mouseY,
            int x, int y, int w, int h,
            int id, String title,
            String description, String icon,
            float dt
    ) {

        boolean enabled = getToggle(id);

        boolean hovered = inside(mouseX, mouseY, x, y, w, h);

        animations[id] = animate(
                animations[id],
                enabled ? 1f : 0f,
                14f,
                dt
        );

        float a = animations[id];

        // Card
        ctx.fill(x, y, x + w, y + h,
                hovered ? CARD_HOVER : CARD);

        // Border
        ctx.fill(x, y + h - 1,
                x + w, y + h, BORDER);

        // Active accent
        if (enabled) {
            ctx.fill(x, y, x + 2, y + h, accent());
        }

        // Icon background
        int iconSize = Math.min(44, h - 12);
        int iconX = x + 13;
        int iconY = y + (h - iconSize) / 2;

        ctx.fill(iconX, iconY,
                iconX + iconSize, iconY + iconSize,
                enabled ? 0xFF29243D : 0xFF202A37);

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(icon),
                iconX + iconSize / 2,
                iconY + iconSize / 2 - 4,
                enabled ? accent() : GRAY
        );

        // Text area
        int textX = x + 13 + iconSize + 13;
        int switchX = x + w - 45;

        int textWidth = Math.max(10, switchX - textX - 38);

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(title),
                textX,
                y + h / 2 - 14,
                WHITE
        );

        String trimmed = textRenderer.trimToWidth(
                description, textWidth
        );

        ctx.drawText(
                textRenderer,
                Text.literal(trimmed),
                textX,
                y + h / 2 + 5,
                GRAY,
                false
        );

        // Arrow
        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("›"),
                x + w - 72,
                y + h / 2 - 5,
                hovered ? WHITE : MUTED
        );

        // Switch
        int sw = 34;
        int sh = 18;

        int sx = switchX;
        int sy = y + (h - sh) / 2;

        ctx.fill(
                sx, sy, sx + sw, sy + sh,
                mix(0xFF394253, GREEN, a)
        );

        int knobX = sx + 2 + (int)(a * 15);

        ctx.fill(
                knobX, sy + 2,
                knobX + 14, sy + 16,
                0xFFF7F8FC
        );
    }

    // HUD PAGE

    private void renderHud(DrawContext ctx,
                           int mouseX, int mouseY, float dt) {

        drawModule(
                ctx, mouseX, mouseY,
                contentX, panelY + 82,
                contentW, 62,
                8,
                "Minimal HUD",
                "Display the Aether status panel in-game.",
                "▣", dt
        );

        int y = panelY + 165;

        ctx.fill(contentX, y,
                contentX + contentW, y + 150, CARD);

        ctx.fill(contentX, y + 149,
                contentX + contentW, y + 150, BORDER);

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal("HUD PREVIEW"),
                contentX + 16,
                y + 14,
                WHITE
        );

        int px = contentX + 18;
        int py = y + 43;

        ctx.fill(px, py, px + 205, py + 85, SIDEBAR);
        ctx.fill(px, py, px + 2, py + 85, accent());

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal("AETHER VISUALS"),
                px + 13, py + 10, accent()
        );

        ctx.drawText(
                textRenderer,
                Text.literal("Status: Active"),
                px + 13, py + 30, WHITE, false
        );

        ctx.drawText(
                textRenderer,
                Text.literal("FPS: --"),
                px + 13, py + 48, GRAY, false
        );

        ctx.drawText(
                textRenderer,
                Text.literal("Visual modules enabled: " + getEnabledCount()),
                px + 13, py + 65, GRAY, false
        );
    }

    // APPEARANCE

    private void renderAppearance(DrawContext ctx,
                                  int mouseX, int mouseY) {

        drawAction(
                ctx, mouseX, mouseY,
                contentX, panelY + 82,
                contentW, 65,
                "Accent Theme",
                AetherVisualsClient.CONFIG.softTheme
                        ? "Violet" : "Mint",
                "Change your interface accent."
        );

        drawAction(
                ctx, mouseX, mouseY,
                contentX, panelY + 160,
                contentW, 65,
                "Particle Density",
                "Level " + AetherVisualsClient.CONFIG.particleDensity + " / 4",
                "Change visual particle intensity."
        );
    }

    private void drawAction(DrawContext ctx,
                            int mouseX, int mouseY,
                            int x, int y, int w, int h,
                            String title, String value,
                            String description) {

        boolean hovered = inside(mouseX, mouseY, x, y, w, h);

        ctx.fill(x, y, x + w, y + h,
                hovered ? CARD_HOVER : CARD);

        ctx.fill(x, y + h - 1,
                x + w, y + h, BORDER);

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(title),
                x + 15, y + 12, WHITE
        );

        ctx.drawText(
                textRenderer,
                Text.literal(description),
                x + 15, y + 32, GRAY, false
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(value + "  ›"),
                x + w - 90,
                y + 25,
                accent()
        );
    }

    // CONFIG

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

    private int getEnabledCount() {
        int count = 0;

        for (int i = 0; i < 8; i++) {
            if (getToggle(i)) count++;
        }

        return count;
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

    // MOUSE

    @Override
    public boolean mouseClicked(double mouseX,
                                double mouseY, int button) {

        if (button != 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        int searchW = Math.min(245, Math.max(150, contentW / 3));
        int searchX = panelX + panelW - searchW - 83;
        int searchY = panelY + 16;

        // Search
        if (inside(mouseX, mouseY,
                searchX, searchY, searchW, 34)) {
            searching = true;
            return true;
        }

        searching = false;

        // Close
        int closeX = panelX + panelW - 55;

        if (inside(mouseX, mouseY,
                closeX, searchY, 35, 34)) {
            close();
            return true;
        }

        // Navigation
        int nx = panelX + 9;
        int nw = sidebarW - 18;

        if (inside(mouseX, mouseY, nx, panelY + 91, nw, 36)) {
            page = 0;
            return true;
        }

        if (inside(mouseX, mouseY, nx, panelY + 137, nw, 36)) {
            page = 1;
            return true;
        }

        if (inside(mouseX, mouseY, nx, panelY + 183, nw, 36)) {
            page = 2;
            return true;
        }

        // Effects
        if (page == 0) {
            int[] visible = getVisibleModules();

            int gapX = 14;
            int gapY = 10;
            int cardW = (contentW - gapX) / 2;
            int cardH = cardHeight();
            int startY = panelY + 77;

            for (int i = 0; i < visible.length; i++) {
                int col = i % 2;
                int row = i / 2;

                int x = contentX + col * (cardW + gapX);
                int y = startY + row * (cardH + gapY);

                if (inside(mouseX, mouseY, x, y, cardW, cardH)) {
                    toggle(visible[i]);
                    return true;
                }
            }
        }

        // HUD
        if (page == 1) {
            if (inside(mouseX, mouseY,
                    contentX, panelY + 82, contentW, 62)) {
                toggle(8);
                return true;
            }
        }

        // Appearance
        if (page == 2) {
            if (inside(mouseX, mouseY,
                    contentX, panelY + 82, contentW, 65)) {

                AetherVisualsClient.CONFIG.softTheme =
                        !AetherVisualsClient.CONFIG.softTheme;

                AetherVisualsClient.CONFIG.save();
                return true;
            }

            if (inside(mouseX, mouseY,
                    contentX, panelY + 160, contentW, 65)) {

                AetherVisualsClient.CONFIG.particleDensity =
                        AetherVisualsClient.CONFIG.particleDensity % 4 + 1;

                AetherVisualsClient.CONFIG.save();
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    // SEARCH INPUT

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searching && !Character.isISOControl(chr)
                && search.length() < 30) {
            search += chr;
            return true;
        }

        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode,
                              int scanCode, int modifiers) {

        if (searching) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!search.isEmpty()) {
                    search = search.substring(0, search.length() - 1);
                }
                return true;
            }

            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                if (!search.isEmpty()) {
                    search = "";
                    return true;
                }

                searching = false;
                close();
                return true;
            }

            if (keyCode == GLFW.GLFW_KEY_ENTER) {
                searching = false;
                return true;
            }
        }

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
