package com.nightclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.function.BooleanSupplier;

public final class NightClientMenuScreen extends Screen {
    public NightClientMenuScreen() {
        super(Text.translatable("screen.nightclient.menu.title"));
    }

    @Override
    protected void init() {
        int buttonWidth = Math.min(280, this.width - 24);
        int buttonX = (this.width - buttonWidth) / 2;
        int startY = this.height / 2 - 82;
        int gap = 27;

        addToggle(buttonX, startY, buttonWidth, Text.translatable("module.nightclient.xray"),
                () -> NightClient.XRAY_ENABLED, () -> NightClient.toggleXray(this.client));
        addToggle(buttonX, startY + gap, buttonWidth, Text.translatable("module.nightclient.esp"),
                () -> NightClient.ESP_ENABLED, () -> NightClient.toggleEsp(this.client));
        addToggle(buttonX, startY + gap * 2, buttonWidth, Text.translatable("module.nightclient.killaura"),
                () -> NightClient.KILLAURA_ENABLED, () -> NightClient.toggleKillAura(this.client));
        addToggle(buttonX, startY + gap * 3, buttonWidth, Text.translatable("module.nightclient.autototem"),
                () -> NightClient.AUTOTOTEM_ENABLED, () -> NightClient.toggleAutoTotem(this.client));

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("screen.nightclient.menu.settings"),
                button -> this.client.setScreen(new KillAuraSettingsScreen(this))
        ).dimensions(buttonX, startY + gap * 4 + 5, buttonWidth, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("gui.done"),
                button -> this.close()
        ).dimensions(buttonX, startY + gap * 4 + 32, buttonWidth, 20).build());
    }

    private void addToggle(int x, int y, int width, Text moduleName,
                           BooleanSupplier enabled, Runnable toggle) {
        ButtonWidget widget = ButtonWidget.builder(
                toggleText(moduleName, enabled.getAsBoolean()),
                button -> {
                    toggle.run();
                    button.setMessage(toggleText(moduleName, enabled.getAsBoolean()));
                }
        ).dimensions(x, y, width, 20).build();
        this.addDrawableChild(widget);
    }

    private static Text toggleText(Text moduleName, boolean enabled) {
        return Text.literal(moduleName.getString() + ": ")
                .append(Text.translatable(enabled ? "gui.nightclient.on" : "gui.nightclient.off")
                        .formatted(enabled ? Formatting.GREEN : Formatting.RED));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2,
                this.height / 2 - 112, 0xFFFFFF);
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.translatable("screen.nightclient.menu.hint"), this.width / 2,
                this.height / 2 - 96, 0xAAAAAA);
        super.render(context, mouseX, mouseY, delta);
    }
}
