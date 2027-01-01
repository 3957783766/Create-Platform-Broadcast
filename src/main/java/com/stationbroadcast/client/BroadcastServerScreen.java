package com.stationbroadcast.client;

import com.stationbroadcast.block.BroadcastServerBlockEntity;
import com.stationbroadcast.config.BoundSpeaker;
import com.stationbroadcast.config.BroadcastSchedule;
import com.stationbroadcast.config.BroadcastServerConfig;
import com.stationbroadcast.menu.BroadcastServerMenu;
import com.stationbroadcast.network.SaveServerConfigC2SPayload;
import com.stationbroadcast.network.ServerActionC2SPayload;
import com.stationbroadcast.server.BroadcastServerScheduler;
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

public class BroadcastServerScreen extends Screen implements MenuAccess<BroadcastServerMenu> {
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
            "gui.stationbroadcast.server.tab.speakers",
            "gui.stationbroadcast.server.tab.remote",
            "gui.stationbroadcast.server.tab.schedule"
    };
    private static final int TAB_COUNT = 3;
    private static final int TAB_WIDTH = 122;
    private static final int TAB_GAP = 6;

    private final BroadcastServerMenu menu;
    private final BlockPos pos;
    private BroadcastServerConfig draft = BroadcastServerConfig.DEFAULT;
    private boolean draftLoaded;
    private boolean bindingMode;
    private int activePage;
    private int selectedSpeaker;
    private int selectedSchedule;

    private EditBox bindGroupBox;
    private Button bindModeButton;
    private Button scanButton;
    private Button clearButton;
    private Button prevSpeakerButton;
    private Button nextSpeakerButton;
    private Button assignGroupButton;
    private Button nonOpButton;
    private Button unbindSelectedButton;

    private PageMultiLineEditBox remoteTextBox;
    private Button remoteGroupButton;
    private Button triggerBoundButton;
    private Button remoteBroadcastButton;

    private Button schedulePrevButton;
    private Button scheduleNextButton;
    private Button scheduleEnableButton;
    private ValueSlider scheduleTimeSlider;
    private Button scheduleGroupButton;
    private Button scheduleClearButton;
    private EditBox scheduleTextBox;

    private boolean updatingWidgets;

    private final Button[] tabButtons = new Button[TAB_COUNT];
    private final int[] tabX = new int[TAB_COUNT];
    private int tabY;
    private final List<List<AbstractWidget>> pageWidgets = List.of(
            new ArrayList<>(), new ArrayList<>(), new ArrayList<>());

    private Component statusMessage;
    private int statusColor = STATUS_INFO;
    private long statusExpireAt;

    private final BiConsumer<BlockPos, ClientServerConfigStore.Snapshot> syncListener = this::onSyncReceived;

    public BroadcastServerScreen(BroadcastServerMenu menu, net.minecraft.world.entity.player.Inventory inventory, Component title) {
        super(title);
        this.menu = menu;
        this.pos = menu.getPos();
    }

    @Override
    public BroadcastServerMenu getMenu() {
        return menu;
    }

    private void onSyncReceived(BlockPos changedPos, ClientServerConfigStore.Snapshot snapshot) {
        if (pos.equals(changedPos)) {
            applySynced(snapshot.config(), snapshot.afterSave(), snapshot.bindingMode());
        }
    }

    @Override
    protected void init() {
        ClientServerConfigStore.removeListener(syncListener);
        for (List<AbstractWidget> list : pageWidgets) {
            list.clear();
        }
        ClientServerConfigStore.Snapshot snapshot = ClientServerConfigStore.get(pos);
        if (!draftLoaded) {
            draftLoaded = true;
            if (snapshot != null) {
                draft = snapshot.config();
                bindingMode = snapshot.bindingMode();
            } else {
                BroadcastServerConfig fromBlockEntity = readConfigFromClientBlockEntity();
                draft = fromBlockEntity != null ? fromBlockEntity : BroadcastServerConfig.DEFAULT;
            }
        } else if (snapshot != null) {
            bindingMode = snapshot.bindingMode();
        }
        clampSpeakerSelection();
        clampScheduleSelection();

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int ct = top + 48;
        int x1 = left + 20;
        int x2 = left + 220;
        int colW = 180;

        // ----- Speakers / groups page -----
        this.bindGroupBox = new EditBox(this.font, x1, ct + 12, colW, 18,
                Component.translatable("gui.stationbroadcast.server.bind_group.placeholder"));
        this.bindGroupBox.setMaxLength(BroadcastServerConfig.MAX_GROUP_LENGTH);
        this.bindGroupBox.setValue(this.draft.bindGroup());
        this.bindGroupBox.setResponder(value -> {
            if (!this.updatingWidgets) {
                this.draft = this.draft.withBindGroup(value);
            }
        });
        addPageWidget(0, this.bindGroupBox);

        this.bindModeButton = Button.builder(Component.empty(), button -> this.onToggleBind())
                .bounds(x2, ct + 12, colW, 18).build();
        addPageWidget(0, this.bindModeButton);

        this.scanButton = Button.builder(Component.translatable("gui.stationbroadcast.server.scan"), button -> this.onScanBind())
                .bounds(x1, ct + 36, colW, 18).build();
        addPageWidget(0, this.scanButton);

        this.clearButton = Button.builder(Component.translatable("gui.stationbroadcast.server.clear"), button -> this.onClearBindings())
                .bounds(x2, ct + 36, colW, 18).build();
        addPageWidget(0, this.clearButton);

        this.prevSpeakerButton = Button.builder(Component.translatable("gui.stationbroadcast.server.prev"),
                        button -> this.moveSpeakerSelection(-1))
                .bounds(x1, ct + 60, 88, 18).build();
        this.nextSpeakerButton = Button.builder(Component.translatable("gui.stationbroadcast.server.next"),
                        button -> this.moveSpeakerSelection(1))
                .bounds(x1 + 92, ct + 60, 88, 18).build();
        this.assignGroupButton = Button.builder(Component.translatable("gui.stationbroadcast.server.assign_group"),
                        button -> this.onAssignSelectedGroup())
                .bounds(x2, ct + 60, colW, 18).build();
        addPageWidget(0, this.prevSpeakerButton);
        addPageWidget(0, this.nextSpeakerButton);
        addPageWidget(0, this.assignGroupButton);

        this.nonOpButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withAllowNonOp(!this.draft.allowNonOp());
            this.updateWidgetLabels();
        }).bounds(x1, ct + 82, colW, 18).build();
        this.unbindSelectedButton = Button.builder(Component.translatable("gui.stationbroadcast.server.unbind_selected"),
                        button -> this.onUnbindSelected())
                .bounds(x2, ct + 82, colW, 18).build();
        addPageWidget(0, this.nonOpButton);
        addPageWidget(0, this.unbindSelectedButton);

        // ----- Remote page -----
        this.remoteTextBox = new PageMultiLineEditBox(this.font, x1, ct + 2, 380, 78,
                Component.translatable("gui.stationbroadcast.server.remote.placeholder"),
                Component.translatable("gui.stationbroadcast.server.remote.title"));
        this.remoteTextBox.setCharacterLimit(512);
        this.remoteTextBox.setValue(this.draft.remoteText());
        this.remoteTextBox.setValueListener(value -> {
            if (!this.updatingWidgets) {
                this.draft = this.draft.withRemoteText(value);
            }
        });
        addPageWidget(1, this.remoteTextBox);

        this.remoteGroupButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withRemoteGroup(this.nextGroupOption(this.draft.remoteGroup()));
            this.updateWidgetLabels();
        }).bounds(x1, ct + 126, colW, 18).build();
        this.triggerBoundButton = Button.builder(Component.translatable("gui.stationbroadcast.server.remote.trigger_bound"),
                        button -> this.onTriggerBound())
                .bounds(x2, ct + 126, colW, 18).build();
        this.remoteBroadcastButton = Button.builder(Component.translatable("gui.stationbroadcast.server.remote.broadcast"),
                        button -> this.onRemoteBroadcast())
                .bounds(x1, ct + 148, 380, 18).build();
        addPageWidget(1, this.remoteGroupButton);
        addPageWidget(1, this.triggerBoundButton);
        addPageWidget(1, this.remoteBroadcastButton);

        // ----- Schedule page -----
        this.schedulePrevButton = Button.builder(Component.translatable("gui.stationbroadcast.server.prev"),
                        button -> this.moveScheduleSelection(-1))
                .bounds(x1, ct + 4, 88, 18).build();
        this.scheduleNextButton = Button.builder(Component.translatable("gui.stationbroadcast.server.next"),
                        button -> this.moveScheduleSelection(1))
                .bounds(x1 + 92, ct + 4, 88, 18).build();
        this.scheduleEnableButton = Button.builder(Component.empty(), button -> {
            BroadcastSchedule current = currentSchedule();
            this.draft = this.draft.withSchedule(this.selectedSchedule, current.withEnabled(!current.enabled()));
            this.updateWidgetLabels();
        }).bounds(x2, ct + 4, colW, 18).build();
        addPageWidget(2, this.schedulePrevButton);
        addPageWidget(2, this.scheduleNextButton);
        addPageWidget(2, this.scheduleEnableButton);

        this.scheduleTimeSlider = new ValueSlider(x1, ct + 28, 380, 18,
                "gui.stationbroadcast.server.schedule.time.value",
                0.0, 1435.0, 5.0, currentSchedule().minutes(),
                value -> BroadcastServerScheduler.formatMinutes((int) Math.round(value)),
                value -> {
                    if (!this.updatingWidgets) {
                        BroadcastSchedule current = currentSchedule();
                        this.draft = this.draft.withSchedule(this.selectedSchedule,
                                current.withMinutes((int) Math.round(value)));
                    }
                });
        addPageWidget(2, this.scheduleTimeSlider);

        this.scheduleGroupButton = Button.builder(Component.empty(), button -> {
            BroadcastSchedule current = currentSchedule();
            this.draft = this.draft.withSchedule(this.selectedSchedule,
                    current.withGroup(this.nextGroupOption(current.group())));
            this.updateWidgetLabels();
        }).bounds(x1, ct + 52, colW, 18).build();
        this.scheduleClearButton = Button.builder(Component.translatable("gui.stationbroadcast.server.schedule.clear"),
                        button -> this.onClearSchedule())
                .bounds(x2, ct + 52, colW, 18).build();
        addPageWidget(2, this.scheduleGroupButton);
        addPageWidget(2, this.scheduleClearButton);

        this.scheduleTextBox = new EditBox(this.font, x1, ct + 86, 380, 18,
                Component.translatable("gui.stationbroadcast.server.schedule.placeholder"));
        this.scheduleTextBox.setMaxLength(BroadcastSchedule.MAX_TEXT_LENGTH);
        this.scheduleTextBox.setValue(currentSchedule().text());
        this.scheduleTextBox.setResponder(value -> {
            if (!this.updatingWidgets) {
                BroadcastSchedule current = currentSchedule();
                this.draft = this.draft.withSchedule(this.selectedSchedule, current.withText(value));
            }
        });
        addPageWidget(2, this.scheduleTextBox);

        // ----- Tabs -----
        this.tabY = top + 22;
        int tabStart = left + 20;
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
        this.addRenderableWidget(Button.builder(Component.translatable("gui.stationbroadcast.button.close"), button -> this.onClose())
                .bounds(left + 280, buttonY, 116, 18).build());

        this.updateWidgetLabels();
        this.applyPageVisibility();
        ClientServerConfigStore.addListener(syncListener);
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

    private BroadcastServerConfig readConfigFromClientBlockEntity() {
        if (this.minecraft == null || this.minecraft.level == null) {
            return null;
        }
        if (this.minecraft.level.getBlockEntity(this.pos) instanceof BroadcastServerBlockEntity server) {
            return server.getConfig();
        }
        return null;
    }

    private int clampSpeakerSelection() {
        int size = this.draft.speakers().size();
        if (size <= 0) {
            this.selectedSpeaker = 0;
        } else {
            this.selectedSpeaker = Math.floorMod(this.selectedSpeaker, size);
        }
        return this.selectedSpeaker;
    }

    private int clampScheduleSelection() {
        this.selectedSchedule = Math.floorMod(this.selectedSchedule, BroadcastSchedule.COUNT);
        return this.selectedSchedule;
    }

    private BroadcastSchedule currentSchedule() {
        clampScheduleSelection();
        return this.draft.schedules().get(this.selectedSchedule);
    }

    private void moveSpeakerSelection(int delta) {
        int size = this.draft.speakers().size();
        if (size <= 0) {
            this.selectedSpeaker = 0;
            return;
        }
        this.selectedSpeaker = Math.floorMod(this.selectedSpeaker + delta, size);
    }

    private void moveScheduleSelection(int delta) {
        this.selectedSchedule = Math.floorMod(this.selectedSchedule + delta, BroadcastSchedule.COUNT);
        this.updateScheduleWidgets();
    }

    private void onAssignSelectedGroup() {
        if (this.draft.speakers().isEmpty()) {
            setStatus(Component.translatable("gui.stationbroadcast.server.selected.none"), STATUS_INFO, 2500L);
            return;
        }
        clampSpeakerSelection();
        this.draft = this.draft.withSpeakerGroup(this.selectedSpeaker, this.draft.bindGroup());
        setStatus(Component.translatable("gui.stationbroadcast.server.status.group_changed"), STATUS_OK, 2500L);
    }

    private void onUnbindSelected() {
        if (this.draft.speakers().isEmpty()) {
            setStatus(Component.translatable("gui.stationbroadcast.server.selected.none"), STATUS_INFO, 2500L);
            return;
        }
        clampSpeakerSelection();
        this.draft = this.draft.withSpeakerRemovedAt(this.selectedSpeaker);
        clampSpeakerSelection();
        setStatus(Component.translatable("gui.stationbroadcast.server.status.unbound_selected"), STATUS_INFO, 2500L);
    }

    private void onClearBindings() {
        if (this.draft.speakers().isEmpty()) {
            setStatus(Component.translatable("message.stationbroadcast.server_no_speakers"), STATUS_INFO, 2500L);
            return;
        }
        this.draft = this.draft.withSpeakers(List.of());
        this.selectedSpeaker = 0;
        sendSave(Component.translatable("gui.stationbroadcast.server.status.cleared"));
    }

    private void onToggleBind() {
        sendSave(Component.translatable("gui.stationbroadcast.server.status.binding"));
        ClientNetwork.send(ServerActionC2SPayload.ID, buf -> ServerActionC2SPayload.write(buf, new ServerActionC2SPayload(this.pos, ServerActionC2SPayload.Action.TOGGLE_BIND)));
    }

    private void onScanBind() {
        sendSave(Component.translatable("gui.stationbroadcast.server.status.scanning"));
        ClientNetwork.send(ServerActionC2SPayload.ID, buf -> ServerActionC2SPayload.write(buf, new ServerActionC2SPayload(this.pos, ServerActionC2SPayload.Action.SCAN_BIND)));
    }

    private void onRemoteBroadcast() {
        if (BroadcastScript.parse(this.draft.remoteText()).isEmpty()) {
            setStatus(Component.translatable("message.stationbroadcast.empty_text"), STATUS_ERROR, 3000L);
            return;
        }
        sendSave(Component.translatable("gui.stationbroadcast.status.playing"));
        ClientNetwork.send(ServerActionC2SPayload.ID, buf -> ServerActionC2SPayload.write(buf, new ServerActionC2SPayload(this.pos, ServerActionC2SPayload.Action.REMOTE_BROADCAST)));
    }

    private void onTriggerBound() {
        if (this.draft.speakers().isEmpty()) {
            setStatus(Component.translatable("message.stationbroadcast.server_no_speakers"), STATUS_INFO, 2500L);
            return;
        }
        sendSave(Component.translatable("gui.stationbroadcast.status.playing"));
        ClientNetwork.send(ServerActionC2SPayload.ID, buf -> ServerActionC2SPayload.write(buf, new ServerActionC2SPayload(this.pos, ServerActionC2SPayload.Action.TRIGGER_BOUND)));
    }

    private void onClearSchedule() {
        BroadcastSchedule current = currentSchedule();
        this.draft = this.draft.withSchedule(this.selectedSchedule,
                current.withText("").withGroup("").withEnabled(false));
        this.updateScheduleWidgets();
        setStatus(Component.translatable("gui.stationbroadcast.server.status.schedule_cleared"), STATUS_INFO, 2500L);
    }

    private List<String> groupOptions(String current) {
        List<String> options = new ArrayList<>();
        options.add("");
        for (String group : this.draft.distinctGroups()) {
            if (!containsIgnoreCase(options, group)) {
                options.add(group);
            }
        }
        if (current != null && !current.isBlank() && !containsIgnoreCase(options, current)) {
            options.add(current);
        }
        return options;
    }

    private static boolean containsIgnoreCase(List<String> values, String target) {
        if (target == null) {
            return false;
        }
        for (String value : values) {
            if (value.equalsIgnoreCase(target)) {
                return true;
            }
        }
        return false;
    }

    private String nextGroupOption(String current) {
        List<String> options = groupOptions(current);
        String safeCurrent = current == null ? "" : current;
        int index = -1;
        for (int i = 0; i < options.size(); i++) {
            if (options.get(i).equalsIgnoreCase(safeCurrent)) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            return options.get(0);
        }
        return options.get((index + 1) % options.size());
    }

    private String groupDisplay(String group) {
        if (group == null || group.isBlank()) {
            return Component.translatable("gui.stationbroadcast.server.group.all").getString();
        }
        return group;
    }

    private void updateScheduleWidgets() {
        if (this.scheduleTextBox == null || this.scheduleTimeSlider == null) {
            return;
        }
        boolean previous = this.updatingWidgets;
        this.updatingWidgets = true;
        try {
            BroadcastSchedule current = currentSchedule();
            if (!this.scheduleTextBox.getValue().equals(current.text())) {
                this.scheduleTextBox.setValue(current.text());
            }
            this.scheduleTimeSlider.setSliderValue(current.minutes());
            this.updateWidgetLabels();
        } finally {
            this.updatingWidgets = previous;
        }
    }

    private void updateWidgetLabels() {
        if (this.bindModeButton != null) {
            this.bindModeButton.setMessage(toggleLabel("gui.stationbroadcast.server.bind_mode", this.bindingMode));
        }
        if (this.nonOpButton != null) {
            this.nonOpButton.setMessage(toggleLabel("gui.stationbroadcast.server.allow_nonop", this.draft.allowNonOp()));
        }
        if (this.remoteGroupButton != null) {
            this.remoteGroupButton.setMessage(Component.translatable("gui.stationbroadcast.server.target.value",
                    groupDisplay(this.draft.remoteGroup())));
        }
        if (this.scheduleEnableButton != null) {
            this.scheduleEnableButton.setMessage(toggleLabel("gui.stationbroadcast.server.schedule.enabled",
                    currentSchedule().enabled()));
        }
        if (this.scheduleGroupButton != null) {
            this.scheduleGroupButton.setMessage(Component.translatable("gui.stationbroadcast.server.target.value",
                    groupDisplay(currentSchedule().group())));
        }
    }

    private void applySynced(BroadcastServerConfig config, boolean afterSave, boolean bindingMode) {
        if (config == null) {
            return;
        }
        this.draft = config;
        this.bindingMode = bindingMode;
        boolean previous = this.updatingWidgets;
        this.updatingWidgets = true;
        try {
            if (this.bindGroupBox != null && !this.bindGroupBox.getValue().equals(config.bindGroup())) {
                this.bindGroupBox.setValue(config.bindGroup());
            }
            if (this.remoteTextBox != null && !this.remoteTextBox.getValue().equals(config.remoteText())) {
                this.remoteTextBox.setValue(config.remoteText());
            }
            clampSpeakerSelection();
            clampScheduleSelection();
            updateScheduleWidgets();
            updateWidgetLabels();
        } finally {
            this.updatingWidgets = previous;
        }
        if (afterSave) {
            setStatus(Component.translatable("gui.stationbroadcast.status.saved"), STATUS_OK, 2500L);
        }
    }

    private void onSave() {
        sendSave(null);
    }

    private void sendSave(Component status) {
        ClientNetwork.send(SaveServerConfigC2SPayload.ID, buf -> SaveServerConfigC2SPayload.write(buf, new SaveServerConfigC2SPayload(this.pos, this.draft)));
        setStatus(status != null ? status : Component.translatable("gui.stationbroadcast.status.saving"), STATUS_INFO, 3000L);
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
        ClientServerConfigStore.removeListener(syncListener);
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
        int colW = 180;
        guiGraphics.drawCenteredString(this.font, this.title, left + PANEL_WIDTH / 2, top + 7, COLOR_TEXT);
        if (this.activePage >= 0 && this.activePage < TAB_COUNT) {
            int tx = this.tabX[this.activePage];
            guiGraphics.fill(tx, this.tabY + 17, tx + TAB_WIDTH, this.tabY + 19, COLOR_ACCENT);
        }

        switch (this.activePage) {
            case 0 -> renderSpeakersPage(guiGraphics, ct, x1, x2, colW);
            case 1 -> renderRemotePage(guiGraphics, ct, x1, x2, colW);
            case 2 -> renderSchedulePage(guiGraphics, ct, x1, x2, colW);
            default -> {
            }
        }

        if (this.statusMessage != null) {
            guiGraphics.drawCenteredString(this.font, this.statusMessage,
                    left + PANEL_WIDTH / 2, top + 231, this.statusColor);
        }
    }

    private void renderSpeakersPage(GuiGraphics guiGraphics, int ct, int x1, int x2, int colW) {
        guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.server.bind_group.label"),
                x1, ct + 1, COLOR_LABEL, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.server.bind_mode.label"),
                x2, ct + 1, COLOR_LABEL, false);
        List<BoundSpeaker> speakers = this.draft.speakers();
        int groups = this.draft.distinctGroups().size();
        guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.server.bound.header", speakers.size(), groups),
                x1, ct + 118, COLOR_LABEL, false);
        if (speakers.isEmpty()) {
            guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.server.selected.none"),
                    x1, ct + 104, COLOR_HINT, false);
            drawWrapped(guiGraphics, Component.translatable("gui.stationbroadcast.server.bound.empty"),
                    x1, ct + 130, 380, COLOR_HINT, 9, 5);
            return;
        }
        int index = clampSpeakerSelection();
        BoundSpeaker selected = speakers.get(index);
        String selectedLine = Component.translatable("gui.stationbroadcast.server.selected",
                index + 1, speakers.size(), selected.group(), formatCoords(selected.pos()),
                selected.dimension().getPath()).getString();
        guiGraphics.drawString(this.font, this.font.plainSubstrByWidth(selectedLine, 380),
                x1, ct + 104, COLOR_LABEL, false);
        int visible = 5;
        int start = Math.max(0, Math.min(index - visible / 2, Math.max(0, speakers.size() - visible)));
        for (int row = 0; row < visible; row++) {
            int i = start + row;
            if (i >= speakers.size()) {
                break;
            }
            BoundSpeaker speaker = speakers.get(i);
            String prefix = i == index ? "> " : "  ";
            String line = prefix + Component.translatable("gui.stationbroadcast.server.bound.line",
                    i + 1, speaker.group(), formatCoords(speaker.pos()), speaker.dimension().getPath()).getString();
            guiGraphics.drawString(this.font, this.font.plainSubstrByWidth(line, 380),
                    x1, ct + 130 + row * 10, i == index ? STATUS_OK : COLOR_LABEL, false);
        }
    }

    private void renderRemotePage(GuiGraphics guiGraphics, int ct, int x1, int x2, int colW) {
        drawWrapped(guiGraphics, Component.translatable("gui.stationbroadcast.server.remote.hint1"),
                x1, ct + 84, 380, COLOR_HINT, 9, 2);
        drawWrapped(guiGraphics, Component.translatable("gui.stationbroadcast.server.remote.hint2"),
                x1, ct + 103, 380, COLOR_HINT, 9, 2);
        String summary = Component.translatable("gui.stationbroadcast.server.remote.summary",
                this.draft.speakers().size(), groupDisplay(this.draft.remoteGroup())).getString();
        guiGraphics.drawString(this.font, this.font.plainSubstrByWidth(summary, 380),
                x1, ct + 170, COLOR_LABEL, false);
    }

    private void renderSchedulePage(GuiGraphics guiGraphics, int ct, int x1, int x2, int colW) {
        guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.server.schedule.text.label"),
                x1, ct + 75, COLOR_LABEL, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.server.schedule.hint1"),
                x1, ct + 109, COLOR_HINT, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.stationbroadcast.server.schedule.hint2"),
                x1, ct + 119, COLOR_HINT, false);
        List<BroadcastSchedule> schedules = this.draft.schedules();
        String on = Component.translatable("gui.stationbroadcast.state.on").getString();
        String off = Component.translatable("gui.stationbroadcast.state.off").getString();
        for (int i = 0; i < BroadcastSchedule.COUNT && i < schedules.size(); i++) {
            BroadcastSchedule schedule = schedules.get(i);
            int column = i / 4;
            int row = i % 4;
            String prefix = i == this.selectedSchedule ? "> " : "  ";
            String line = prefix + (i + 1) + " [" + (schedule.enabled() ? on : off) + "] "
                    + BroadcastServerScheduler.formatMinutes(schedule.minutes()) + " " + groupDisplay(schedule.group());
            int color = i == this.selectedSchedule ? STATUS_OK : (schedule.enabled() ? COLOR_LABEL : COLOR_HINT);
            guiGraphics.drawString(this.font, this.font.plainSubstrByWidth(line, colW - 4),
                    column == 0 ? x1 : x2, ct + 136 + row * 10, color, false);
        }
    }

    private void drawWrapped(GuiGraphics guiGraphics, Component component, int x, int y,
                             int maxWidth, int color, int lineHeight, int maxLines) {
        String text = component.getString();
        StringBuilder line = new StringBuilder();
        int drawn = 0;
        int currentY = y;
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            String candidate = line + new String(Character.toChars(cp));
            if (this.font.width(candidate) > maxWidth && line.length() > 0) {
                guiGraphics.drawString(this.font, line.toString(), x, currentY, color, false);
                drawn++;
                currentY += lineHeight;
                line.setLength(0);
                if (drawn >= maxLines) {
                    return;
                }
                if (Character.isWhitespace(cp)) {
                    continue;
                }
            }
            line.appendCodePoint(cp);
        }
        if (line.length() > 0 && drawn < maxLines) {
            guiGraphics.drawString(this.font, line.toString(), x, currentY, color, false);
        }
    }

    private static String formatCoords(BlockPos pos) {
        return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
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
