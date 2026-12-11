package dev.aetherv.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class VisualsConfigScreen extends Screen {
    private static final int PANEL = 0xF0111420;
    private static final int SIDEBAR = 0xFF0C101A;
    private static final int CARD = 0xFF1A2030;
    private static final int CARD_HOVER = 0xFF252D40;
    private static final int BORDER = 0xFF30394D;
    private static final int TEXT = 0xFFF2F5FC;
    private static final int MUTED = 0xFF9AA5B8;
    private static final int GREEN = 0xFF75E0C1;

    private int page = 0;
    private int panelX, panelY, panelW, panelH;
    private int contentX, contentW, sidebarW;

    private int accent() {
        return AetherVisualsClient.CONFIG.softTheme ? 0xFFB49AFF : 0xFF62DCCF;
    }

    public VisualsConfigScreen() {
        super(Text.literal("Aether Visuals"));
    }

    @Override
    protected void init() {
        panelW = Math.min(700, width - 28);
        panelH = Math.min(420, height - 24);
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
        sidebarW = 58;
        contentX = panelX + sidebarW + 18;
        contentW = panelW - sidebarW - 36;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        // Flat, crisp background: intentionally no blurred world background.
        context.fill(0, 0, width, height, 0xE6080B12);

        int accent = accent();
        context.fill(panelX - 1, panelY - 1, panelX + panelW + 1, panelY + panelH + 1, 0xFF070910);
        context.fill(panelX, panelY, panelX + panelW, panelY + panelH, PANEL);
        context.fill(panelX, panelY, panelX + panelW, panelY + 2, accent);

        // Slim icon-style navigation rail.
        context.fill(panelX, panelY + 2, panelX + sidebarW, panelY + panelH, SIDEBAR);
        context.fill(panelX + sidebarW, panelY + 16, panelX + sidebarW + 1, panelY + panelH - 16, BORDER);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("A"), panelX + sidebarW / 2, panelY + 17, accent);
        navItem(context, mouseX, mouseY, 0, "✦", panelY + 65, accent);
        navItem(context, mouseX, mouseY, 1, "▣", panelY + 108, accent);
        navItem(context, mouseX, mouseY, 2, "⚙", panelY + 151, accent);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("•"), panelX + sidebarW / 2,
                panelY + panelH - 25, MUTED);

        String heading = page == 0 ? "Visual modules" : page == 1 ? "HUD settings" : "Appearance";
        String subheading = page == 0 ? "Choose the visual effects you want to use."
                : page == 1 ? "Keep your on-screen information clean and readable."
                : "Personalize the Aether Visuals interface.";
        context.drawTextWithShadow(textRenderer, Text.literal(heading), contentX, panelY + 18, TEXT);
        context.drawText(textRenderer, Text.literal(subheading), contentX, panelY + 34, MUTED, false);
        context.fill(contentX, panelY + 53, panelX + panelW - 16, panelY + 54, BORDER);

        if (page == 0) {
            int gapX = 9;
            int cardW = (contentW - gapX) / 2;
            int cardH = 48;
            int gapY = 8;
            int startY = panelY + 65;
            drawToggleCard(context, mouseX, mouseY, contentX, startY, cardW, cardH, 0,
                    "Movement trail", "Particles follow your movement.", AetherVisualsClient.CONFIG.movementTrail);
            drawToggleCard(context, mouseX, mouseY, contentX + cardW + gapX, startY, cardW, cardH, 1,
                    "Target aura", "A subtle orbit around nearby entities.", AetherVisualsClient.CONFIG.targetAura);
            drawToggleCard(context, mouseX, mouseY, contentX, startY + cardH + gapY, cardW, cardH, 2,
                    "Hit particles", "A burst of particles on hit.", AetherVisualsClient.CONFIG.hitParticles);
            drawToggleCard(context, mouseX, mouseY, contentX + cardW + gapX, startY + cardH + gapY, cardW, cardH, 3,
                    "Jump circle", "A ring appears when you land.", AetherVisualsClient.CONFIG.jumpCircle);
            drawToggleCard(context, mouseX, mouseY, contentX, startY + 2 * (cardH + gapY), cardW, cardH, 4,
                    "3D target ring", "A marker around your targets.", AetherVisualsClient.CONFIG.targetRing3d);
            drawToggleCard(context, mouseX, mouseY, contentX + cardW + gapX, startY + 2 * (cardH + gapY), cardW, cardH, 5,
                    "China hat", "A floating particle ring above you.", AetherVisualsClient.CONFIG.chinaHat);
            drawToggleCard(context, mouseX, mouseY, contentX, startY + 3 * (cardH + gapY), cardW, cardH, 6,
                    "Orbiting stars", "Stars circle around your player.", AetherVisualsClient.CONFIG.orbitingStars);
            drawToggleCard(context, mouseX, mouseY, contentX + cardW + gapX, startY + 3 * (cardH + gapY), cardW, cardH, 7,
                    "Damage tint", "A soft tint when taking damage.", AetherVisualsClient.CONFIG.damageTint);
        } else if (page == 1) {
            drawToggleCard(context, mouseX, mouseY, contentX, panelY + 68, contentW, 48, 8,
                    "Minimal HUD", "Show the Aether status panel in-game.", AetherVisualsClient.CONFIG.hud);
            drawInfoCard(context, contentX, panelY + 128, contentW, 82,
                    "HUD preview", "A compact dark panel with active modules and FPS.",
                    "POSITION  ·  TOP LEFT");
        } else {
            drawActionCard(context, mouseX, mouseY, contentX, panelY + 68, contentW, 58,
                    "Accent theme", AetherVisualsClient.CONFIG.softTheme ? "Violet" : "Mint",
                    "Switch the interface accent color.", "CHANGE", 0);
            drawActionCard(context, mouseX, mouseY, contentX, panelY + 137, contentW, 58,
                    "Particle density", "Level " + AetherVisualsClient.CONFIG.particleDensity + " / 4",
                    "Cycle through particle intensity.", "CYCLE", 1);
        }

        int footerY = panelY + panelH - 18;
        context.drawText(textRenderer, Text.literal("AETHER VISUALS  •  SETTINGS SAVE AUTOMATICALLY"),
                contentX, footerY, MUTED, false);
        context.drawText(textRenderer, Text.literal("RIGHT SHIFT  ·  ESC TO CLOSE"),
                panelX + panelW - 155, footerY, MUTED, false);
        // Intentionally do not call super.render(): the background is drawn above
        // without Minecraft's default blurred panorama.
    }

    private void navItem(DrawContext context, int mouseX, int mouseY, int id,
                         String symbol, int y, int accent) {
        int x = panelX + 9;
        int w = sidebarW - 18;
        boolean selected = page == id;
        boolean hovered = inside(mouseX, mouseY, x, y - 7, w, 31);
        if (selected) {
            context.fill(x, y - 7, x + w, y + 24, 0xFF24283A);
            context.fill(x, y - 7, x + 2, y + 24, accent);
        } else if (hovered) {
            context.fill(x, y - 7, x + w, y + 24, CARD_HOVER);
        }
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(symbol),
                x + w / 2, y + 3, selected ? accent : MUTED);
    }

    private void drawToggleCard(DrawContext context, int mouseX, int mouseY, int x, int y,
                                int w, int h, int id, String title, String description, boolean enabled) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        context.fill(x, y, x + w, y + h, hovered ? CARD_HOVER : CARD);
        context.fill(x, y, x + 2, y + h, enabled ? accent() : BORDER);
        context.drawTextWithShadow(textRenderer, Text.literal("✥"), x + 10, y + 17, accent());
        context.drawTextWithShadow(textRenderer, Text.literal(title), x + 25, y + 9, TEXT);
        context.drawText(textRenderer, Text.literal(description), x + 25, y + 25, MUTED, false);

        int switchW = 28;
        int switchH = 14;
        int sx = x + w - switchW - 10;
        int sy = y + (h - switchH) / 2;
        context.fill(sx, sy, sx + switchW, sy + switchH, enabled ? 0xFF286B5A : 0xFF394153);
        int knobX = enabled ? sx + 16 : sx + 2;
        context.fill(knobX, sy + 2, knobX + 10, sy + 12, enabled ? 0xFFFFFFFF : 0xFFB7C0D0);
    }

    private void drawInfoCard(DrawContext context, int x, int y, int w, int h,
                              String title, String description, String footer) {
        context.fill(x, y, x + w, y + h, CARD);
        context.fill(x, y, x + 2, y + h, accent());
        context.drawTextWithShadow(textRenderer, Text.literal(title), x + 13, y + 11, TEXT);
        context.drawText(textRenderer, Text.literal(description), x + 13, y + 30, MUTED, false);
        context.drawText(textRenderer, Text.literal(footer), x + 13, y + h - 17, accent(), false);
    }

    private void drawActionCard(DrawContext context, int mouseX, int mouseY, int x, int y,
                                int w, int h, String title, String value, String description,
                                String action, int id) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        context.fill(x, y, x + w, y + h, hovered ? CARD_HOVER : CARD);
        context.fill(x, y, x + 2, y + h, accent());
        context.drawTextWithShadow(textRenderer, Text.literal(title), x + 13, y + 9, TEXT);
        context.drawText(textRenderer, Text.literal(description), x + 13, y + 27, MUTED, false);
        int bx = x + w - 105;
        context.fill(bx, y + 13, bx + 92, y + 43, 0xFF30394D);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(value), bx + 46, y + 22, accent());
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int navX = panelX + 9;
        int navW = sidebarW - 18;
        if (inside(mouseX, mouseY, navX, panelY + 58, navW, 31)) { page = 0; return true; }
        if (inside(mouseX, mouseY, navX, panelY + 101, navW, 31)) { page = 1; return true; }
        if (inside(mouseX, mouseY, navX, panelY + 144, navW, 31)) { page = 2; return true; }

        if (page == 0) {
            int gapX = 9;
            int cardW = (contentW - gapX) / 2;
            int cardH = 48;
            int gapY = 8;
            int startY = panelY + 65;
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
        } else if (page == 1) {
            if (inside(mouseX, mouseY, contentX, panelY + 68, contentW, 48)) {
                AetherVisualsClient.CONFIG.hud = !AetherVisualsClient.CONFIG.hud;
                AetherVisualsClient.CONFIG.save();
                return true;
            }
        } else {
            if (inside(mouseX, mouseY, contentX, panelY + 68, contentW, 58)) {
                AetherVisualsClient.CONFIG.softTheme = !AetherVisualsClient.CONFIG.softTheme;
                AetherVisualsClient.CONFIG.save();
                return true;
            }
            if (inside(mouseX, mouseY, contentX, panelY + 137, contentW, 58)) {
                AetherVisualsClient.CONFIG.particleDensity = AetherVisualsClient.CONFIG.particleDensity % 4 + 1;
                AetherVisualsClient.CONFIG.save();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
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
            default -> { return; }
        }
        config.save();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
