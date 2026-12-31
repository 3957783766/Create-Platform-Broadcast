package com.stationbroadcast.client;

import com.stationbroadcast.block.PlatformDisplayBlockEntity;
import com.stationbroadcast.display.PlatformDisplayConfig;
import com.stationbroadcast.menu.PlatformDisplayMenu;
import com.stationbroadcast.network.SaveDisplayConfigC2SPayload;
import com.stationbroadcast.server.PlatformDisplayManager;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public class PlatformDisplayScreen extends Screen implements MenuAccess<PlatformDisplayMenu> {
    private static final int PANEL_WIDTH = 420;
    private static final int PANEL_HEIGHT = 270;
    private static final int COLOR_TEXT = 0xE8EEF4;
    private static final int COLOR_LABEL = 0xBFD0DE;
    private static final int COLOR_HINT = 0x8FA3B5;
    private static final int COLOR_BORDER = 0xFF5C7084;
    private static final int COLOR_PANEL = 0xF010161D;
    private static final int STATUS_OK = 0x66FF88;
    private static final int STATUS_INFO = 0xFFE066;
    private static final int STATUS_ERROR = 0xFF6666;

    private static final int X1_OFFSET = 18;
    private static final int X2_OFFSET = 215;
    private static final int COL_WIDTH = 187;
    private static final int CONTENT_TOP_OFFSET = 24;

    private final PlatformDisplayMenu menu;
    private final BlockPos pos;
    private PlatformDisplayConfig draft = PlatformDisplayConfig.DEFAULT;
    private boolean draftLoaded;
    private List<String> stations = List.of();
    private boolean railwayAvailable;
    private List<BlockPos> nearbyServers = List.of();
    private int sourceState = PlatformDisplayManager.STATE_OWN;
    private String resolvedStation = "";
    private String resolvedLineFilter = "";
    private String resolvedTrainFilter = "";
    private String resolvedPlatformFilter = "";

    private Button modeButton;
    private Button serverButton;
    private Button stationButton;
    private Button showTrainsButton;
    private Button maxRowsButton;
    private Button nonOpButton;
    private EditBox lineBox;
    private EditBox trainBox;
    private EditBox platformBox;
    private EditBox titleBox;
    private EditBox subtitleBox;
    private EditBox noticeBox;

    private boolean updatingWidgets;
    private Component statusMessage;
    private int statusColor = STATUS_INFO;
    private long statusExpireAt;

    private final BiConsumer<BlockPos, ClientDisplayConfigStore.Snapshot> syncListener = this::onSyncReceived;

    public PlatformDisplayScreen(PlatformDisplayMenu menu, net.minecraft.world.entity.player.Inventory inventory, Component title) {
        super(title);
        this.menu = menu;
        this.pos = menu.getPos();
    }

    @Override
    public PlatformDisplayMenu getMenu() {
        return menu;
    }

    private void onSyncReceived(BlockPos changedPos, ClientDisplayConfigStore.Snapshot snapshot) {
        if (pos.equals(changedPos)) {
            applySynced(snapshot);
        }
    }

    @Override
    protected void init() {
        ClientDisplayConfigStore.removeListener(syncListener);
        ClientDisplayConfigStore.Snapshot snapshot = ClientDisplayConfigStore.get(pos);
        if (!draftLoaded) {
            draftLoaded = true;
            if (snapshot != null) {
                absorb(snapshot, true);
            } else {
                PlatformDisplayConfig fromBlockEntity = readConfigFromClientBlockEntity();
                draft = fromBlockEntity != null ? fromBlockEntity : PlatformDisplayConfig.DEFAULT;
            }
        } else if (snapshot != null) {
            absorb(snapshot, false);
        }
        if (nearbyServers.isEmpty() && draft.linkServer() && !draft.serverPos().equals(BlockPos.ZERO)) {
            nearbyServers = List.of(draft.serverPos());
        }

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int ct = top + CONTENT_TOP_OFFSET;
        int x1 = left + X1_OFFSET;
        int x2 = left + X2_OFFSET;

        // Row 1: data source + broadcast server
        this.modeButton = Button.builder(Component.empty(), button -> this.onToggleMode())
                .bounds(x1, ct + 10, COL_WIDTH, 18).build();
        this.serverButton = Button.builder(Component.empty(), button -> this.onCycleServer())
                .bounds(x2, ct + 10, COL_WIDTH, 18).build();

        // Row 2: station + show trains
        this.stationButton = Button.builder(Component.empty(), button -> this.onCycleStation())
                .bounds(x1, ct + 42, COL_WIDTH, 18).build();
        this.showTrainsButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withShowTrains(!this.draft.showTrains());
            this.updateWidgetLabels();
        }).bounds(x2, ct + 42, COL_WIDTH, 18).build();

        // Row 3: line / train filters
        this.lineBox = new EditBox(this.font, x1, ct + 74, COL_WIDTH, 18,
                Component.translatable("gui.stationbroadcast.display.placeholder.line"));
        this.lineBox.setMaxLength(com.stationbroadcast.config.AutoSettings.MAX_FILTER_LENGTH);
        this.lineBox.setValue(this.draft.lineFilter());
        this.lineBox.setResponder(value -> {
            if (!this.updatingWidgets) {
                this.draft = this.draft.withLineFilter(value);
            }
        });
        this.trainBox = new EditBox(this.font, x2, ct + 74, COL_WIDTH, 18,
                Component.translatable("gui.stationbroadcast.display.placeholder.train"));
        this.trainBox.setMaxLength(com.stationbroadcast.config.AutoSettings.MAX_FILTER_LENGTH);
        this.trainBox.setValue(this.draft.trainFilter());
        this.trainBox.setResponder(value -> {
            if (!this.updatingWidgets) {
                this.draft = this.draft.withTrainFilter(value);
            }
        });

        // Row 4: platform filter + rows + non-op permission
        this.platformBox = new EditBox(this.font, x1, ct + 106, COL_WIDTH, 18,
                Component.translatable("gui.stationbroadcast.display.placeholder.platform"));
        this.platformBox.setMaxLength(com.stationbroadcast.config.AutoSettings.MAX_FILTER_LENGTH);
        this.platformBox.setValue(this.draft.platformFilter());
        this.platformBox.setResponder(value -> {
            if (!this.updatingWidgets) {
                this.draft = this.draft.withPlatformFilter(value);
            }
        });
        this.maxRowsButton = Button.builder(Component.empty(), button -> {
            int next = this.draft.maxRows() >= PlatformDisplayConfig.MAX_ROWS
                    ? PlatformDisplayConfig.MIN_ROWS : this.draft.maxRows() + 1;
            this.draft = this.draft.withMaxRows(next);
            this.updateWidgetLabels();
        }).bounds(x2, ct + 106, 90, 18).build();
        this.nonOpButton = Button.builder(Component.empty(), button -> {
            this.draft = this.draft.withAllowNonOp(!this.draft.allowNonOp());
            this.updateWidgetLabels();
        }).bounds(x2 + 95, ct + 106, 92, 18).build();

        // Row 5: title / subtitle
        this.titleBox = new EditBox(this.font, x1, ct + 138, COL_WIDTH, 18,
                Component.translatable("gui.stationbroadcast.display.placeholder.title"));
        this.titleBox.setMaxLength(PlatformDisplayConfig.MAX_TITLE_LENGTH);
        this.titleBox.setValue(this.draft.title());
        this.titleBox.setResponder(value -> {
            if (!this.updatingWidgets) {
                this.draft = this.draft.withTitle(value);
            }
        });
        this.subtitleBox = new EditBox(this.font, x2, ct + 138, COL_WIDTH, 18,
                Component.translatable("gui.stationbroadcast.display.placeholder.subtitle"));
        this.subtitleBox.setMaxLength(PlatformDisplayConfig.MAX_SUBTITLE_LENGTH);
        this.subtitleBox.setValue(this.draft.subtitle());
        this.subtitleBox.setResponder(value -> {
            if (!this.updatingWidgets) {
                this.draft = this.draft.withSubtitle(value);
            }
        });

        // Row 6: notice
        this.noticeBox = new EditBox(this.font, x1, ct + 170, 384, 18,
                Component.translatable("gui.stationbroadcast.display.placeholder.notice"));
        this.noticeBox.setMaxLength(PlatformDisplayConfig.MAX_NOTICE_LENGTH);
        this.noticeBox.setValue(this.draft.notice());
        this.noticeBox.setResponder(value -> {
            if (!this.updatingWidgets) {
                this.draft = this.draft.withNotice(value);
            }
        });

        addRenderableWidget(this.modeButton);
        addRenderableWidget(this.serverButton);
        addRenderableWidget(this.stationButton);
        addRenderableWidget(this.showTrainsButton);
        addRenderableWidget(this.lineBox);
        addRenderableWidget(this.trainBox);
        addRenderableWidget(this.platformBox);
        addRenderableWidget(this.maxRowsButton);
        addRenderableWidget(this.nonOpButton);
        addRenderableWidget(this.titleBox);
        addRenderableWidget(this.subtitleBox);
        addRenderableWidget(this.noticeBox);

        int buttonY = top + 248;
        addRenderableWidget(Button.builder(Component.translatable("gui.stationbroadcast.button.save"), button -> this.onSave())
                .bounds(left + 24, buttonY, 116, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.stationbroadcast.button.close"), button -> this.onClose())
                .bounds(left + 280, buttonY, 116, 18).build());

        this.updateWidgetLabels();
        ClientDisplayConfigStore.addListener(syncListener);
    }

    private void absorb(ClientDisplayConfigStore.Snapshot snapshot, boolean overwriteDraft) {
        if (overwriteDraft) {
            draft = snapshot.config();
        }
        stations = snapshot.stations();
        railwayAvailable = snapshot.railwayAvailable();
        nearbyServers = snapshot.nearbyServers();
        sourceState = snapshot.sourceState();
        resolvedStation = snapshot.resolvedStation();
        resolvedLineFilter = snapshot.resolvedLineFilter();
        resolvedTrainFilter = snapshot.resolvedTrainFilter();
        resolvedPlatformFilter = snapshot.resolvedPlatformFilter();
    }

    private void applySynced(ClientDisplayConfigStore.Snapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        absorb(snapshot, true);
        boolean previous = this.updatingWidgets;
        this.updatingWidgets = true;
        try {
            if (this.lineBox != null && !this.lineBox.getValue().equals(draft.lineFilter())) {
                this.lineBox.setValue(draft.lineFilter());
            }
            if (this.trainBox != null && !this.trainBox.getValue().equals(draft.trainFilter())) {
                this.trainBox.setValue(draft.trainFilter());
            }
            if (this.platformBox != null && !this.platformBox.getValue().equals(draft.platformFilter())) {
                this.platformBox.setValue(draft.platformFilter());
            }
            if (this.titleBox != null && !this.titleBox.getValue().equals(draft.title())) {
                this.titleBox.setValue(draft.title());
            }
            if (this.subtitleBox != null && !this.subtitleBox.getValue().equals(draft.subtitle())) {
                this.subtitleBox.setValue(draft.subtitle());
            }
            if (this.noticeBox != null && !this.noticeBox.getValue().equals(draft.notice())) {
                this.noticeBox.setValue(draft.notice());
            }
            updateWidgetLabels();
        } finally {
            this.updatingWidgets = previous;
        }
        if (snapshot.afterSave()) {
            setStatus(Component.translatable("gui.stationbroadcast.status.saved"), STATUS_OK, 2500L);
        }
    }

    private PlatformDisplayConfig readConfigFromClientBlockEntity() {
        if (this.minecraft == null || this.minecraft.level == null) {
            return null;
        }
        if (this.minecraft.level.getBlockEntity(this.pos) instanceof PlatformDisplayBlockEntity display) {
            return display.getConfig();
        }
        return null;
    }

    private void onToggleMode() {
        boolean next = !this.draft.linkServer();
        PlatformDisplayConfig updated = this.draft.withLinkServer(next);
        if (next && updated.serverPos().equals(BlockPos.ZERO) && !this.nearbyServers.isEmpty()) {
            updated = updated.withServerPos(this.nearbyServers.get(0));
        }
        this.draft = updated;
        this.updateWidgetLabels();
    }

    private void onCycleServer() {
        List<BlockPos> options = new ArrayList<>();
        options.add(BlockPos.ZERO);
        for (BlockPos serverPos : this.nearbyServers) {
            if (serverPos != null && !options.contains(serverPos)) {
                options.add(serverPos);
            }
        }
        if (!options.contains(this.draft.serverPos())) {
            options.add(this.draft.serverPos());
        }
        int index = options.indexOf(this.draft.serverPos());
        BlockPos next = options.get((index + 1) % options.size());
        PlatformDisplayConfig updated = this.draft.withServerPos(next);
        if (!next.equals(BlockPos.ZERO)) {
            updated = updated.withLinkServer(true);
        }
        this.draft = updated;
        this.updateWidgetLabels();
    }

    private void onCycleStation() {
        List<String> options = new ArrayList<>();
        options.add("");
        for (String station : this.stations) {
            if (station != null && !station.isEmpty() && !options.contains(station)) {
                options.add(station);
            }
        }
        String current = this.draft.boundStation();
        if (!current.isEmpty() && !options.contains(current)) {
            options.add(current);
        }
        int index = options.indexOf(current);
        if (index < 0) {
            index = 0;
        }
        String next = options.get((index + 1) % options.size());
        this.draft = this.draft.withBoundStation(next);
        this.updateWidgetLabels();
    }

    private void updateWidgetLabels() {
        if (this.modeButton != null) {
            this.modeButton.setMessage(Component.translatable(this.draft.linkServer()
                    ? "gui.stationbroadcast.display.source.linked"
                    : "gui.stationbroadcast.display.source.independent"));
        }
        if (this.serverButton != null) {
            BlockPos serverPos = this.draft.serverPos();
            if (serverPos.equals(BlockPos.ZERO)) {
                this.serverButton.setMessage(Component.translatable("gui.stationbroadcast.display.server.none"));
            } else {
                this.serverButton.setMessage(Component.translatable("gui.stationbroadcast.display.server.value",
                        formatCoords(serverPos)));
            }
        }
        if (this.stationButton != null) {
            this.stationButton.setMessage(this.draft.boundStation().isEmpty()
                    ? Component.translatable("gui.stationbroadcast.display.station.unbound")
                    : Component.translatable("gui.stationbroadcast.display.station.value", this.draft.boundStation()));
        }
        if (this.showTrainsButton != null) {
            this.showTrainsButton.setMessage(toggleLabel("gui.stationbroadcast.display.show_trains", this.draft.showTrains()));
        }
        if (this.maxRowsButton != null) {
            this.maxRowsButton.setMessage(Component.translatable("gui.stationbroadcast.display.rows.value", this.draft.maxRows()));
        }
        if (this.nonOpButton != null) {
            this.nonOpButton.setMessage(toggleLabel("gui.stationbroadcast.display.allow_nonop", this.draft.allowNonOp()));
        }
    }

    private Component buildResolvedSummary() {
        Component stationText = this.resolvedStation.isBlank()
                ? Component.translatable("gui.stationbroadcast.display.station.unbound")
                : Component.literal(this.resolvedStation);
        switch (this.sourceState) {
            case PlatformDisplayManager.STATE_LINKED -> {
                Component summary = Component.translatable("gui.stationbroadcast.display.resolved.linked", stationText);
                if (!this.resolvedLineFilter.isBlank() || !this.resolvedTrainFilter.isBlank()
                        || !this.resolvedPlatformFilter.isBlank()) {
                    summary = summary.copy().append(" · ").append(Component.translatable(
                            "gui.stationbroadcast.display.resolved.filters",
                            orNoFilter(this.resolvedLineFilter),
                            orNoFilter(this.resolvedTrainFilter),
                            orNoFilter(this.resolvedPlatformFilter)));
                }
                return summary;
            }
            case PlatformDisplayManager.STATE_LINKED_NO_STATION ->
                    { return Component.translatable("gui.stationbroadcast.display.resolved.linked_no_station"); }
            case PlatformDisplayManager.STATE_SERVER_MISSING ->
                    { return Component.translatable("gui.stationbroadcast.display.resolved.server_missing"); }
            default -> {
                return Component.translatable("gui.stationbroadcast.display.resolved.independent", stationText);
            }
        }
    }

    private String buildHint() {
        if (!this.railwayAvailable) {
            return Component.translatable("gui.stationbroadcast.display.hint.no_railway").getString();
        }
        if (this.draft.showTrains() && this.resolvedStation.isBlank()) {
            return Component.translatable("gui.stationbroadcast.display.hint.no_station").getString();
        }
        if (this.draft.linkServer()) {
            return Component.translatable("gui.stationbroadcast.display.hint.link_server").getString();
        }
        return "";
    }

    private static String orNoFilter(String value) {
        return value == null || value.isBlank()
                ? Component.translatable("gui.stationbroadcast.display.resolved.no_filter").getString()
                : value;
    }

    private void onSave() {
        ClientPlayNetworking.send(new SaveDisplayConfigC2SPayload(this.pos, this.draft));
        setStatus(Component.translatable("gui.stationbroadcast.status.saving"), STATUS_INFO, 3000L);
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
        ClientDisplayConfigStore.removeListener(syncListener);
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
        int ct = top + CONTENT_TOP_OFFSET;
        int x1 = left + X1_OFFSET;
        int x2 = left + X2_OFFSET;
        guiGraphics.drawCenteredString(this.font, this.title, left + PANEL_WIDTH / 2, top + 7, COLOR_TEXT);

        drawLabel(guiGraphics, "gui.stationbroadcast.display.source.label", x1, ct);
        drawLabel(guiGraphics, "gui.stationbroadcast.display.server.label", x2, ct);
        drawLabel(guiGraphics, "gui.stationbroadcast.display.station.label", x1, ct + 32);
        drawLabel(guiGraphics, "gui.stationbroadcast.display.show_trains.label", x2, ct + 32);
        drawLabel(guiGraphics, "gui.stationbroadcast.display.filter.line.label", x1, ct + 64);
        drawLabel(guiGraphics, "gui.stationbroadcast.display.filter.train.label", x2, ct + 64);
        drawLabel(guiGraphics, "gui.stationbroadcast.display.filter.platform.label", x1, ct + 96);
        drawLabel(guiGraphics, "gui.stationbroadcast.display.rows.label", x2, ct + 96);
        drawLabel(guiGraphics, "gui.stationbroadcast.display.permission.label", x2 + 95, ct + 96);
        drawLabel(guiGraphics, "gui.stationbroadcast.display.title.label", x1, ct + 128);
        drawLabel(guiGraphics, "gui.stationbroadcast.display.subtitle.label", x2, ct + 128);
        drawLabel(guiGraphics, "gui.stationbroadcast.display.notice.label", x1, ct + 160);

        String prefix = Component.translatable("gui.stationbroadcast.display.resolved.prefix").getString();
        String summary = prefix + buildResolvedSummary().getString();
        guiGraphics.drawString(this.font, this.font.plainSubstrByWidth(summary, 384), x1, top + 214, COLOR_LABEL, false);
        String hint = buildHint();
        if (!hint.isEmpty()) {
            guiGraphics.drawString(this.font, this.font.plainSubstrByWidth(hint, 384), x1, top + 224, COLOR_HINT, false);
        }
        if (this.statusMessage != null) {
            guiGraphics.drawCenteredString(this.font, this.statusMessage, left + PANEL_WIDTH / 2, top + 234, this.statusColor);
        }
    }

    private void drawLabel(GuiGraphics guiGraphics, String key, int x, int y) {
        guiGraphics.drawString(this.font, Component.translatable(key), x, y, COLOR_LABEL, false);
    }

    private static String formatCoords(BlockPos pos) {
        return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }

    private static Component toggleLabel(String labelKey, boolean on) {
        return Component.translatable(labelKey).append(
                Component.translatable(on ? "gui.stationbroadcast.state.on" : "gui.stationbroadcast.state.off")
                        .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY));
    }
}
