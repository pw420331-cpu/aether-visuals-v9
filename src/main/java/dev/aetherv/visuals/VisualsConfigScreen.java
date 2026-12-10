package dev.aetherv.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class VisualsConfigScreen extends Screen {
    private static final int PANEL = 0xF0141724;
    private static final int MUTED = 0xFFAAA9BD;

    public VisualsConfigScreen() { super(Text.literal("Aether Visuals")); }

    @Override
    protected void init() {
        int buttonWidth = 224;
        int left = width / 2 - buttonWidth / 2;
        int top = Math.max(36, height / 2 - 155);
        int gap = 23;
        addToggle(left, top, buttonWidth, "Movement trail", () -> AetherVisualsClient.CONFIG.movementTrail,
                v -> AetherVisualsClient.CONFIG.movementTrail = v);
        addToggle(left, top + gap, buttonWidth, "Target aura", () -> AetherVisualsClient.CONFIG.targetAura,
                v -> AetherVisualsClient.CONFIG.targetAura = v);
        addToggle(left, top + gap * 2, buttonWidth, "Hit particles", () -> AetherVisualsClient.CONFIG.hitParticles,
                v -> AetherVisualsClient.CONFIG.hitParticles = v);
        addToggle(left, top + gap * 3, buttonWidth, "Jump circle", () -> AetherVisualsClient.CONFIG.jumpCircle,
                v -> AetherVisualsClient.CONFIG.jumpCircle = v);
        addToggle(left, top + gap * 4, buttonWidth, "Minimal HUD", () -> AetherVisualsClient.CONFIG.hud,
                v -> AetherVisualsClient.CONFIG.hud = v);
        addToggle(left, top + gap * 5, buttonWidth, "3D target render", () -> AetherVisualsClient.CONFIG.targetRing3d,
                v -> AetherVisualsClient.CONFIG.targetRing3d = v);
        addToggle(left, top + gap * 6, buttonWidth, "China hat", () -> AetherVisualsClient.CONFIG.chinaHat,
                v -> AetherVisualsClient.CONFIG.chinaHat = v);
        addToggle(left, top + gap * 7, buttonWidth, "Orbiting stars", () -> AetherVisualsClient.CONFIG.orbitingStars,
                v -> AetherVisualsClient.CONFIG.orbitingStars = v);
        addToggle(left, top + gap * 8, buttonWidth, "Damage tint", () -> AetherVisualsClient.CONFIG.damageTint,
                v -> AetherVisualsClient.CONFIG.damageTint = v);
        addDrawableChild(ButtonWidget.builder(Text.literal("Particle density  ·  " + AetherVisualsClient.CONFIG.particleDensity), button -> {
            var config = AetherVisualsClient.CONFIG;
            config.particleDensity = config.particleDensity % 4 + 1;
            button.setMessage(Text.literal("Particle density  ·  " + config.particleDensity)); config.save();
        }).dimensions(left, top + gap * 9, buttonWidth, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Accent theme  ·  " + (AetherVisualsClient.CONFIG.softTheme ? "Violet" : "Mint")), button -> {
            var config = AetherVisualsClient.CONFIG;
            config.softTheme = !config.softTheme;
            button.setMessage(Text.literal("Accent theme  ·  " + (config.softTheme ? "Violet" : "Mint"))); config.save();
        }).dimensions(left, top + gap * 10, buttonWidth, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), button -> close())
                .dimensions(left, top + gap * 11 + 3, buttonWidth, 20).build());
    }

    private void addToggle(int x, int y, int w, String label, java.util.function.BooleanSupplier getter,
                           java.util.function.Consumer<Boolean> setter) {
        addDrawableChild(ButtonWidget.builder(toggleText(label, getter.getAsBoolean()), button -> {
            boolean next = !getter.getAsBoolean(); setter.accept(next);
            button.setMessage(toggleText(label, next)); AetherVisualsClient.CONFIG.save();
        }).dimensions(x, y, w, 20).build());
    }

    private static Text toggleText(String label, boolean enabled) {
        return Text.literal(label + "  ·  " + (enabled ? "ON" : "OFF"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int panelWidth = 282, panelHeight = 340;
        int left = width / 2 - panelWidth / 2, top = height / 2 - panelHeight / 2;
        context.fill(left, top, left + panelWidth, top + panelHeight, PANEL);
        context.fill(left, top, left + panelWidth, top + 2, AetherVisualsClient.CONFIG.softTheme ? 0xFF9B83FF : 0xFF57D9D0);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("A E T H E R   V I S U A L S"), width / 2, top + 11, 0xFFF4F0FF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("PREMIUM CLIENT VISUALS  /  1.21.1"), width / 2, top + 25, MUTED);
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("RIGHT SHIFT  ·  CONFIGURATION SAVED AUTOMATICALLY"), width / 2, top + panelHeight - 13, 0xFF85869A);
    }

    @Override public boolean shouldPause() { return false; }
}
