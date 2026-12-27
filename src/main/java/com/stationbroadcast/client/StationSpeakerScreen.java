package com.stationbroadcast.client;

import com.stationbroadcast.block.StationSpeakerBlockEntity;
import com.stationbroadcast.config.SpeakerConfig;
import com.stationbroadcast.menu.StationSpeakerMenu;
import com.stationbroadcast.network.SaveSpeakerConfigC2SPayload;
import com.stationbroadcast.network.TriggerSpeakerC2SPayload;
import com.stationbroadcast.text.BroadcastScript;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

public class StationSpeakerScreen extends Screen implements MenuAccess<StationSpeakerMenu> {
    private static final int PANEL_WIDTH = 360;
    private static final int PANEL_HEIGHT = 224;
    private static final int COLOR_TEXT = 0xE8EEF4;
    private static final int COLOR_LABEL = 0xBFD0DE;
    private static final int COLOR_HINT = 0x8FA3B5;
    private static final int COLOR_BORDER = 0xFF5C7084;
    private static final int COLOR_PANEL = 0xF010161D;
    private static final int STATUS_OK = 0x66FF88;
    private static final int STATUS_INFO = 0xFFE066;
    private static final int STATUS_ERROR = 0xFF6666;

    private final StationSpeakerMenu menu;
    private final BlockPos pos;
    private SpeakerConfig draft = SpeakerConfig.DEFAULT;
    private boolean draftLoaded;

    private MultiLineEditBox textBox;
    private Button radiusButton;
    private ValueSlider volumeSlider;
    private ValueSlider speedSlider;
    private Button startButton;
    private Button endButton;
    private Button redstoneButton;
    private Button nonOpButton;

    private Component statusMessage;
    private int statusColor = STATUS_INFO;
    private long statusExpireAt;

    private final BiConsumer<BlockPos, ClientSpeakerConfigStore.Snapshot> syncListener = this::onSyncReceived;

    public StationSpeakerScreen(StationSpeakerMenu menu, net.minecraft.world.entity.player.Inventory inventory, Component title) {
        super(title);
        this.menu = menu;
        this.pos = menu.getPos();
    }

    @Override
    public StationSpeakerMenu getMenu() {
        return menu;
    }

    private void onSyncReceived(BlockPos changedPos, ClientSpeakerConfigStore.Snapshot snapshot) {
        if (pos.equals(changedPos)) {
            applySynced(snapshot.config(), snapshot.afterSave());
        }
    }

    @Override
    protected void init() {
        ClientSpeakerConfigStore.removeListener(syncListener);
        if (!draftLoaded) {
            draftLoaded = true;
            ClientSpeakerConfigStore.Snapshot snapshot = ClientSpeakerConfigStore.get(pos);
            if (snapshot != null) {
                draft = snapshot.config();
            } else {
                SpeakerConfig fromBlockEntity = readConfigFromClientBlockEntity();
                draft = fromBlockEntity != null ? fromBlockEntity : SpeakerConfig.DEFAULT;
            }
        }

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        this.textBox = new MultiLineEditBox(this.font, left + 20, top + 20, 320, 54,
                Component.translatable("gui.stationbroadcast.text.placeholder"),
                Component.translatable("gui.stationbroadcast.text.title"));
        this.textBox.setCharacterLimit(SpeakerConfig.MAX_TEXT_LENGTH);
        this.textBox.setValue(this.draft.text());
        this.textBox.setValueListener(value -> {
            this.draft = this.draft.withText(value);
        });
        this.addRenderableWidget(this.textBox);

        this.radiusButton = Button.builder(radiusLabel(this.draft.radius()), button -> {
            this.draft = this.draft.withRadius(SpeakerConfig.nextRadius(this.draft.radius()));
            button.setMessage(radiusLabel(this.draft.radius()));
        }).bounds(left + 20, top + 100, 150, 18).build();
        this.addRenderableWidget(this.radiusButton);

        this.volumeSlider = new ValueSlider(left + 20, top + 131, 150, 18,
                "gui.stationbroadcast.volume.value",
                SpeakerConfig.MIN_VOLUME, SpeakerConfig.MAX_VOLUME, 1.0, this.draft.volume(),
                value -> String.valueOf((int) Math.round(value)),
                value -> {
                    this.draft = this.draft.withVolume((int) Math.round(value));
                });
        this.addRenderableWidget(this.volumeSlider);

        this.speedSlider = new ValueSlider(left + 20, top + 162, 150, 18,
                "gui.stationbroadcast.speed.value",
                SpeakerConfig.MIN_SPEED, SpeakerConfig.MAX_SPEED, 0.05, this.draft.speed(),
                value -> String.format(Locale.ROOT, "%.2f", value),
                value -> {
                    this.draft = this.draft.withSpeed(value);
                });
        this.addRenderableWidget(this.speedSlider);

        this.startButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withPlayStart(!this.draft.playStart());
            this.updateToggleLabels();
        }).bounds(left + 190, top + 92, 150, 18).build();
        this.endButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withPlayEnd(!this.draft.playEnd());
            this.updateToggleLabels();
        }).bounds(left + 190, top + 113, 150, 18).build();
        this.redstoneButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withRedstoneEnabled(!this.draft.redstoneEnabled());
            this.updateToggleLabels();
        }).bounds(left + 190, top + 134, 150, 18).build();
        this.nonOpButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withAllowNonOp(!this.draft.allowNonOp());
            this.updateToggleLabels();
        }).bounds(left + 190, top + 155, 150, 18).build();
        this.addRenderableWidget(this.startButton);
        this.addRenderableWidget(this.endButton);
        this.addRenderableWidget(this.redstoneButton);
        this.addRenderableWidget(this.nonOpButton);
        this.updateToggleLabels();

        int buttonY = top + 197;
        this.addRenderableWidget(Button.builder(Component.translatable("gui.stationbroadcast.button.save"), button -> this.onSave())
                .bounds(left + 22, buttonY, 100, 18).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.stationbroadcast.button.play"), button -> this.onPlay())
                .bounds(left + 130, buttonY, 110, 18).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.stationbroadcast.button.close"), button -> this.onClose())
                .bounds(left + 248, buttonY, 90, 18).build());

        ClientSpeakerConfigStore.addListener(syncListener);
        this.setInitialFocus(this.textBox);
    }

    private SpeakerConfig readConfigFromClientBlockEntity() {
        if (this.minecraft == null || this.minecraft.level == null) {
            return null;
        }
        if (this.minecraft.level.getBlockEntity(this.pos) instanceof StationSpeakerBlockEntity speaker) {
            return speaker.getConfig();
        }
        return null;
    }

    private void updateToggleLabels() {
        if (this.startButton != null) {
            this.startButton.setMessage(toggleLabel("gui.stationbroadcast.toggle.start", this.draft.playStart()));
        }
        if (this.endButton != null) {
            this.endButton.setMessage(toggleLabel("gui.stationbroadcast.toggle.end", this.draft.playEnd()));
        }
        if (this.redstoneButton != null) {
            this.redstoneButton.setMessage(toggleLabel("gui.stationbroadcast.toggle.redstone", this.draft.redstoneEnabled()));
        }
        if (this.nonOpButton != null) {
            this.nonOpButton.setMessage(toggleLabel("gui.stationbroadcast.toggle.nonop", this.draft.allowNonOp()));
        }
    }

    private void applySynced(SpeakerConfig config, boolean afterSave) {
        if (config == null) {
            return;
        }
        this.draft = config;
        if (this.textBox != null && !this.textBox.getValue().equals(config.text())) {
            this.textBox.setValue(config.text());
        }
        if (this.radiusButton != null) {
            this.radiusButton.setMessage(radiusLabel(config.radius()));
        }
        if (this.volumeSlider != null) {
            this.volumeSlider.setSliderValue(config.volume());
        }
        if (this.speedSlider != null) {
            this.speedSlider.setSliderValue(config.speed());
        }
        this.updateToggleLabels();
        if (afterSave) {
            setStatus(Component.translatable("gui.stationbroadcast.status.saved"), STATUS_OK, 2500L);
        }
    }

    private void onSave() {
        SpeakerConfig config = this.draft;
        if (BroadcastScript.parse(config.text()).isEmpty()) {
            setStatus(Component.translatable("message.stationbroadcast.empty_text"), STATUS_ERROR, 3000L);
            return;
        }
        PacketDistributor.sendToServer(new SaveSpeakerConfigC2SPayload(this.pos, config));
        setStatus(Component.translatable("gui.stationbroadcast.status.saving"), STATUS_INFO, 3000L);
    }

    private void onPlay() {
        SpeakerConfig config = this.draft;
        if (BroadcastScript.parse(config.text()).isEmpty()) {
            setStatus(Component.translatable("message.stationbroadcast.empty_text"), STATUS_ERROR, 3000L);
            return;
        }
        PacketDistributor.sendToServer(new SaveSpeakerConfigC2SPayload(this.pos, config));
        PacketDistributor.sendToServer(new TriggerSpeakerC2SPayload(this.pos));
        setStatus(Component.translatable("gui.stationbroadcast.status.playing"), STATUS_INFO, 3000L);
    }

    private void setStatus(Component message, int color, long durationMillis) {
        this.statusMessage = message;
        this.statusColor = color;
        this.statusExpireAt = System.currentTimeMillis() + durationMillis;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.statusMessage != null && System.currentTimeMillis() >= this.statusExpireAt) {
            this.statusMessage = null;
        }
    }

    @Override
    public void removed() {
        ClientSpeakerConfigStore.removeListener(syncListener);
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fill(0, 0, this.width, this.height, 0x88000000);
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        guiGraphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, COLOR_PANEL);
        guiGraphics.fill(left, top, left + PANEL_WIDTH, top + 1, COLOR_BORDER);
        guiGraphics.fill(left, top + PANEL_HEIGHT - 1, left + PANEL_WIDTH, top + PANEL_HEIGHT, COLOR_BORDER);
        guiGraphics.fill(left, top, left + 1, top + PANEL_HEIGHT, COLOR_BORDER);
        guiGraphics.fill(left + PANEL_WIDTH - 1, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, COLOR_BORDER);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        guiGraphics.drawCenteredString(this.font, this.title, left + PANEL_WIDTH / 2, top + 7, COLOR_TEXT);
        guiGraphics.drawCenteredString(this.font, Component.translatable("gui.stationbroadcast.hint"),
                left + PANEL_WIDTH / 2, top + 78, COLOR_HINT);
        guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.label.radius"),
                left + 20, top + 90, COLOR_LABEL, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.label.volume"),
                left + 20, top + 121, COLOR_LABEL, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.label.speed"),
                left + 20, top + 152, COLOR_LABEL, false);
        if (this.statusMessage != null) {
            guiGraphics.drawCenteredString(this.font, this.statusMessage,
                    left + PANEL_WIDTH / 2, top + 186, this.statusColor);
        }
    }

    private static Component radiusLabel(int radius) {
        return Component.translatable("gui.stationbroadcast.radius.value", radius);
    }

    private static Component toggleLabel(String labelKey, boolean on) {
        return Component.translatable(labelKey).append(
                Component.translatable(on ? "gui.stationbroadcast.state.on" : "gui.stationbroadcast.state.off")
                        .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY));
    }

    private static final class ValueSlider extends AbstractSliderButton {
        private final double min;
        private final double max;
        private final double step;
        private final String labelKey;
        private final DoubleFunction<String> formatter;
        private final DoubleConsumer onChange;

        ValueSlider(int x, int y, int width, int height, String labelKey,
                    double min, double max, double step, double initialValue,
                    DoubleFunction<String> formatter, DoubleConsumer onChange) {
            super(x, y, width, height, Component.empty(), initialNormalized(initialValue, min, max, step));
            this.min = min;
            this.max = max;
            this.step = step;
            this.labelKey = labelKey;
            this.formatter = formatter;
            this.onChange = onChange;
            this.value = initialNormalized(initialValue, min, max, step);
            this.updateMessage();
        }

        void setSliderValue(double newValue) {
            this.value = initialNormalized(newValue, this.min, this.max, this.step);
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            if (this.formatter == null) {
                return;
            }
            double quantized = quantize(this.min + this.value * (this.max - this.min));
            this.setMessage(Component.translatable(this.labelKey, this.formatter.apply(quantized)));
        }

        @Override
        protected void applyValue() {
            double quantized = quantize(this.min + this.value * (this.max - this.min));
            this.value = (quantized - this.min) / (this.max - this.min);
            this.updateMessage();
            this.onChange.accept(quantized);
        }

        private double quantize(double raw) {
            double clamped = Math.max(this.min, Math.min(this.max, raw));
            if (this.step <= 0.0) {
                return clamped;
            }
            double steps = Math.rint((clamped - this.min) / this.step);
            return Math.max(this.min, Math.min(this.max, this.min + steps * this.step));
        }

        private static double initialNormalized(double value, double min, double max, double step) {
            double clamped = Math.max(min, Math.min(max, value));
            if (step > 0.0) {
                double steps = Math.rint((clamped - min) / step);
                clamped = Math.max(min, Math.min(max, min + steps * step));
            }
            return (clamped - min) / (max - min);
        }
    }
}
