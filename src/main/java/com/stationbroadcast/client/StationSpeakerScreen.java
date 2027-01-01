package com.stationbroadcast.client;

import com.stationbroadcast.block.StationSpeakerBlockEntity;
import com.stationbroadcast.config.AutoSettings;
import com.stationbroadcast.config.SpeakerConfig;
import com.stationbroadcast.menu.StationSpeakerMenu;
import com.stationbroadcast.network.SaveSpeakerConfigC2SPayload;
import com.stationbroadcast.network.TriggerSpeakerC2SPayload;
import com.stationbroadcast.text.BroadcastScript;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public class StationSpeakerScreen extends Screen implements MenuAccess<StationSpeakerMenu> {
    private static final int PANEL_WIDTH = 420;
    private static final int PANEL_HEIGHT = 270;
    private static final int COLOR_TEXT = 0xE8EEF4;
    private static final int COLOR_LABEL = 0xBFD0DE;
    private static final int COLOR_HINT = 0x8FA3B5;
    private static final int COLOR_BORDER = 0xFF5C7084;
    private static final int COLOR_PANEL = 0xF010161D;
    private static final int COLOR_ACCENT = 0xFF66FF88;
    private static final int STATUS_OK = 0x66FF88;
    private static final int STATUS_INFO = 0xFFE066;
    private static final int STATUS_ERROR = 0xFF6666;

    private static final String[] TAB_KEYS = {
            "gui.stationbroadcast.tab.manual",
            "gui.stationbroadcast.tab.auto",
            "gui.stationbroadcast.tab.templates",
            "gui.stationbroadcast.tab.filters"
    };
    private static final int TAB_COUNT = 4;
    private static final int TAB_WIDTH = 92;
    private static final int TAB_GAP = 5;

    private final StationSpeakerMenu menu;
    private final BlockPos pos;
    private SpeakerConfig draft = SpeakerConfig.DEFAULT;
    private boolean draftLoaded;
    private List<String> stations = List.of();
    private boolean railwayAvailable;
    private int activePage;

    private MultiLineEditBox textBox;
    private Button radiusButton;
    private ValueSlider volumeSlider;
    private ValueSlider speedSlider;
    private Button startButton;
    private Button endButton;
    private Button redstoneButton;
    private Button nonOpButton;

    private Button autoEnableButton;
    private Button stationButton;
    private Button autoRadiusButton;
    private ValueSlider startLeadSlider;
    private ValueSlider stopLeadSlider;
    private ValueSlider repeatSlider;
    private ValueSlider autoVolumeSlider;
    private ValueSlider autoSpeedSlider;

    private EditBox startTemplateBox;
    private EditBox stopTemplateBox;
    private EditBox cancelTemplateBox;
    private EditBox arrivalTemplateBox;

    private EditBox lineFilterBox;
    private EditBox trainFilterBox;
    private EditBox platformFilterBox;
    private Button delayButton;
    private Button cancelButton;
    private Button arrivalButton;

    private final Button[] tabButtons = new Button[TAB_COUNT];
    private final int[] tabX = new int[TAB_COUNT];
    private int tabY;
    private final List<List<AbstractWidget>> pageWidgets = List.of(
            new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());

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
            this.stations = snapshot.stations();
            this.railwayAvailable = snapshot.railwayAvailable();
            applySynced(snapshot.config(), snapshot.afterSave());
        }
    }

    @Override
    protected void init() {
        ClientSpeakerConfigStore.removeListener(syncListener);
        for (List<AbstractWidget> list : pageWidgets) {
            list.clear();
        }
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
        ClientSpeakerConfigStore.Snapshot currentSnapshot = ClientSpeakerConfigStore.get(pos);
        if (currentSnapshot != null) {
            this.stations = currentSnapshot.stations();
            this.railwayAvailable = currentSnapshot.railwayAvailable();
        }

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int ct = top + 48;
        int x1 = left + 20;
        int x2 = left + 220;
        int colW = 180;

        // ----- Manual page -----
        this.textBox = new PageMultiLineEditBox(this.font, x1, ct + 2, 380, 54,
                Component.translatable("gui.stationbroadcast.text.placeholder"),
                Component.translatable("gui.stationbroadcast.text.title"));
        this.textBox.setCharacterLimit(SpeakerConfig.MAX_TEXT_LENGTH);
        this.textBox.setValue(this.draft.text());
        this.textBox.setValueListener(value -> this.draft = this.draft.withText(value));
        addPageWidget(0, this.textBox);

        this.radiusButton = Button.builder(radiusLabel(this.draft.radius()), button -> {
            this.draft = this.draft.withRadius(SpeakerConfig.nextRadius(this.draft.radius()));
            button.setMessage(radiusLabel(this.draft.radius()));
        }).bounds(x1, ct + 83, colW, 18).build();
        addPageWidget(0, this.radiusButton);

        this.volumeSlider = new ValueSlider(x1, ct + 116, colW, 18,
                "gui.stationbroadcast.volume.value",
                SpeakerConfig.MIN_VOLUME, SpeakerConfig.MAX_VOLUME, 1.0, this.draft.volume(),
                value -> String.valueOf((int) Math.round(value)),
                value -> this.draft = this.draft.withVolume((int) Math.round(value)));
        addPageWidget(0, this.volumeSlider);

        this.speedSlider = new ValueSlider(x1, ct + 149, colW, 18,
                "gui.stationbroadcast.speed.value",
                SpeakerConfig.MIN_SPEED, SpeakerConfig.MAX_SPEED, 0.05, this.draft.speed(),
                value -> String.format(Locale.ROOT, "%.2f", value),
                value -> this.draft = this.draft.withSpeed(value));
        addPageWidget(0, this.speedSlider);

        this.startButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withPlayStart(!this.draft.playStart());
            this.updateToggleLabels();
        }).bounds(x2, ct + 76, colW, 18).build();
        this.endButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withPlayEnd(!this.draft.playEnd());
            this.updateToggleLabels();
        }).bounds(x2, ct + 98, colW, 18).build();
        this.redstoneButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withRedstoneEnabled(!this.draft.redstoneEnabled());
            this.updateToggleLabels();
        }).bounds(x2, ct + 120, colW, 18).build();
        this.nonOpButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withAllowNonOp(!this.draft.allowNonOp());
            this.updateToggleLabels();
        }).bounds(x2, ct + 142, colW, 18).build();
        addPageWidget(0, this.startButton);
        addPageWidget(0, this.endButton);
        addPageWidget(0, this.redstoneButton);
        addPageWidget(0, this.nonOpButton);

        // ----- Auto page -----
        this.autoEnableButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withAuto(this.draft.auto().withEnabled(!this.draft.auto().enabled()));
            this.updateToggleLabels();
        }).bounds(x1, ct + 4, colW, 18).build();
        this.stationButton = Button.builder(Component.empty(), button -> cycleBoundStation()).bounds(x2, ct + 4, colW, 18).build();
        addPageWidget(1, this.autoEnableButton);
        addPageWidget(1, this.stationButton);

        this.startLeadSlider = new ValueSlider(x1, ct + 30, colW, 18,
                "gui.stationbroadcast.auto.start_lead.value",
                AutoSettings.MIN_START_LEAD_SECONDS, AutoSettings.MAX_START_LEAD_SECONDS, 5.0,
                this.draft.auto().startLeadSeconds(),
                value -> String.valueOf((int) Math.round(value)),
                value -> {
                    AutoSettings updated = this.draft.auto().withStartLeadSeconds((int) Math.round(value));
                    this.draft = this.draft.withAuto(updated);
                    if (this.stopLeadSlider != null) {
                        this.stopLeadSlider.setSliderValue(updated.stopLeadSeconds());
                    }
                });
        this.stopLeadSlider = new ValueSlider(x2, ct + 30, colW, 18,
                "gui.stationbroadcast.auto.stop_lead.value",
                AutoSettings.MIN_STOP_LEAD_SECONDS, AutoSettings.MAX_STOP_LEAD_SECONDS, 5.0,
                this.draft.auto().stopLeadSeconds(),
                value -> String.valueOf((int) Math.round(value)),
                value -> {
                    int requested = (int) Math.round(value);
                    AutoSettings updated = this.draft.auto().withStopLeadSeconds(requested);
                    this.draft = this.draft.withAuto(updated);
                    if (updated.stopLeadSeconds() != requested && this.stopLeadSlider != null) {
                        this.stopLeadSlider.setSliderValue(updated.stopLeadSeconds());
                    }
                });
        addPageWidget(1, this.startLeadSlider);
        addPageWidget(1, this.stopLeadSlider);

        this.repeatSlider = new ValueSlider(x1, ct + 56, colW, 18,
                "gui.stationbroadcast.auto.repeat.value",
                0.0, AutoSettings.MAX_REPEAT_INTERVAL_SECONDS, 5.0,
                this.draft.auto().repeatIntervalSeconds(),
                value -> {
                    int seconds = (int) Math.round(value);
                    if (seconds <= 0) {
                        return Component.translatable("gui.stationbroadcast.auto.repeat.off").getString();
                    }
                    return Component.translatable("gui.stationbroadcast.auto.repeat.seconds", seconds).getString();
                },
                value -> this.draft = this.draft.withAuto(
                        this.draft.auto().withRepeatIntervalSeconds((int) Math.round(value))));
        this.autoRadiusButton = Button.builder(autoRadiusLabel(this.draft.auto().radius()), button -> {
            this.draft = this.draft.withAuto(
                    this.draft.auto().withRadius(SpeakerConfig.nextRadius(this.draft.auto().radius())));
            button.setMessage(autoRadiusLabel(this.draft.auto().radius()));
        }).bounds(x2, ct + 56, colW, 18).build();
        addPageWidget(1, this.repeatSlider);
        addPageWidget(1, this.autoRadiusButton);

        this.autoVolumeSlider = new ValueSlider(x1, ct + 82, colW, 18,
                "gui.stationbroadcast.auto.volume.value",
                SpeakerConfig.MIN_VOLUME, SpeakerConfig.MAX_VOLUME, 1.0, this.draft.auto().volume(),
                value -> String.valueOf((int) Math.round(value)),
                value -> this.draft = this.draft.withAuto(
                        this.draft.auto().withVolume((int) Math.round(value))));
        this.autoSpeedSlider = new ValueSlider(x2, ct + 82, colW, 18,
                "gui.stationbroadcast.auto.speed.value",
                SpeakerConfig.MIN_SPEED, SpeakerConfig.MAX_SPEED, 0.05, this.draft.auto().speed(),
                value -> String.format(Locale.ROOT, "%.2f", value),
                value -> this.draft = this.draft.withAuto(this.draft.auto().withSpeed(value)));
        addPageWidget(1, this.autoVolumeSlider);
        addPageWidget(1, this.autoSpeedSlider);

        // ----- Templates page -----
        this.startTemplateBox = createTemplateBox(x1, ct + 13, 380,
                "gui.stationbroadcast.auto.placeholder.start",
                this.draft.auto().startTemplate(),
                value -> this.draft = this.draft.withAuto(this.draft.auto().withStartTemplate(value)));
        this.stopTemplateBox = createTemplateBox(x1, ct + 47, 380,
                "gui.stationbroadcast.auto.placeholder.stop",
                this.draft.auto().stopTemplate(),
                value -> this.draft = this.draft.withAuto(this.draft.auto().withStopTemplate(value)));
        this.cancelTemplateBox = createTemplateBox(x1, ct + 81, 380,
                "gui.stationbroadcast.auto.placeholder.cancel",
                this.draft.auto().cancelTemplate(),
                value -> this.draft = this.draft.withAuto(this.draft.auto().withCancelTemplate(value)));
        this.arrivalTemplateBox = createTemplateBox(x1, ct + 115, 380,
                "gui.stationbroadcast.auto.placeholder.arrival",
                this.draft.auto().arrivalTemplate(),
                value -> this.draft = this.draft.withAuto(this.draft.auto().withArrivalTemplate(value)));
        addPageWidget(2, this.startTemplateBox);
        addPageWidget(2, this.stopTemplateBox);
        addPageWidget(2, this.cancelTemplateBox);
        addPageWidget(2, this.arrivalTemplateBox);

        // ----- Filters page -----
        this.lineFilterBox = createFilterBox(x1, ct + 13, 380,
                "gui.stationbroadcast.auto.placeholder.line",
                this.draft.auto().lineFilter(),
                value -> this.draft = this.draft.withAuto(this.draft.auto().withLineFilter(value)));
        this.trainFilterBox = createFilterBox(x1, ct + 47, 380,
                "gui.stationbroadcast.auto.placeholder.train",
                this.draft.auto().trainFilter(),
                value -> this.draft = this.draft.withAuto(this.draft.auto().withTrainFilter(value)));
        this.platformFilterBox = createFilterBox(x1, ct + 81, 380,
                "gui.stationbroadcast.auto.placeholder.platform",
                this.draft.auto().platformFilter(),
                value -> this.draft = this.draft.withAuto(this.draft.auto().withPlatformFilter(value)));
        addPageWidget(3, this.lineFilterBox);
        addPageWidget(3, this.trainFilterBox);
        addPageWidget(3, this.platformFilterBox);

        this.delayButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withAuto(this.draft.auto().withAnnounceDelays(!this.draft.auto().announceDelays()));
            this.updateToggleLabels();
        }).bounds(x1, ct + 108, colW, 18).build();
        this.cancelButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withAuto(this.draft.auto().withAnnounceCancelled(!this.draft.auto().announceCancelled()));
            this.updateToggleLabels();
        }).bounds(x2, ct + 108, colW, 18).build();
        this.arrivalButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withAuto(this.draft.auto().withAnnounceArrival(!this.draft.auto().announceArrival()));
            this.updateToggleLabels();
        }).bounds(x1, ct + 130, colW, 18).build();
        addPageWidget(3, this.delayButton);
        addPageWidget(3, this.cancelButton);
        addPageWidget(3, this.arrivalButton);

        // ----- Tabs -----
        this.tabY = top + 22;
        int tabStart = left + 18;
        for (int i = 0; i < TAB_COUNT; i++) {
            final int page = i;
            this.tabX[i] = tabStart + i * (TAB_WIDTH + TAB_GAP);
            this.tabButtons[i] = Button.builder(Component.translatable(TAB_KEYS[i]), button -> switchPage(page))
                    .bounds(this.tabX[i], this.tabY, TAB_WIDTH, 18).build();
            this.addRenderableWidget(this.tabButtons[i]);
        }

        // ----- Bottom buttons -----
        int buttonY = top + 245;
        this.addRenderableWidget(Button.builder(Component.translatable("gui.stationbroadcast.button.save"), button -> this.onSave())
                .bounds(left + 24, buttonY, 116, 18).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.stationbroadcast.button.play"), button -> this.onPlay())
                .bounds(left + 152, buttonY, 116, 18).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.stationbroadcast.button.close"), button -> this.onClose())
                .bounds(left + 280, buttonY, 116, 18).build());

        this.updateToggleLabels();
        this.applyPageVisibility();
        ClientSpeakerConfigStore.addListener(syncListener);
        if (this.activePage == 0 && this.textBox != null) {
            this.setInitialFocus(this.textBox);
        }
    }

    private EditBox createTemplateBox(int x, int y, int width, String placeholderKey, String initialValue,
                                      java.util.function.Consumer<String> responder) {
        EditBox box = new EditBox(this.font, x, y, width, 18, Component.translatable(placeholderKey));
        box.setMaxLength(AutoSettings.MAX_TEMPLATE_LENGTH);
        box.setValue(initialValue);
        box.setResponder(responder);
        return box;
    }

    private EditBox createFilterBox(int x, int y, int width, String placeholderKey, String initialValue,
                                    java.util.function.Consumer<String> responder) {
        EditBox box = new EditBox(this.font, x, y, width, 18, Component.translatable(placeholderKey));
        box.setMaxLength(AutoSettings.MAX_FILTER_LENGTH);
        box.setValue(initialValue);
        box.setResponder(responder);
        return box;
    }

    private void addPageWidget(int page, AbstractWidget widget) {
        this.addRenderableWidget(widget);
        this.pageWidgets.get(page).add(widget);
    }

    private void switchPage(int page) {
        if (page == this.activePage) {
            return;
        }
        this.activePage = Math.max(0, Math.min(TAB_COUNT - 1, page));
        this.setFocused(null);
        this.applyPageVisibility();
    }

    private void applyPageVisibility() {
        for (int i = 0; i < TAB_COUNT; i++) {
            boolean show = i == this.activePage;
            for (AbstractWidget widget : this.pageWidgets.get(i)) {
                widget.visible = show;
                widget.active = show;
            }
        }
    }

    private List<String> stationOptions() {
        List<String> options = new ArrayList<>();
        options.add("");
        for (String station : this.stations) {
            if (station != null && !station.isBlank() && !options.contains(station)) {
                options.add(station);
            }
        }
        String current = this.draft.auto().boundStation();
        if (!current.isBlank() && !options.contains(current)) {
            options.add(current);
        }
        return options;
    }

    private void cycleBoundStation() {
        List<String> options = stationOptions();
        if (options.size() <= 1) {
            if (!this.railwayAvailable) {
                setStatus(Component.translatable("gui.stationbroadcast.auto.no_railway"), STATUS_INFO, 3500L);
            } else {
                setStatus(Component.translatable("gui.stationbroadcast.auto.no_stations"), STATUS_INFO, 3500L);
            }
            return;
        }
        int index = options.indexOf(this.draft.auto().boundStation());
        String next = options.get((index + 1) % options.size());
        this.draft = this.draft.withAuto(this.draft.auto().withBoundStation(next));
        this.updateToggleLabels();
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
        if (this.autoEnableButton != null) {
            this.autoEnableButton.setMessage(toggleLabel("gui.stationbroadcast.auto.enabled", this.draft.auto().enabled()));
        }
        if (this.stationButton != null) {
            String station = this.draft.auto().boundStation();
            String display = station.isBlank()
                    ? Component.translatable("gui.stationbroadcast.auto.station.unbound").getString()
                    : station;
            this.stationButton.setMessage(Component.translatable("gui.stationbroadcast.auto.station.value", display));
        }
        if (this.autoRadiusButton != null) {
            this.autoRadiusButton.setMessage(autoRadiusLabel(this.draft.auto().radius()));
        }
        if (this.delayButton != null) {
            this.delayButton.setMessage(toggleLabel("gui.stationbroadcast.auto.toggle.delay", this.draft.auto().announceDelays()));
        }
        if (this.cancelButton != null) {
            this.cancelButton.setMessage(toggleLabel("gui.stationbroadcast.auto.toggle.cancel", this.draft.auto().announceCancelled()));
        }
        if (this.arrivalButton != null) {
            this.arrivalButton.setMessage(toggleLabel("gui.stationbroadcast.auto.toggle.arrival", this.draft.auto().announceArrival()));
        }
    }

    private void applySynced(SpeakerConfig config, boolean afterSave) {
        if (config == null) {
            return;
        }
        this.draft = config;
        AutoSettings auto = config.auto();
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
        setBoxValue(this.startTemplateBox, auto.startTemplate());
        setBoxValue(this.stopTemplateBox, auto.stopTemplate());
        setBoxValue(this.cancelTemplateBox, auto.cancelTemplate());
        setBoxValue(this.arrivalTemplateBox, auto.arrivalTemplate());
        setBoxValue(this.lineFilterBox, auto.lineFilter());
        setBoxValue(this.trainFilterBox, auto.trainFilter());
        setBoxValue(this.platformFilterBox, auto.platformFilter());
        if (this.startLeadSlider != null) {
            this.startLeadSlider.setSliderValue(auto.startLeadSeconds());
        }
        if (this.stopLeadSlider != null) {
            this.stopLeadSlider.setSliderValue(auto.stopLeadSeconds());
        }
        if (this.repeatSlider != null) {
            this.repeatSlider.setSliderValue(auto.repeatIntervalSeconds());
        }
        if (this.autoVolumeSlider != null) {
            this.autoVolumeSlider.setSliderValue(auto.volume());
        }
        if (this.autoSpeedSlider != null) {
            this.autoSpeedSlider.setSliderValue(auto.speed());
        }
        this.updateToggleLabels();
        if (afterSave) {
            setStatus(Component.translatable("gui.stationbroadcast.status.saved"), STATUS_OK, 2500L);
        }
    }

    private static void setBoxValue(EditBox box, String value) {
        if (box != null && value != null && !box.getValue().equals(value)) {
            box.setValue(value);
        }
    }

    private void onSave() {
        SpeakerConfig config = this.draft;
        if (BroadcastScript.parse(config.text()).isEmpty()) {
            setStatus(Component.translatable("message.stationbroadcast.empty_text"), STATUS_ERROR, 3000L);
            return;
        }
        ClientNetwork.send(SaveSpeakerConfigC2SPayload.ID, buf -> SaveSpeakerConfigC2SPayload.write(buf, new SaveSpeakerConfigC2SPayload(this.pos, config)));
        setStatus(Component.translatable("gui.stationbroadcast.status.saving"), STATUS_INFO, 3000L);
    }

    private void onPlay() {
        SpeakerConfig config = this.draft;
        if (BroadcastScript.parse(config.text()).isEmpty()) {
            setStatus(Component.translatable("message.stationbroadcast.empty_text"), STATUS_ERROR, 3000L);
            return;
        }
        ClientNetwork.send(SaveSpeakerConfigC2SPayload.ID, buf -> SaveSpeakerConfigC2SPayload.write(buf, new SaveSpeakerConfigC2SPayload(this.pos, config)));
        ClientNetwork.send(TriggerSpeakerC2SPayload.ID, buf -> TriggerSpeakerC2SPayload.write(buf, new TriggerSpeakerC2SPayload(this.pos)));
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
    public void renderBackground(GuiGraphics guiGraphics) {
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
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int ct = top + 48;
        int x1 = left + 20;
        int x2 = left + 220;
        guiGraphics.drawCenteredString(this.font, this.title, left + PANEL_WIDTH / 2, top + 7, COLOR_TEXT);
        if (this.activePage >= 0 && this.activePage < TAB_COUNT) {
            int tx = this.tabX[this.activePage];
            guiGraphics.fill(tx, this.tabY + 17, tx + TAB_WIDTH, this.tabY + 19, COLOR_ACCENT);
        }

        switch (this.activePage) {
            case 0 -> {
                guiGraphics.drawCenteredString(this.font, Component.translatable("gui.stationbroadcast.hint"),
                        left + PANEL_WIDTH / 2, ct + 59, COLOR_HINT);
                guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.label.radius"),
                        x1, ct + 72, COLOR_LABEL, false);
                guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.label.volume"),
                        x1, ct + 105, COLOR_LABEL, false);
                guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.label.speed"),
                        x1, ct + 138, COLOR_LABEL, false);
            }
            case 1 -> {
                if (!this.railwayAvailable) {
                    guiGraphics.drawCenteredString(this.font, Component.translatable("gui.stationbroadcast.auto.no_railway"),
                            left + PANEL_WIDTH / 2, ct + 112, STATUS_INFO);
                } else if (this.stations.isEmpty()) {
                    guiGraphics.drawCenteredString(this.font, Component.translatable("gui.stationbroadcast.auto.no_stations"),
                            left + PANEL_WIDTH / 2, ct + 112, STATUS_INFO);
                } else {
                    guiGraphics.drawCenteredString(this.font,
                            Component.translatable("gui.stationbroadcast.auto.stations", this.stations.size()),
                            left + PANEL_WIDTH / 2, ct + 112, COLOR_HINT);
                }
                guiGraphics.drawCenteredString(this.font, Component.translatable("gui.stationbroadcast.auto.hint.repeat"),
                        left + PANEL_WIDTH / 2, ct + 126, COLOR_HINT);
            }
            case 2 -> {
                guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.auto.template.start"),
                        x1, ct + 2, COLOR_LABEL, false);
                guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.auto.template.stop"),
                        x1, ct + 36, COLOR_LABEL, false);
                guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.auto.template.cancel"),
                        x1, ct + 70, COLOR_LABEL, false);
                guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.auto.template.arrival"),
                        x1, ct + 104, COLOR_LABEL, false);
                guiGraphics.drawCenteredString(this.font, Component.translatable("gui.stationbroadcast.auto.tokens"),
                        left + PANEL_WIDTH / 2, ct + 141, COLOR_HINT);
                guiGraphics.drawCenteredString(this.font, Component.translatable("gui.stationbroadcast.auto.template.hint"),
                        left + PANEL_WIDTH / 2, ct + 153, COLOR_HINT);
            }
            case 3 -> {
                guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.auto.filter.line"),
                        x1, ct + 2, COLOR_LABEL, false);
                guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.auto.filter.train"),
                        x1, ct + 36, COLOR_LABEL, false);
                guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.auto.filter.platform"),
                        x1, ct + 70, COLOR_LABEL, false);
                guiGraphics.drawCenteredString(this.font, Component.translatable("gui.stationbroadcast.auto.hint.filters"),
                        left + PANEL_WIDTH / 2, ct + 158, COLOR_HINT);
                guiGraphics.drawCenteredString(this.font, Component.translatable("gui.stationbroadcast.auto.hint.delays"),
                        left + PANEL_WIDTH / 2, ct + 170, COLOR_HINT);
            }
            default -> {
            }
        }

        if (this.statusMessage != null) {
            guiGraphics.drawCenteredString(this.font, this.statusMessage,
                    left + PANEL_WIDTH / 2, top + 231, this.statusColor);
        }
    }

    private static Component radiusLabel(int radius) {
        return Component.translatable("gui.stationbroadcast.radius.value", radius);
    }

    private static Component autoRadiusLabel(int radius) {
        return Component.translatable("gui.stationbroadcast.auto.radius.value", radius);
    }

    private static Component toggleLabel(String labelKey, boolean on) {
        return Component.translatable(labelKey).append(
                Component.translatable(on ? "gui.stationbroadcast.state.on" : "gui.stationbroadcast.state.off")
                        .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY));
    }

    private static final class PageMultiLineEditBox extends MultiLineEditBox {
        PageMultiLineEditBox(Font font, int x, int y, int width, int height,
                             Component placeholder, Component title) {
            super(font, x, y, width, height, placeholder, title);
        }

        // Vanilla MultiLineEditBox checks its text area before visible/active,
        // so a hidden box still swallows clicks meant for other pages' widgets.
        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (!this.visible || !this.active) {
                return false;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
            if (!this.visible || !this.active) {
                return false;
            }
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }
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
