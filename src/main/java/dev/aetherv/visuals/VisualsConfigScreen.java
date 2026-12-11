
@Override
public void render(DrawContext context, int mouseX, int mouseY, float delta) {

    // Completely sharp background - no blur
    context.fill(0, 0, width, height, 0xE6080B12);

    int accent = accent();

    // Main panel
    context.fill(panelX - 1, panelY - 1,
            panelX + panelW + 1, panelY + panelH + 1, 0xFF070910);

    context.fill(panelX, panelY,
            panelX + panelW, panelY + panelH, PANEL);

    context.fill(panelX, panelY,
            panelX + panelW, panelY + 2, accent);

    // Sidebar
    context.fill(panelX, panelY + 2,
            panelX + sidebarW, panelY + panelH, SIDEBAR);

    context.drawCenteredTextWithShadow(
            textRenderer, Text.literal("A"),
            panelX + sidebarW / 2, panelY + 17, accent
    );

    navItem(context, mouseX, mouseY, 0, "✦", panelY + 65, accent);
    navItem(context, mouseX, mouseY, 1, "▣", panelY + 108, accent);
    navItem(context, mouseX, mouseY, 2, "⚙", panelY + 151, accent);

    String heading = page == 0 ? "Visual modules"
            : page == 1 ? "HUD settings" : "Appearance";

    String subtitle = page == 0
            ? "Choose the visual effects you want to use."
            : page == 1
            ? "Keep your on-screen information clean and readable."
            : "Personalize the Aether Visuals interface.";

    context.drawTextWithShadow(
            textRenderer, Text.literal(heading),
            contentX, panelY + 18, TEXT
    );

    context.drawText(
            textRenderer, Text.literal(subtitle),
            contentX, panelY + 34, MUTED, false
    );

    context.fill(contentX, panelY + 53,
            panelX + panelW - 16, panelY + 54, BORDER);

    if (page == 0) {
        int gapX = 9;
        int cardW = (contentW - gapX) / 2;
        int cardH = 48;
        int gapY = 8;
        int startY = panelY + 65;

        drawToggleCard(context, mouseX, mouseY,
                contentX, startY, cardW, cardH, 0,
                "Movement trail", "Particles follow your movement.",
                AetherVisualsClient.CONFIG.movementTrail);

        drawToggleCard(context, mouseX, mouseY,
                contentX + cardW + gapX, startY, cardW, cardH, 1,
                "Target aura", "A subtle orbit around nearby entities.",
                AetherVisualsClient.CONFIG.targetAura);

        drawToggleCard(context, mouseX, mouseY,
                contentX, startY + 56, cardW, cardH, 2,
                "Hit particles", "A burst of particles on hit.",
                AetherVisualsClient.CONFIG.hitParticles);

        drawToggleCard(context, mouseX, mouseY,
                contentX + cardW + gapX, startY + 56, cardW, cardH, 3,
                "Jump circle", "A ring appears when you land.",
                AetherVisualsClient.CONFIG.jumpCircle);

        drawToggleCard(context, mouseX, mouseY,
                contentX, startY + 112, cardW, cardH, 4,
                "3D target ring", "A marker around your targets.",
                AetherVisualsClient.CONFIG.targetRing3d);

        drawToggleCard(context, mouseX, mouseY,
                contentX + cardW + gapX, startY + 112,
                cardW, cardH, 5, "China hat",
                "A floating particle ring above you.",
                AetherVisualsClient.CONFIG.chinaHat);

        drawToggleCard(context, mouseX, mouseY,
                contentX, startY + 168, cardW, cardH, 6,
                "Orbiting stars", "Stars circle around your player.",
                AetherVisualsClient.CONFIG.orbitingStars);

        drawToggleCard(context, mouseX, mouseY,
                contentX + cardW + gapX, startY + 168,
                cardW, cardH, 7, "Damage tint",
                "A soft tint when taking damage.",
                AetherVisualsClient.CONFIG.damageTint);

    } else if (page == 1) {
        drawToggleCard(context, mouseX, mouseY,
                contentX, panelY + 68, contentW, 48, 8,
                "Minimal HUD", "Show the Aether status panel.",
                AetherVisualsClient.CONFIG.hud);

    } else {
        drawActionCard(context, mouseX, mouseY,
                contentX, panelY + 68, contentW, 58,
                "Accent theme",
                AetherVisualsClient.CONFIG.softTheme ? "Violet" : "Mint",
                "Switch the interface accent color.", "CHANGE", 0);

        drawActionCard(context, mouseX, mouseY,
                contentX, panelY + 137, contentW, 58,
                "Particle density",
                "Level " + AetherVisualsClient.CONFIG.particleDensity + " / 4",
                "Cycle through particle intensity.", "CYCLE", 1);
    }

    int footerY = panelY + panelH - 18;

    context.drawText(textRenderer,
            Text.literal("AETHER VISUALS"),
            contentX, footerY, MUTED, false);

    context.drawText(textRenderer,
            Text.literal("RIGHT SHIFT  ·  ESC TO CLOSE"),
            panelX + panelW - 155, footerY, MUTED, false);

    // No super.render() call here.
}
