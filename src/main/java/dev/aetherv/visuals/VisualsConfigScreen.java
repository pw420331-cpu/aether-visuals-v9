package dev.aetherv.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public final class VisualsConfigScreen extends Screen {
    private static final int BACKGROUND = 0xF00B0D14;
    private static final int PANEL = 0xF0141722;
    private static final int PANEL_LIGHT = 0xFF1B1F2D;
    private static final int PANEL_HOVER = 0xFF242A3B;
    private static final int BORDER = 0xFF30364A;
    private static final int TEXT = 0xFFF2F3FA;
    private static final int MUTED = 0xFF9299AD;
    private static final int GREEN = 0xFF75E0C1;
    private static final int RED = 0xFFEF8194;

    private int page = 0;
    private int panelX, panelY, panelW, panelH;
    private int accent() {
        return AetherVisualsClient.CONFIG.softTheme ? 0xFFB49AFF : 0xFF62DCCF;
    }

    public VisualsConfigScreen() {
        super(Text.literal("Aether Visuals"));
    }

    @Override
    protected void init() {
        panelW = Math.min(650, width - 28);
        panelH = Math.min(410, height - 24);
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        int accent = accent();
        // Main window and subtle layered border.
        context.fill(panelX - 1, panelY - 1, panelX + panelW + 1, panelY + panelH + 1, 0xFF080A10);
        context.fill(panelX, panelY, panelX + panelW, panelY + panelH, PANEL);
        context.fill(panelX, panelY, panelX + panelW, panelY + 3, accent);

        // Sidebar.
        int sidebarW = 126;
        context.fill(panelX, panelY + 3, panelX + sidebarW, panelY + panelH, 0xFF10131D);
        context.fill(panelX + sidebarW, panelY + 18, panelX + sidebarW + 1, panelY + panelH - 18, BORDER);

        context.drawTextWithShadow(textRenderer, Text.literal("AETHER"), panelX + 17, panelY + 19, TEXT);
        context.drawText(textRenderer, Text.literal("VISUALS"), panelX + 17, panelY + 32, accent, false);
        context.fill(panelX + 16, panelY + 52, panelX + 108, panelY + 53, BORDER);

        drawNav(context, mouseX, mouseY, 0, "Effects", panelY + 70, accent);
        drawNav(context, mouseX, mouseY, 1, "HUD", panelY + 105, accent);
        drawNav(context, mouseX, mouseY, 2, "Style", panelY + 140, accent);

        context.drawText(textRenderer, Text.literal("FABRIC  /  1.21.1"), panelX + 16,
                panelY + panelH - 25, MUTED, false);

        int contentX = panelX + sidebarW + 20;
        int contentW = panelW - sidebarW - 38;
        context.drawTextWithShadow(textRenderer,
                Text.literal(page == 0 ? "Visual modules" : page == 1 ? "HUD settings" : "Appearance"),
                contentX, panelY + 20, TEXT);
        context.drawText(textRenderer,
                Text.literal(page == 0 ? "Enable the effects you want to see in-game."
                        : page == 1 ? "Keep your on-screen information clean and readable."
                        : "Choose the accent color and particle intensity."),
                contentX, panelY + 37, MUTED, false);
        context.fill(contentX, panelY + 57, panelX + panelW - 18, panelY + 58, BORDER);

        if (page == 0) {
            int cardW = (contentW - 10) / 2;
            int startY = panelY + 72;
            int gapY = 9;
            drawToggleCard(context, mouseX, mouseY, contentX, startY, cardW, 62, 0,
                    "Movement trail", "Particles follow your movement.", AetherVisualsClient.CONFIG.movementTrail);
            drawToggleCard(context, mouseX, mouseY, contentX + cardW + 10, startY, cardW, 62, 1,
                    "Target aura", "A subtle orbit around nearby entities.", AetherVisualsClient.CONFIG.targetAura);
            drawToggleCard(context, mouseX, mouseY, contentX, startY + 71, cardW, 62, 2,
                    "Hit particles", "A burst of particles on hit.", AetherVisualsClient.CONFIG.hitParticles);
            drawToggleCard(context, mouseX, mouseY, contentX + cardW + 10, startY + 71, cardW, 62, 3,
                    "Jump circle", "A ring appears when you land.", AetherVisualsClient.CONFIG.jumpCircle);
            drawToggleCard(context, mouseX, mouseY, contentX, startY + 142, cardW, 62, 4,
                    "3D target ring", "A decorative marker around targets.", AetherVisualsClient.CONFIG.targetRing3d);
            drawToggleCard(context, mouseX, mouseY, contentX + cardW + 10, startY + 142, cardW, 62, 5,
                    "China hat", "A floating particle ring above you.", AetherVisualsClient.CONFIG.chinaHat);
            drawToggleCard(context, mouseX, mouseY, contentX, startY + 213, cardW, 62, 6,
                    "Orbiting stars", "Small stars circle around your player.", AetherVisualsClient.CONFIG.orbitingStars);
            drawToggleCard(context, mouseX, mouseY, contentX + cardW + 10, startY + 213, cardW, 62, 7,
                    "Damage tint", "A soft screen tint when taking damage.", AetherVisualsClient.CONFIG.damageTint);
        } else if (page == 1) {
            int cardW = contentW;
            drawToggleCard(context, mouseX, mouseY, contentX, panelY + 78, cardW, 66, 8,
                    "Minimal HUD", "Show the Aether status panel in-game.", AetherVisualsClient.CONFIG.hud);
            drawInfoCard(context, contentX, panelY + 157, cardW, 92,
                    "HUD preview", "A compact dark panel with your active visual modules and FPS.",
                    "POSITION  ·  TOP LEFT");
        } else {
            int cardW = contentW;
            drawActionCard(context, mouseX, mouseY, contentX, panelY + 78, cardW, 70,
                    "Accent theme", AetherVisualsClient.CONFIG.softTheme ? "Violet / Lavender" : "Mint / Aqua",
                    "Click to switch the interface accent.", "CHANGE", 0);
            drawActionCard(context, mouseX, mouseY, contentX, panelY + 160, cardW, 70,
                    "Particle density", "Level " + AetherVisualsClient.CONFIG.particleDensity + "  /  4",
                    "Click to cycle through particle intensity.", "CYCLE", 1);
        }

        // Footer.
        int footerY = panelY + panelH - 31;
        context.fill(contentX, footerY - 8, panelX + panelW - 18, footerY - 7, BORDER);
        context.drawText(textRenderer, Text.literal("SETTINGS SAVE AUTOMATICALLY"), contentX, footerY, MUTED, false);
        context.drawText(textRenderer, Text.literal("RIGHT SHIFT  ·  ESC TO CLOSE"),
                panelX + panelW - 174, footerY, MUTED, false);
        super.render(context, mouseX, mouseY, delta);
    }

    private void drawNav(DrawContext context, int mouseX, int mouseY, int id, String label, int y, int accent) {
        int x = panelX + 10;
        int w = 106;
        boolean selected = page == id;
        boolean hovered = inside(mouseX, mouseY, x, y - 5, w, 27);
        if (selected) {
            context.fill(x, y - 5, x + w, y + 22, 0xFF252238);
            context.fill(x, y - 5, x + 3, y + 22, accent);
        } else if (hovered) {
            context.fill(x, y - 5, x + w, y + 22, PANEL_HOVER);
        }
        context.drawText(textRenderer, Text.literal(label), x + 13, y + 4,
                selected ? TEXT : MUTED, false);
        if (selected) context.fill(x + 88, y + 5, x + 94, y + 11, accent);
    }

    private void drawToggleCard(DrawContext context, int mouseX, int mouseY, int x, int y,
                                int w, int h, int id, String title, String description, boolean enabled) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        context.fill(x, y, x + w, y + h, hovered ? PANEL_HOVER : PANEL_LIGHT);
        context.fill(x, y, x + w, y + 1, enabled ? accent() : BORDER);
        context.drawTextWithShadow(textRenderer, Text.literal(title), x + 11, y + 10, TEXT);
        context.drawText(textRenderer, Text.literal(description), x + 11, y + 27, MUTED, false);

        int pillW = 43;
        int pillX = x + w - pillW - 10;
        int pillY = y + h - 20;
        context.fill(pillX, pillY, pillX + pillW, pillY + 14, enabled ? 0xFF24483F : 0xFF343744);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(enabled ? "ON" : "OFF"),
                pillX + pillW / 2, pillY + 3, enabled ? GREEN : 0xFFB0B4C1);
        context.fill(x + w - 10, y + 10, x + w - 7, y + 13, enabled ? accent() : MUTED);
    }

    private void drawInfoCard(DrawContext context, int x, int y, int w, int h,
                              String title, String description, String footer) {
        context.fill(x, y, x + w, y + h, PANEL_LIGHT);
        context.fill(x, y, x + w, y + 1, accent());
        context.drawTextWithShadow(textRenderer, Text.literal(title), x + 12, y + 12, TEXT);
        context.drawText(textRenderer, Text.literal(description), x + 12, y + 32, MUTED, false);
        context.drawText(textRenderer, Text.literal(footer), x + 12, y + h - 18, accent(), false);
    }

    private void drawActionCard(DrawContext context, int mouseX, int mouseY, int x, int y,
                                int w, int h, String title, String value, String description,
                                String action, int id) {
        boolean hovered = inside(mouseX, mouseY, x, y, w, h);
        context.fill(x, y, x + w, y + h, hovered ? PANEL_HOVER : PANEL_LIGHT);
        context.fill(x, y, x + w, y + 1, accent());
        context.drawTextWithShadow(textRenderer, Text.literal(title), x + 12, y + 10, TEXT);
        context.drawText(textRenderer, Text.literal(description), x + 12, y + 29, MUTED, false);
        int bx = x + w - 105;
        context.fill(bx, y + 12, bx + 92, y + 42, 0xFF303047);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal(value), bx + 46, y + 17, accent());
        context.drawText(textRenderer, Text.literal(action), x + 12, y + h - 15, accent(), false);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int sidebarX = panelX + 10;
        if (inside(mouseX, mouseY, sidebarX, panelY + 65, 106, 30)) { page = 0; return true; }
        if (inside(mouseX, mouseY, sidebarX, panelY + 100, 106, 30)) { page = 1; return true; }
        if (inside(mouseX, mouseY, sidebarX, panelY + 135, 106, 30)) { page = 2; return true; }

        int contentX = panelX + 146;
        int contentW = panelW - 164;
        if (page == 0) {
            int cardW = (contentW - 10) / 2;
            int startY = panelY + 72;
            int[] ys = {startY, startY, startY + 71, startY + 71,
                    startY + 142, startY + 142, startY + 213, startY + 213};
            int[] xs = {contentX, contentX + cardW + 10, contentX, contentX + cardW + 10,
                    contentX, contentX + cardW + 10, contentX, contentX + cardW + 10};
            for (int i = 0; i < 8; i++) {
                if (inside(mouseX, mouseY, xs[i], ys[i], cardW, 62)) {
                    toggle(i);
                    return true;
                }
            }
        } else if (page == 1) {
            if (inside(mouseX, mouseY, contentX, panelY + 78, contentW, 66)) {
                AetherVisualsClient.CONFIG.hud = !AetherVisualsClient.CONFIG.hud;
                AetherVisualsClient.CONFIG.save();
                return true;
            }
        } else {
            if (inside(mouseX, mouseY, contentX, panelY + 78, contentW, 70)) {
                AetherVisualsClient.CONFIG.softTheme = !AetherVisualsClient.CONFIG.softTheme;
                AetherVisualsClient.CONFIG.save();
                return true;
            }
            if (inside(mouseX, mouseY, contentX, panelY + 160, contentW, 70)) {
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
