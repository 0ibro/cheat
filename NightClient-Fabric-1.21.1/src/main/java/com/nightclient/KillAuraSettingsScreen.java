package com.nightclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.DoubleConsumer;

public final class KillAuraSettingsScreen extends Screen {
    private final Screen parent;

    public KillAuraSettingsScreen(Screen parent) {
        super(Text.translatable("screen.nightclient.killaura.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = this.width / 2;
        int sliderWidth = Math.min(300, this.width - 40);
        int sliderX = center - sliderWidth / 2;

        this.addDrawableChild(new RangeSlider(
                sliderX, this.height / 2 - 30, sliderWidth, 20,
                Text.translatable("screen.nightclient.killaura.range"),
                1.0, 7.0, 0.1, NightClient.KILLAURA_RANGE,
                value -> NightClient.KILLAURA_RANGE = value
        ));

        this.addDrawableChild(new RangeSlider(
                sliderX, this.height / 2 + 12, sliderWidth, 20,
                Text.translatable("screen.nightclient.killaura.angle"),
                100, 360, 1, NightClient.KILLAURA_ANGLE,
                value -> NightClient.KILLAURA_ANGLE = (int) Math.round(value)
        ));

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("screen.nightclient.killaura.reset"),
                button -> {
                    NightClient.KILLAURA_RANGE = 4.2;
                    NightClient.KILLAURA_ANGLE = 120;
                    this.client.setScreen(new KillAuraSettingsScreen(this.parent));
                }
        ).dimensions(center - 155, this.height / 2 + 62, 150, 20).build());

        this.addDrawableChild(ButtonWidget.builder(
                Text.translatable("gui.done"),
                button -> this.close()
        ).dimensions(center + 5, this.height / 2 + 62, 150, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.height / 2 - 83, 0xFFFFFF);
        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.translatable("screen.nightclient.killaura.help"),
                this.width / 2,
                this.height / 2 - 62,
                0xAAAAAA
        );
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        NightClient.saveConfig();
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }

    private static final class RangeSlider extends SliderWidget {
        private final Text label;
        private final double minimum;
        private final double maximum;
        private final double step;
        private final DoubleConsumer onChange;
        private boolean ready;

        private RangeSlider(
                int x, int y, int width, int height,
                Text label,
                double minimum, double maximum, double step, double current,
                DoubleConsumer onChange
        ) {
            super(x, y, width, height, label, (current - minimum) / (maximum - minimum));
            this.label = label;
            this.minimum = minimum;
            this.maximum = maximum;
            this.step = step;
            this.onChange = onChange;
            this.ready = true;
            this.applyValue();
        }

        @Override
        protected void updateMessage() {
            if (!this.ready) return;
            double current = this.minimum + this.value * (this.maximum - this.minimum);
            String formatted = this.step < 1 ? String.format(java.util.Locale.ROOT, "%.1f", current)
                    : Integer.toString((int) Math.round(current));
            this.setMessage(Text.literal(this.label.getString() + ": " + formatted));
        }

        @Override
        protected void applyValue() {
            if (!this.ready) return;
            double raw = this.minimum + this.value * (this.maximum - this.minimum);
            double snapped = Math.round(raw / this.step) * this.step;
            snapped = Math.max(this.minimum, Math.min(this.maximum, snapped));
            this.value = (snapped - this.minimum) / (this.maximum - this.minimum);
            this.onChange.accept(snapped);
            this.updateMessage();
        }
    }
}
