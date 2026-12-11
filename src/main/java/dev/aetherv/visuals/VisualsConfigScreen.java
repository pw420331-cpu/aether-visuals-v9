
package dev.aetherv.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class VisualsConfigScreen extends Screen {
    private static final int TEXT = 0xFFF3F5FA;
    private static final int MUTED = 0xFF9AA4B5;
    private static final int FAINT = 0xFF687487;
    private static final int PANEL = 0xE90B1019;
    private static final int SIDEBAR = 0xD9080D15;
    private static final int CARD = 0xA91A2430;
    private static final int CARD_HOVER = 0xD12A3745;
    private static final int BORDER = 0x554A596A;
    private static final int WHITE = 0xFFF3F5FA;

    private static final String[] NAMES = {
            "Movement Trail", "Target Aura", "Hit Particles", "Jump Circle",
            "3D Target Ring", "China Hat", "Orbiting Stars", "Damage Tint"
    };

    private static final String[] DESCRIPTIONS = {
            "Particles follow your movement.",
            "A subtle orbit around nearby entities.",
            "Particles generated when a target is hit.",
            "A glowing ring appears when you land.",
            "A decorative marker around your targets.",
            "A floating particle ring above you.",
            "Small stars orbit around your player.",
            "A soft screen tint when taking damage."
    };

    private static final String[] SYMBOLS = {
            "✥", "✧", "✦", "◇", "✥", "✧", "✦", "◇"
    };

    private int page;
    private int panelX, panelY, panelW, panelH;
    private int sidebarW = 50;
    private int scrollRow = 0;
    private float scrollPosition = 0f;
    private boolean dragging;
    private double dragX, dragY;
    private long lastFrame;
    private float openAnimation;

    private final float[] switchAnimations = new float[9];
    private final float[] hoverAnimations = new float[9];
    private final float[] navHoverAnimations = new float[3];

    private String search = "";
    private boolean searchFocused;

    public VisualsConfigScreen() {
        super(Text.literal("Aether Visuals"));
    }

    private int accent() {
        return AetherVisualsClient.CONFIG.softTheme
                ? 0xFFBBA3FF : 0xFF75E2D2;
    }

    @Override
    protected void init() {
        panelW = Math.min(920, Math.max(420, width - 18));
        panelH = Math.min(560, Math.max(340, height - 16));

        panelW = Math.min(panelW, width - 8);
        panelH = Math.min(panelH, height - 8);

        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        lastFrame = System.currentTimeMillis();

        for (int i = 0; i < switchAnimations.length; i++) {
            switchAnimations[i] = getToggle(i) ? 1f : 0f;
        }
    }

    private float animate(float current, float target, float speed, float dt) {
        return current + (target - current)
                * (1f - (float) Math.exp(-speed * dt));
    }

    private int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));

        int aa = (a >>> 24) & 255;
        int ar = (a >>> 16) & 255;
        int ag = (a >>> 8) & 255;
        int ab = a & 255;

        int ba = (b >>> 24) & 255;
        int br = (b >>> 16) & 255;
        int bg = (b >>> 8) & 255;
        int bb = b & 255;

        return ((int) (aa + (ba - aa) * t) << 24)
                | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8)
                | (int) (ab + (bb - ab) * t);
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w
                && my >= y && my <= y + h;
    }

    private void roundedPanel(
            DrawContext ctx,
            int x, int y,
            int w, int h,
            int color
    ) {
        ctx.fill(x + 3, y, x + w - 3, y + h, color);
        ctx.fill(x + 1, y + 2, x + w - 1, y + h - 2, color);
        ctx.fill(x, y + 4, x + w, y + h - 4, color);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();

        float dt = Math.min((now - lastFrame) / 1000f, 0.05f);
        lastFrame = now;

        openAnimation = animate(openAnimation, 1f, 9f, dt);

        int accent = accent();
        int px = panelX;
        int py = panelY;

        ctx.fill(
                0, 0, width, height,
                (int) (0x65050A12 * openAnimation) & 0xFF000000
                        | 0x00050A12
        );

        ctx.getMatrices().push();

        float scale = 0.965f + openAnimation * 0.035f;

        ctx.getMatrices().translate(
                px + panelW / 2f,
                py + panelH / 2f,
                0
        );

        ctx.getMatrices().scale(scale, scale, 1f);

        ctx.getMatrices().translate(
                -(px + panelW / 2f),
                -(py + panelH / 2f),
                0
        );

        roundedPanel(ctx, px - 2, py - 2,
                panelW + 4, panelH + 4, 0x55000000);

        roundedPanel(ctx, px, py,
                panelW, panelH, PANEL);

        ctx.fill(px + 8, py,
                px + panelW - 8, py + 2, accent);

        // Sidebar
        roundedPanel(ctx, px, py + 2,
                sidebarW + 4, panelH - 2, SIDEBAR);

        ctx.fill(px + sidebarW, py + 15,
                px + sidebarW + 1, py + panelH - 15, BORDER);

        ctx.drawCenteredTextWithShadow(
                textRenderer, Text.literal("✧"),
                px + sidebarW / 2, py + 20, WHITE
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer, Text.literal("A"),
                px + sidebarW / 2, py + 36, accent
        );

        ctx.fill(px + 15, py + 62,
                px + sidebarW - 15, py + 63, BORDER);

        drawNavigation(ctx, mouseX, mouseY, 0, "✥", py + 83, dt);
        drawNavigation(ctx, mouseX, mouseY, 1, "▣", py + 128, dt);
        drawNavigation(ctx, mouseX, mouseY, 2, "⚙", py + 173, dt);

        ctx.drawCenteredTextWithShadow(
                textRenderer, Text.literal("•"),
                px + sidebarW / 2, py + panelH - 28, accent
        );

        int contentX = px + sidebarW + 15;
        int contentRight = px + panelW - 15;
        int contentW = contentRight - contentX;

        // Header
        String heading = page == 0 ? "Effects"
                : page == 1 ? "HUD Settings" : "Appearance";

        String subheading = page == 0
                ? "Your visual modules, your style."
                : page == 1
                ? "Customize your in-game information."
                : "Personalize the Aether interface.";

        ctx.drawTextWithShadow(
                textRenderer, Text.literal(heading),
                contentX, py + 11, TEXT
        );

        ctx.drawText(
                textRenderer, Text.literal(subheading),
                contentX, py + 25, MUTED, false
        );

        // Search field
        int searchW = Math.min(190, Math.max(120, contentW / 3));
        int searchX = contentRight - searchW - 29;
        int searchY = py + 9;

        boolean searchHover = inside(
                mouseX, mouseY,
                searchX, searchY, searchW, 22
        );

        roundedPanel(
                ctx, searchX, searchY, searchW, 22,
                searchFocused ? 0xEE202A35
                        : searchHover ? CARD_HOVER : 0xB9161E29
        );

        ctx.drawText(
                textRenderer, Text.literal("⌕"),
                searchX + 7, searchY + 7, MUTED, false
        );

        String shownSearch = search.isEmpty() ? "Search..." : search;
        int searchColor = search.isEmpty() ? FAINT : TEXT;

        ctx.drawText(
                textRenderer,
                Text.literal(textRenderer.trimToWidth(
                        shownSearch, searchW - 37)),
                searchX + 22, searchY + 7, searchColor, false
        );

        // Close button
        int closeX = contentRight - 23;

        boolean closeHover = inside(
                mouseX, mouseY,
                closeX, searchY, 22, 22
        );

        roundedPanel(
                ctx, closeX, searchY, 22, 22,
                closeHover ? 0xFF713B49 : 0xB9202935
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer, Text.literal("×"),
                closeX + 11, searchY + 6,
                closeHover ? WHITE : MUTED
        );

        ctx.fill(contentX, py + 43,
                contentRight, py + 44, BORDER);

        // Green gradient
        for (int i = 0; i < 10; i++) {
            int y0 = py + 44 + (panelH - 44) * i / 10;
            int y1 = py + 44 + (panelH - 44) * (i + 1) / 10;
            int a = 2 + i * 3;

            ctx.fill(
                    px + 2, y0,
                    px + panelW - 2, y1,
                    (a << 24) | 0x002D6B43
            );
        }

        if (page == 0) {
            renderEffects(ctx, mouseX, mouseY, dt, contentX, contentW);
        } else if (page == 1) {
            renderHud(ctx, mouseX, mouseY, dt, contentX, contentW);
        } else {
            renderAppearance(ctx, mouseX, mouseY, contentX, contentW);
        }

        // Footer
        int footerY = py + panelH - 23;

        ctx.fill(contentX, footerY - 7,
                contentRight, footerY - 6, BORDER);

        ctx.drawText(
                textRenderer,
                Text.literal("✧  A E T H E R   V I S U A L S"),
                contentX, footerY, MUTED, false
        );

        String hint = "RIGHT SHIFT  ·  ESC TO CLOSE";

        ctx.drawText(
                textRenderer, Text.literal(hint),
                contentRight - textRenderer.getWidth(hint),
                footerY, FAINT, false
        );

        ctx.getMatrices().pop();
    }

    private void drawNavigation(
            DrawContext ctx,
            int mx, int my,
            int id, String icon,
            int y, float dt
    ) {
        int x = panelX + 9;
        int w = sidebarW - 18;

        boolean selected = page == id;
        boolean hovered = inside(mx, my, x, y - 10, w, 34);

        navHoverAnimations[id] = animate(
                navHoverAnimations[id],
                hovered ? 1f : 0f,
                13f, dt
        );

        if (selected) {
            roundedPanel(ctx, x, y - 10, w, 34, 0x663B4658);
            ctx.fill(x, y - 10, x + 2, y + 24, accent());
        } else if (navHoverAnimations[id] > 0.01f) {
            roundedPanel(
                    ctx, x, y - 10, w, 34,
                    mix(0x001D2936, 0xAA344252,
                            navHoverAnimations[id])
            );
        }

        ctx.drawCenteredTextWithShadow(
                textRenderer, Text.literal(icon),
                x + w / 2, y + 2,
                selected ? WHITE : MUTED
        );
    }

    private int[] getFilteredModules() {
        int[] result = new int[8];
        int count = 0;
        String query = search.toLowerCase();

        for (int i = 0; i < 8; i++) {
            if (query.isBlank()
                    || NAMES[i].toLowerCase().contains(query)
                    || DESCRIPTIONS[i].toLowerCase().contains(query)) {
                result[count++] = i;
            }
        }

        return java.util.Arrays.copyOf(result, count);
    }

    private void renderEffects(
            DrawContext ctx,
            int mx, int my,
            float dt,
            int contentX, int contentW
    ) {
        int enabled = 0;

        for (int i = 0; i < 8; i++) {
            if (getToggle(i)) enabled++;
        }

        ctx.drawText(
                textRenderer,
                Text.literal(enabled + " / 8 ACTIVE"),
                contentX, panelY + 51, TEXT, false
        );

        int cardH = 43;
        int gapX = 9;
        int gapY = 7;

        int startY = panelY + 72;
        int footerTop = panelY + panelH - 34;

        int viewportH = Math.max(cardH, footerTop - startY - 2);

        int visibleRows = Math.max(
                1, (viewportH + gapY) / (cardH + gapY)
        );

        int[] filtered = getFilteredModules();

        int totalRows = (filtered.length + 1) / 2;
        int maxScroll = Math.max(0, totalRows - visibleRows);

        scrollRow = Math.max(0, Math.min(scrollRow, maxScroll));

        scrollPosition = animate(
                scrollPosition, scrollRow, 13f, dt
        );

        int arrowW = 17;
        int listW = contentW - arrowW - 7;
        int cardW = (listW - gapX) / 2;
        int step = cardH + gapY;

        // Up and down arrows
        int arrowX = contentX + contentW - arrowW;

        roundedPanel(
                ctx, arrowX, startY + 2, arrowW, 20,
                scrollRow > 0 ? 0xCC354353 : 0x77202935
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer, Text.literal("▲"),
                arrowX + arrowW / 2, startY + 8,
                scrollRow > 0 ? WHITE : FAINT
        );

        roundedPanel(
                ctx, arrowX, footerTop - 22, arrowW, 20,
                scrollRow < maxScroll ? 0xCC354353 : 0x77202935
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer, Text.literal("▼"),
                arrowX + arrowW / 2, footerTop - 16,
                scrollRow < maxScroll ? WHITE : FAINT
        );

        // Module viewport
        ctx.enableScissor(
                contentX, startY,
                contentX + listW, footerTop
        );

        for (int index = 0; index < filtered.length; index++) {
            int id = filtered[index];
            int row = index / 2;
            int col = index % 2;

            int x = contentX + col * (cardW + gapX);
            int y = startY + Math.round(
                    (row - scrollPosition) * step
            );

            if (y + cardH < startY || y > footerTop) continue;

            drawModule(
                    ctx, mx, my,
                    x, y, cardW, cardH, id, dt
            );
        }

        ctx.disableScissor();

        if (filtered.length == 0) {
            ctx.drawCenteredTextWithShadow(
                    textRenderer,
                    Text.literal("No modules found"),
                    contentX + listW / 2,
                    startY + 24,
                    MUTED
            );
        }
    }

    private void drawModule(
            DrawContext ctx,
            int mx, int my,
            int x, int y,
            int w, int h,
            int id, float dt
    ) {
        boolean enabled = getToggle(id);
        boolean hovered = inside(mx, my, x, y, w, h);

        hoverAnimations[id] = animate(
                hoverAnimations[id],
                hovered ? 1f : 0f,
                15f, dt
        );

        switchAnimations[id] = animate(
                switchAnimations[id],
                enabled ? 1f : 0f,
                14f, dt
        );

        float hover = hoverAnimations[id];
        float state = switchAnimations[id];

        roundedPanel(
                ctx, x, y, w, h,
                mix(0xB51B2530, 0xE02B3944, hover)
        );

        if (state > 0.02f) {
            ctx.fill(
                    x + 3, y,
                    x + w - 3, y + 1,
                    mix(0x003D9A83, accent(), state)
            );
        }

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(SYMBOLS[id]),
                x + 13, y + 15,
                mix(0xFFD8E0E7, accent(), state)
        );

        int switchW = 27;
        int switchH = 12;

        int switchX = x + w - switchW - 8;
        int switchY = y + (h - switchH) / 2;

        int titleX = x + 28;
        int titleMax = Math.max(40, switchX - titleX - 25);

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(textRenderer.trimToWidth(
                        NAMES[id], titleMax)),
                titleX, y + 7, TEXT
        );

        ctx.drawText(
                textRenderer,
                Text.literal(textRenderer.trimToWidth(
                        DESCRIPTIONS[id], titleMax)),
                titleX, y + 22, MUTED, false
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("›"),
                switchX - 11, y + 14,
                mix(FAINT, WHITE, hover)
        );

        roundedPanel(
                ctx, switchX, switchY,
                switchW, switchH,
                mix(0xFF394451, accent(), state)
        );

        int knobX = switchX + 2 + Math.round(state * 11f);

        roundedPanel(
                ctx, knobX, switchY + 2,
                8, 8, 0xFF101722
        );
    }

    private void renderHud(
            DrawContext ctx,
            int mx, int my,
            float dt,
            int x, int w
    ) {
        drawModule(
                ctx, mx, my,
                x, panelY + 91,
                w, 64, 8, dt
        );

        int y = panelY + 177;

        roundedPanel(ctx, x, y, w, 150, CARD);

        ctx.drawTextWithShadow(
                textRenderer, Text.literal("LIVE PREVIEW"),
                x + 15, y + 13, TEXT
        );

        ctx.drawText(
                textRenderer,
                Text.literal("This is how your in-game HUD appears."),
                x + 15, y + 30, MUTED, false
        );

        int px = x + 16;
        int py = y + 58;

        roundedPanel(
                ctx, px, py,
                Math.min(260, w - 32),
                72, 0xE909101A
        );

        ctx.fill(px, py + 5, px + 2, py + 67, accent());

        ctx.drawTextWithShadow(
                textRenderer, Text.literal("AETHER"),
                px + 13, py + 10, TEXT
        );

        ctx.drawText(
                textRenderer, Text.literal("VISUALS"),
                px + 59, py + 10, accent(), false
        );

        ctx.drawText(
                textRenderer, Text.literal("Visual modules active"),
                px + 13, py + 31, MUTED, false
        );

        ctx.drawText(
                textRenderer,
                Text.literal("FPS  ·  " + minecraftFps()),
                px + 13, py + 48, MUTED, false
        );
    }

    private int minecraftFps() {
        return net.minecraft.client.MinecraftClient
                .getInstance().getCurrentFps();
    }

    private void renderAppearance(
            DrawContext ctx,
            int mx, int my,
            int x, int w
    ) {
        drawAction(
                ctx, mx, my,
                x, panelY + 91, w, 67,
                "Accent Theme",
                AetherVisualsClient.CONFIG.softTheme
                        ? "Violet / Lavender" : "Mint / Aqua",
                "Switch between the two Aether color palettes."
        );

        drawAction(
                ctx, mx, my,
                x, panelY + 174, w, 67,
                "Particle Density",
                "Level " + AetherVisualsClient.CONFIG.particleDensity + " / 4",
                "Adjust the intensity of your visual effects."
        );
    }

    private void drawAction(
            DrawContext ctx,
            int mx, int my,
            int x, int y,
            int w, int h,
            String title,
            String value,
            String description
    ) {
        boolean hovered = inside(mx, my, x, y, w, h);

        roundedPanel(
                ctx, x, y, w, h,
                hovered ? CARD_HOVER : CARD
        );

        ctx.fill(
                x + 1, y + 1,
                x + w - 1, y + 2, accent()
        );

        ctx.drawTextWithShadow(
                textRenderer, Text.literal(title),
                x + 14, y + 12, TEXT
        );

        ctx.drawText(
                textRenderer, Text.literal(description),
                x + 14, y + 32, MUTED, false
        );

        int boxW = Math.min(150, w / 3);
        int bx = x + w - boxW - 12;

        roundedPanel(
                ctx, bx, y + 17,
                boxW, 30, 0xFF26313F
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(textRenderer.trimToWidth(value, boxW - 12)),
                bx + boxW / 2, y + 27, accent()
        );
    }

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

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) {
            return super.mouseClicked(mx, my, button);
        }

        int contentX = panelX + sidebarW + 15;
        int contentRight = panelX + panelW - 15;
        int contentW = contentRight - contentX;

        int searchW = Math.min(190, Math.max(120, contentW / 3));
        int searchX = contentRight - searchW - 29;
        int searchY = panelY + 9;

        if (inside(mx, my, contentRight - 23, searchY, 22, 22)) {
            close();
            return true;
        }

        if (inside(mx, my, searchX, searchY, searchW, 22)) {
            searchFocused = true;
            return true;
        }

        searchFocused = false;

        // Navigation
        int navX = panelX + 9;
        int navW = sidebarW - 18;

        if (inside(mx, my, navX, panelY + 73, navW, 34)) {
            page = 0;
            search = "";
            scrollRow = 0;
            return true;
        }

        if (inside(mx, my, navX, panelY + 118, navW, 34)) {
            page = 1;
            search = "";
            scrollRow = 0;
            return true;
        }

        if (inside(mx, my, navX, panelY + 163, navW, 34)) {
            page = 2;
            search = "";
            scrollRow = 0;
            return true;
        }

        if (page == 0) {
            int cardH = 43;
            int gapX = 9;
            int gapY = 7;

            int startY = panelY + 72;
            int footerTop = panelY + panelH - 34;

            int viewportH = Math.max(
                    cardH, footerTop - startY - 2
            );

            int visibleRows = Math.max(
                    1, (viewportH + gapY) / (cardH + gapY)
            );

            int[] filtered = getFilteredModules();

            int maxScroll = Math.max(
                    0, (filtered.length + 1) / 2 - visibleRows
            );

            int arrowX = contentX + contentW - 17;

            if (inside(mx, my, arrowX, startY + 2, 17, 20)) {
                scrollRow = Math.max(0, scrollRow - 1);
                return true;
            }

            if (inside(mx, my, arrowX, footerTop - 22, 17, 20)) {
                scrollRow = Math.min(maxScroll, scrollRow + 1);
                return true;
            }

            int listW = contentW - 24;
            int cardW = (listW - gapX) / 2;
            int step = cardH + gapY;

            for (int index = 0; index < filtered.length; index++) {
                int row = index / 2;
                int col = index % 2;
                int id = filtered[index];

                int x = contentX + col * (cardW + gapX);
                int y = startY + Math.round(
                        (row - scrollPosition) * step
                );

                if (inside(mx, my, x, y, cardW, cardH)) {
                    toggle(id);
                    return true;
                }
            }

        } else if (page == 1
                && inside(mx, my, contentX, panelY + 91, contentW, 64)) {

            toggle(8);
            return true;

        } else if (page == 2) {

            if (inside(mx, my, contentX, panelY + 91, contentW, 67)) {
                AetherVisualsClient.CONFIG.softTheme =
                        !AetherVisualsClient.CONFIG.softTheme;

                AetherVisualsClient.CONFIG.save();
                return true;
            }

            if (inside(mx, my, contentX, panelY + 174, contentW, 67)) {
                AetherVisualsClient.CONFIG.particleDensity =
                        AetherVisualsClient.CONFIG.particleDensity % 4 + 1;

                AetherVisualsClient.CONFIG.save();
                return true;
            }
        }

        // Drag panel from header
        if (inside(
                mx, my,
                panelX + sidebarW,
                panelY,
                panelW - sidebarW,
                58
        )) {
            dragging = true;
            dragX = mx - panelX;
            dragY = my - panelY;
            return true;
        }

        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused
                && !Character.isISOControl(chr)
                && search.length() < 32) {

            search += chr;
            scrollRow = 0;
            return true;
        }

        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE
                || keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }

        if (searchFocused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
                search = search.substring(0, search.length() - 1);
                scrollRow = 0;
                return true;
            }

            if (keyCode == GLFW.GLFW_KEY_ENTER) {
                searchFocused = false;
                return true;
            }
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseDragged(
            double mx, double my,
            int button, double dx, double dy
    ) {
        if (dragging && button == 0) {
            panelX = Math.max(
                    0, Math.min((int) (mx - dragX), width - panelW)
            );

            panelY = Math.max(
                    0, Math.min((int) (my - dragY), height - panelH)
            );

            return true;
        }

        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0 && dragging) {
            dragging = false;
            return true;
        }

        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(
            double mouseX, double mouseY,
            double horizontalAmount, double verticalAmount
    ) {
        if (page == 0) {
            int contentX = panelX + sidebarW + 15;
            int contentW = panelX + panelW - 15 - contentX;

            int startY = panelY + 72;
            int footerTop = panelY + panelH - 34;

            int cardH = 43;
            int gapY = 7;

            int visibleRows = Math.max(
                    1,
                    (Math.max(cardH, footerTop - startY - 2) + gapY)
                            / (cardH + gapY)
            );

            int maxScroll = Math.max(
                    0,
                    (getFilteredModules().length + 1) / 2 - visibleRows
            );

            if (verticalAmount < 0) {
                scrollRow = Math.min(maxScroll, scrollRow + 1);
            } else if (verticalAmount > 0) {
                scrollRow = Math.max(0, scrollRow - 1);
            } else {
                return super.mouseScrolled(
                        mouseX, mouseY,
                        horizontalAmount, verticalAmount
                );
            }

            return true;
        }

        return super.mouseScrolled(
                mouseX, mouseY,
                horizontalAmount, verticalAmount
        );
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
