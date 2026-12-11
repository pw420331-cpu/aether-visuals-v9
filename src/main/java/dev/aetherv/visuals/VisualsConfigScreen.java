
package dev.aetherv.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class VisualsConfigScreen extends Screen {

    private static final int TEXT = 0xFFFFFFFF;
    private static final int MUTED = 0xFFFFFFFF;
    private static final int FAINT = 0xFFFFFFFF;

    private static final int PANEL = 0xE90B1019;
    private static final int SIDEBAR = 0xD9080D15;
    private static final int CARD = 0xA91A2430;
    private static final int CARD_HOVER = 0xD12A3745;
    private static final int BORDER = 0x554A596A;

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
            "A subtle orbit around nearby entities.",
            "Particles generated when a target is hit.",
            "A glowing ring appears when you land.",
            "A decorative marker around your targets.",
            "A floating particle ring above you.",
            "Small stars orbit around your player.",
            "A soft screen tint when taking damage."
    };

    private static final String[] SYMBOLS = {
            "✥", "✧", "✦", "◇",
            "✥", "✧", "✦", "◇"
    };

    private int page;

    private int panelX, panelY;
    private int panelW, panelH;

    private int sidebarW = 62;

    private boolean dragging;
    private double dragX, dragY;

    private long lastFrame;

    private float openAnimation;

    private final float[] switchAnimations = new float[9];
    private final float[] hoverAnimations = new float[9];
    private final float[] navHoverAnimations = new float[3];

    private String search = "";
    private boolean searchFocused;

    private int scrollRow = 0;

    public VisualsConfigScreen() {
        super(Text.literal("Aether Visuals"));
    }

    private int accent() {
        return AetherVisualsClient.CONFIG.softTheme
                ? 0xFFBBA3FF
                : 0xFF75E2D2;
    }

    @Override
    protected void init() {

        panelW = Math.min(880, Math.max(520, width - 24));
        panelH = Math.min(470, Math.max(360, height - 20));

        panelW = Math.min(panelW, width - 12);
        panelH = Math.min(panelH, height - 12);

        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;

        lastFrame = System.currentTimeMillis();

        for (int i = 0; i < switchAnimations.length; i++) {
            switchAnimations[i] = getToggle(i) ? 1f : 0f;
        }
    }

    private float animate(
            float current,
            float target,
            float speed,
            float dt
    ) {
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

    private boolean inside(
            double mx, double my,
            int x, int y, int w, int h
    ) {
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

        openAnimation = animate(
                openAnimation,
                1f,
                9f,
                dt
        );

        int accent = accent();

        int px = panelX;
        int py = panelY;

        // Background
        ctx.fill(
                0, 0,
                width, height,
                0x65050A12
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

        // Main panel
        roundedPanel(
                ctx,
                px - 2, py - 2,
                panelW + 4, panelH + 4,
                0x55000000
        );

        roundedPanel(
                ctx,
                px, py,
                panelW, panelH,
                PANEL
        );

        ctx.fill(
                px + 8, py,
                px + panelW - 8, py + 2,
                accent
        );

        // Sidebar
        roundedPanel(
                ctx,
                px, py + 2,
                sidebarW + 4,
                panelH - 2,
                SIDEBAR
        );

        ctx.fill(
                px + sidebarW,
                py + 15,
                px + sidebarW + 1,
                py + panelH - 15,
                BORDER
        );

        // Logo
        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("✧"),
                px + sidebarW / 2,
                py + 20,
                TEXT
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("A"),
                px + sidebarW / 2,
                py + 36,
                accent
        );

        ctx.fill(
                px + 15, py + 62,
                px + sidebarW - 15, py + 63,
                BORDER
        );

        // Navigation
        drawNavigation(ctx, mouseX, mouseY,
                0, "✥", py + 83, dt);

        drawNavigation(ctx, mouseX, mouseY,
                1, "▣", py + 128, dt);

        drawNavigation(ctx, mouseX, mouseY,
                2, "⚙", py + 173, dt);

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("•"),
                px + sidebarW / 2,
                py + panelH - 28,
                accent
        );

        int contentX = px + sidebarW + 24;
        int contentRight = px + panelW - 22;
        int contentW = contentRight - contentX;

        // Header
        String heading = page == 0
                ? "Effects"
                : page == 1
                ? "HUD Settings"
                : "Appearance";

        String subheading = page == 0
                ? "Your visual modules, your style."
                : page == 1
                ? "Customize your in-game information."
                : "Personalize the Aether interface.";

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(heading),
                contentX,
                py + 20,
                TEXT
        );

        ctx.drawText(
                textRenderer,
                Text.literal(subheading),
                contentX,
                py + 39,
                TEXT,
                false
        );

        // Search
        int searchW = Math.min(
                218,
                Math.max(140, contentW / 3)
        );

        int searchX = contentRight - searchW - 42;
        int searchY = py + 15;

        boolean searchHover = inside(
                mouseX, mouseY,
                searchX, searchY,
                searchW, 27
        );

        roundedPanel(
                ctx,
                searchX, searchY,
                searchW, 27,
                searchFocused
                        ? 0xFF222D3A
                        : searchHover
                        ? CARD_HOVER
                        : 0xAA151D29
        );

        ctx.drawText(
                textRenderer,
                Text.literal("⌕"),
                searchX + 9,
                searchY + 8,
                TEXT,
                false
        );

        String shownSearch = search.isEmpty()
                ? "Search modules..."
                : search;

        ctx.drawText(
                textRenderer,
                Text.literal(
                        textRenderer.trimToWidth(
                                shownSearch,
                                searchW - 45
                        )
                ),
                searchX + 27,
                searchY + 9,
                TEXT,
                false
        );

        ctx.drawText(
                textRenderer,
                Text.literal(" / "),
                searchX + searchW - 29,
                searchY + 9,
                TEXT,
                false
        );

        // Close button
        int closeX = contentRight - 28;

        boolean closeHover = inside(
                mouseX, mouseY,
                closeX, searchY,
                27, 27
        );

        roundedPanel(
                ctx,
                closeX, searchY,
                27, 27,
                closeHover
                        ? 0xFF713B49
                        : 0xAA202936
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("×"),
                closeX + 13,
                searchY + 8,
                TEXT
        );

        ctx.fill(
                contentX,
                py + 59,
                contentRight,
                py + 60,
                BORDER
        );

        // Pages
        if (page == 0) {

            renderEffects(
                    ctx, mouseX, mouseY,
                    dt, contentX, contentW
            );

        } else if (page == 1) {

            renderHud(
                    ctx, mouseX, mouseY,
                    dt, contentX, contentW
            );

        } else {

            renderAppearance(
                    ctx, mouseX, mouseY,
                    contentX, contentW
            );
        }

        // Footer
        int footerY = py + panelH - 30;

        ctx.fill(
                contentX,
                footerY - 9,
                contentRight,
                footerY - 8,
                BORDER
        );

        ctx.drawText(
                textRenderer,
                Text.literal("✧  A E T H E R   V I S U A L S"),
                contentX,
                footerY,
                TEXT,
                false
        );

        String hint = "RIGHT SHIFT  ·  ESC TO CLOSE";

        ctx.drawText(
                textRenderer,
                Text.literal(hint),
                contentRight - textRenderer.getWidth(hint),
                footerY,
                TEXT,
                false
        );

        ctx.getMatrices().pop();
    }

    // Navigation
    private void drawNavigation(
            DrawContext ctx,
            int mx, int my,
            int id,
            String icon,
            int y,
            float dt
    ) {

        int x = panelX + 9;
        int w = sidebarW - 18;

        boolean selected = page == id;

        boolean hovered = inside(
                mx, my,
                x, y - 10,
                w, 34
        );

        navHoverAnimations[id] = animate(
                navHoverAnimations[id],
                hovered ? 1f : 0f,
                13f,
                dt
        );

        if (selected) {

            roundedPanel(
                    ctx,
                    x, y - 10,
                    w, 34,
                    0x663B4658
            );

            ctx.fill(
                    x, y - 10,
                    x + 2, y + 24,
                    accent()
            );

        } else if (navHoverAnimations[id] > 0.01f) {

            roundedPanel(
                    ctx,
                    x, y - 10,
                    w, 34,
                    mix(
                            0x001D2936,
                            0xAA344252,
                            navHoverAnimations[id]
                    )
            );
        }

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(icon),
                x + w / 2,
                y + 2,
                TEXT
        );
    }

    // Filter modules
    private int[] getFilteredModules() {

        int[] result = new int[8];
        int count = 0;

        for (int i = 0; i < 8; i++) {

            if (search.isBlank()
                    || NAMES[i].toLowerCase().contains(search.toLowerCase())
                    || DESCRIPTIONS[i].toLowerCase().contains(search.toLowerCase())) {

                result[count++] = i;
            }
        }

        return java.util.Arrays.copyOf(result, count);
    }

    // Effects
    private void renderEffects(
            DrawContext ctx,
            int mx, int my,
            float dt,
            int contentX,
            int contentW
    ) {

        int[] filtered = getFilteredModules();

        int maxRows = Math.max(
                0,
                (int) Math.ceil(filtered.length / 2.0) - 2
        );

        scrollRow = Math.max(
                0,
                Math.min(scrollRow, maxRows)
        );

        int enabled = 0;

        for (int i = 0; i < 8; i++) {
            if (getToggle(i)) enabled++;
        }

        ctx.drawText(
                textRenderer,
                Text.literal(enabled + " / 8 ACTIVE"),
                contentX,
                panelY + 68,
                TEXT,
                false
        );

        int gapX = 12;
        int cardH = 61;
        int gapY = 10;

        int listW = contentW - 30;
        int cardW = (listW - gapX) / 2;

        int startY = panelY + 91;

        int arrowX = contentX + contentW - 23;

        // Up arrow
        roundedPanel(
                ctx,
                arrowX,
                startY + 17,
                21,
                28,
                scrollRow > 0
                        ? 0xFF354353
                        : 0xFF202833
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("▲"),
                arrowX + 10,
                startY + 26,
                TEXT
        );

        // Down arrow
        roundedPanel(
                ctx,
                arrowX,
                startY + 83,
                21,
                28,
                scrollRow < maxRows
                        ? 0xFF354353
                        : 0xFF202833
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("▼"),
                arrowX + 10,
                startY + 92,
                TEXT
        );

        // Modules viewport
        int first = scrollRow * 2;

        ctx.enableScissor(
                contentX,
                startY,
                contentX + listW,
                startY + 2 * cardH + gapY
        );

        for (int slot = 0; slot < 4; slot++) {

            int index = first + slot;

            if (index >= filtered.length) break;

            int id = filtered[index];

            int col = slot % 2;
            int row = slot / 2;

            int x = contentX + col * (cardW + gapX);
            int y = startY + row * (cardH + gapY);

            drawModule(
                    ctx, mx, my,
                    x, y,
                    cardW, cardH,
                    id, dt
            );
        }

        ctx.disableScissor();

        if (filtered.length == 0) {

            ctx.drawCenteredTextWithShadow(
                    textRenderer,
                    Text.literal("No modules found"),
                    contentX + listW / 2,
                    startY + 45,
                    TEXT
            );
        }
    }

    // Module card
    private void drawModule(
            DrawContext ctx,
            int mx, int my,
            int x, int y,
            int w, int h,
            int id,
            float dt
    ) {

        boolean enabled = getToggle(id);

        boolean hovered = inside(
                mx, my,
                x, y, w, h
        );

        hoverAnimations[id] = animate(
                hoverAnimations[id],
                hovered ? 1f : 0f,
                15f,
                dt
        );

        switchAnimations[id] = animate(
                switchAnimations[id],
                enabled ? 1f : 0f,
                14f,
                dt
        );

        float hover = hoverAnimations[id];
        float state = switchAnimations[id];

        roundedPanel(
                ctx,
                x, y, w, h,
                mix(CARD, CARD_HOVER, hover)
        );

        ctx.fill(
                x + 1, y + 1,
                x + w - 1, y + 2,
                mix(BORDER, accent(), state * 0.85f)
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(SYMBOLS[id]),
                x + 23,
                y + 23,
                mix(TEXT, accent(), state)
        );

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(NAMES[id]),
                x + 45,
                y + 13,
                TEXT
        );

        int available = Math.max(65, w - 145);

        String desc = textRenderer.trimToWidth(
                DESCRIPTIONS[id],
                available
        );

        ctx.drawText(
                textRenderer,
                Text.literal(desc),
                x + 45,
                y + 32,
                TEXT,
                false
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal("›"),
                x + w - 67,
                y + 22,
                TEXT
        );

        // Switch
        int sw = 34;
        int sh = 17;

        int sx = x + w - 51;
        int sy = y + (h - sh) / 2;

        roundedPanel(
                ctx,
                sx, sy,
                sw, sh,
                mix(0xFF394451, accent(), state)
        );

        int knobX = sx + 2 + Math.round(state * 15f);

        roundedPanel(
                ctx,
                knobX,
                sy + 2,
                13,
                13,
                0xFF101722
        );
    }

    // HUD
    private void renderHud(
            DrawContext ctx,
            int mx, int my,
            float dt,
            int x, int w
    ) {

        drawModule(
                ctx, mx, my,
                x, panelY + 91,
                w, 64,
                8, dt
        );

        int y = panelY + 177;

        roundedPanel(
                ctx,
                x, y,
                w, 150,
                CARD
        );

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal("LIVE PREVIEW"),
                x + 15,
                y + 13,
                TEXT
        );

        ctx.drawText(
                textRenderer,
                Text.literal("This is how your in-game HUD appears."),
                x + 15,
                y + 30,
                TEXT,
                false
        );

        int px = x + 16;
        int py = y + 58;

        roundedPanel(
                ctx,
                px, py,
                Math.min(260, w - 32),
                72,
                0xE909101A
        );

        ctx.fill(
                px, py + 5,
                px + 2, py + 67,
                accent()
        );

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal("AETHER"),
                px + 13,
                py + 10,
                TEXT
        );

        ctx.drawText(
                textRenderer,
                Text.literal("VISUALS"),
                px + 59,
                py + 10,
                TEXT,
                false
        );

        ctx.drawText(
                textRenderer,
                Text.literal("Visual modules active"),
                px + 13,
                py + 31,
                TEXT,
                false
        );

        ctx.drawText(
                textRenderer,
                Text.literal("FPS  ·  " + minecraftFps()),
                px + 13,
                py + 48,
                TEXT,
                false
        );
    }

    private int minecraftFps() {
        return net.minecraft.client.MinecraftClient
                .getInstance()
                .getCurrentFps();
    }

    // Appearance
    private void renderAppearance(
            DrawContext ctx,
            int mx, int my,
            int x, int w
    ) {

        drawAction(
                ctx, mx, my,
                x, panelY + 91,
                w, 67,
                "Accent Theme",
                AetherVisualsClient.CONFIG.softTheme
                        ? "Violet / Lavender"
                        : "Mint / Aqua",
                "Switch between the two Aether color palettes."
        );

        drawAction(
                ctx, mx, my,
                x, panelY + 174,
                w, 67,
                "Particle Density",
                "Level "
                        + AetherVisualsClient.CONFIG.particleDensity
                        + " / 4",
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

        boolean hovered = inside(
                mx, my,
                x, y, w, h
        );

        roundedPanel(
                ctx,
                x, y, w, h,
                hovered ? CARD_HOVER : CARD
        );

        ctx.fill(
                x + 1, y + 1,
                x + w - 1, y + 2,
                accent()
        );

        ctx.drawTextWithShadow(
                textRenderer,
                Text.literal(title),
                x + 14,
                y + 12,
                TEXT
        );

        ctx.drawText(
                textRenderer,
                Text.literal(description),
                x + 14,
                y + 32,
                TEXT,
                false
        );

        int boxW = Math.min(150, w / 3);
        int bx = x + w - boxW - 12;

        roundedPanel(
                ctx,
                bx,
                y + 17,
                boxW,
                30,
                0xFF26313F
        );

        ctx.drawCenteredTextWithShadow(
                textRenderer,
                Text.literal(
                        textRenderer.trimToWidth(
                                value,
                                boxW - 12
                        )
                ),
                bx + boxW / 2,
                y + 27,
                TEXT
        );
    }

    // Configuration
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

    // Mouse clicks
    @Override
    public boolean mouseClicked(
            double mx,
            double my,
            int button
    ) {

        if (button != 0) {
            return super.mouseClicked(mx, my, button);
        }

        int contentX = panelX + sidebarW + 24;
        int contentRight = panelX + panelW - 22;
        int contentW = contentRight - contentX;

        // Search
        int searchW = Math.min(
                218,
                Math.max(140, contentW / 3)
        );

        int searchX = contentRight - searchW - 42;
        int searchY = panelY + 15;

        if (inside(
                mx, my,
                contentRight - 28,
                searchY,
                27, 27
        )) {
            close();
            return true;
        }

        if (inside(
                mx, my,
                searchX, searchY,
                searchW, 27
        )) {
            searchFocused = true;
            return true;
        }

        searchFocused = false;

        // Navigation
        int navX = panelX + 9;
        int navW = sidebarW - 18;

        if (inside(
                mx, my,
                navX, panelY + 73,
                navW, 34
        )) {
            page = 0;
            search = "";
            scrollRow = 0;
            return true;
        }

        if (inside(
                mx, my,
                navX, panelY + 118,
                navW, 34
        )) {
            page = 1;
            search = "";
            return true;
        }

        if (inside(
                mx, my,
                navX, panelY + 163,
                navW, 34
        )) {
            page = 2;
            search = "";
            return true;
        }

        // Effects and arrows
        if (page == 0) {

            int[] filtered = getFilteredModules();

            int maxRows = Math.max(
                    0,
                    (int) Math.ceil(filtered.length / 2.0) - 2
            );

            int arrowX = contentX + contentW - 23;
            int startY = panelY + 91;

            // Up
            if (inside(
                    mx, my,
                    arrowX, startY + 17,
                    21, 28
            )) {
                scrollRow = Math.max(0, scrollRow - 1);
                return true;
            }

            // Down
            if (inside(
                    mx, my,
                    arrowX, startY + 83,
                    21, 28
            )) {
                scrollRow = Math.min(maxRows, scrollRow + 1);
                return true;
            }

            int gapX = 12;
            int cardH = 61;
            int gapY = 10;

            int listW = contentW - 30;
            int cardW = (listW - gapX) / 2;

            int first = scrollRow * 2;

            for (int slot = 0; slot < 4; slot++) {

                int index = first + slot;

                if (index >= filtered.length) break;

                int id = filtered[index];

                int col = slot % 2;
                int row = slot / 2;

                int x = contentX + col * (cardW + gapX);
                int y = startY + row * (cardH + gapY);

                if (inside(
                        mx, my,
                        x, y,
                        cardW, cardH
                )) {
                    toggle(id);
                    return true;
                }
            }

        } else if (page == 1) {

            if (inside(
                    mx, my,
                    contentX,
                    panelY + 91,
                    contentW,
                    64
            )) {
                toggle(8);
                return true;
            }

        } else if (page == 2) {

            if (inside(
                    mx, my,
                    contentX,
                    panelY + 91,
                    contentW,
                    67
            )) {

                AetherVisualsClient.CONFIG.softTheme =
                        !AetherVisualsClient.CONFIG.softTheme;

                AetherVisualsClient.CONFIG.save();
                return true;
            }

            if (inside(
                    mx, my,
                    contentX,
                    panelY + 174,
                    contentW,
                    67
            )) {

                AetherVisualsClient.CONFIG.particleDensity =
                        AetherVisualsClient.CONFIG.particleDensity % 4 + 1;

                AetherVisualsClient.CONFIG.save();
                return true;
            }
        }

        // Drag panel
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

    // Search typing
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

    // Keyboard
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

        if (searchFocused) {

            if (keyCode == GLFW.GLFW_KEY_BACKSPACE
                    && !search.isEmpty()) {

                search = search.substring(
                        0,
                        search.length() - 1
                );

                scrollRow = 0;
                return true;
            }

            if (keyCode == GLFW.GLFW_KEY_ENTER) {
                searchFocused = false;
                return true;
            }
        }

        return super.keyPressed(
                keyCode,
                scanCode,
                modifiers
        );
    }

    // Mouse wheel
    @Override
    public boolean mouseScrolled(
            double mouseX,
            double mouseY,
            double horizontalAmount,
            double verticalAmount
    ) {

        if (page == 0) {

            int maxRows = Math.max(
                    0,
                    (int) Math.ceil(getFilteredModules().length / 2.0) - 2
            );

            if (verticalAmount < 0) {
                scrollRow = Math.min(maxRows, scrollRow + 1);
                return true;
            }

            if (verticalAmount > 0) {
                scrollRow = Math.max(0, scrollRow - 1);
                return true;
            }
        }

        return super.mouseScrolled(
                mouseX,
                mouseY,
                horizontalAmount,
                verticalAmount
        );
    }

    // Dragging
    @Override
    public boolean mouseDragged(
            double mx,
            double my,
            int button,
            double dx,
            double dy
    ) {

        if (dragging && button == 0) {

            panelX = Math.max(
                    0,
                    Math.min(
                            (int) (mx - dragX),
                            width - panelW
                    )
            );

            panelY = Math.max(
                    0,
                    Math.min(
                            (int) (my - dragY),
                            height - panelH
                    )
            );

            return true;
        }

        return super.mouseDragged(
                mx, my, button, dx, dy
        );
    }

    @Override
    public boolean mouseReleased(
            double mx,
            double my,
            int button
    ) {

        if (button == 0 && dragging) {
            dragging = false;
            return true;
        }

        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
