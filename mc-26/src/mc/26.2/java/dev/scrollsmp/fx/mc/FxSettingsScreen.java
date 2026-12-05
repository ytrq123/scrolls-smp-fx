package dev.scrollsmp.fx.mc;

import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.config.FxConfig;
import java.util.Locale;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

final class FxSettingsScreen extends Screen {
    private static final int W = 150;
    private static final int H = 20;
    private static final int ROW = 24;

    private final Screen parent;
    private final FxCore core;
    private final FxConfig config;
    private PercentSlider bloomStrength;

    FxSettingsScreen(Screen parent, FxCore core) {
        super(Component.translatable("scrollsfx.settings.title"));
        this.parent = parent;
        this.core = core;
        this.config = core.config();
    }

    @Override
    protected void init() {
        int left = width / 2 - W - 5;
        int right = width / 2 + 5;
        int y = Math.max(32, height / 6);

        CycleButton<Boolean> enabled = addRenderableWidget(CycleButton.onOffBuilder(config.enabled)
                .create(left, y, W, H, Component.translatable("scrollsfx.option.enabled"),
                        (button, value) -> config.enabled = value));
        enabled.setTooltip(Tooltip.create(Component.translatable("scrollsfx.option.enabled.tooltip")));
        CycleButton<FxConfig.Quality> quality = addRenderableWidget(CycleButton.<FxConfig.Quality>builder(
                        value -> Component.translatable("scrollsfx.quality." + value.name().toLowerCase(Locale.ROOT)),
                        config.quality)
                .withValues(FxConfig.Quality.values())
                .create(right, y, W, H, Component.translatable("scrollsfx.option.quality"),
                        (button, value) -> config.quality = value));
        quality.setTooltip(Tooltip.create(Component.translatable("scrollsfx.option.quality.tooltip")));

        y += ROW;
        addRenderableWidget(new PercentSlider(left, y, "scrollsfx.option.camera_shake", config.cameraShake,
                value -> config.cameraShake = value));

        y += ROW;
        addRenderableWidget(CycleButton.onOffBuilder(config.bloom)
                .create(left, y, W, H, Component.translatable("scrollsfx.option.bloom"), (button, value) -> {
                    config.bloom = value;
                    bloomStrength.active = value;
                }));
        bloomStrength = addRenderableWidget(new PercentSlider(right, y, "scrollsfx.option.bloom_strength",
                config.bloomStrength, value -> config.bloomStrength = value));
        bloomStrength.active = config.bloom;

        y += ROW;
        addRenderableWidget(CycleButton.onOffBuilder(config.colourGrading)
                .create(left, y, W, H, Component.translatable("scrollsfx.option.colour_grading"),
                        (button, value) -> config.colourGrading = value));
        CycleButton<Boolean> chromatic = addRenderableWidget(CycleButton.onOffBuilder(config.chromaticAberration)
                .create(right, y, W, H, Component.translatable("scrollsfx.option.chromatic"),
                        (button, value) -> config.chromaticAberration = value));
        chromatic.setTooltip(Tooltip.create(Component.translatable("scrollsfx.option.chromatic.tooltip")));

        y += ROW + 12;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(width / 2 - 100, y, 200, H).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, 15, 0xFFFFFFFF);
        String status = !config.enabled ? "scrollsfx.status.off"
                : FxNetwork.linked() ? "scrollsfx.status.linked" : "scrollsfx.status.unlinked";
        graphics.centeredText(font, Component.translatable(status), width / 2, Math.max(32, height / 6) - 12,
                0xFFA0A0A0);
    }

    @Override
    public void removed() {
        config.save();
        FxNetwork.settingsChanged();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    private static final class PercentSlider extends AbstractSliderButton {
        private final String key;
        private final IntConsumer apply;

        PercentSlider(int x, int y, String key, int percent, IntConsumer apply) {
            super(x, y, W, H, Component.empty(), percent / 100.0);
            this.key = key;
            this.apply = apply;
            updateMessage();
        }

        private int percent() {
            return (int) Math.round(value * 100.0);
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable(key, percent()));
        }

        @Override
        protected void applyValue() {
            apply.accept(percent());
        }
    }
}
