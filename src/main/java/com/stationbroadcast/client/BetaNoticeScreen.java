package com.stationbroadcast.client;

import com.stationbroadcast.StationBroadcastMod;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.fabricmc.loader.api.FabricLoader;

public class BetaNoticeScreen extends Screen {
    public static final String CHANGELOG_URL = "https://modrinth.com/mod/create-platform-broadcast/versions";
    public static final String ISSUES_URL = "https://github.com/3957783766/Create-Platform-Broadcast/issues";
    private static final String FALLBACK_VERSION = "1.0.6-beta-2";
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(
            StationBroadcastMod.MOD_ID, "textures/gui/beta_icon.png");

    private static final int PAD = 14;
    private static final int MAX_PANEL_WIDTH = 440;
    private static final int ICON_SIZE = 20;
    private static final int BADGE_HEIGHT = 16;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_GAP = 8;

    private static final int COLOR_PANEL = 0xF0131C2B;
    private static final int COLOR_BORDER = 0xFFFFA53D;
    private static final int COLOR_TITLE = 0xFFFFFFFF;
    private static final int BADGE_BG = 0xFFFF9A3C;
    private static final int BADGE_BORDER = 0xFFFFC97A;
    private static final int BADGE_TEXT = 0xFF2B1700;
    private static final int WARN_BG = 0xFF2C161B;
    private static final int WARN_BORDER = 0xFFE5484D;
    private static final int WARN_TITLE = 0xFFFF7A6B;
    private static final int COLOR_BODY = 0xFFD8E0EA;
    private static final int COLOR_FOCUS = 0xFFFFC857;
    private static final int COLOR_SITE = 0xFF8FD8FF;

    private final Screen parent;
    private final String version;
    private final Component badgeText;
    private Component warnTitle;
    private List<FormattedCharSequence> warnBodyLines = List.of();
    private List<FormattedCharSequence> focusLines = List.of();
    private List<FormattedCharSequence> siteLines = List.of();

    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int contentX;
    private int contentW;
    private int headerY;
    private int badgeY;
    private int badgeWidth;
    private int warnY;
    private int warnH;
    private int focusY;
    private int siteY;

    public BetaNoticeScreen(Screen parent, String version) {
        super(Component.translatable("gui.stationbroadcast.beta.title"));
        this.parent = parent;
        this.version = version == null || version.isBlank() ? FALLBACK_VERSION : version;
        this.badgeText = Component.translatable("gui.stationbroadcast.beta.badge", this.version);
    }

    public static String currentVersion() {
        return FabricLoader.getInstance().getModContainer(StationBroadcastMod.MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse(FALLBACK_VERSION);
    }

    public static boolean isBetaVersion(String version) {
        if (version == null) {
            return false;
        }
        String lower = version.toLowerCase(Locale.ROOT);
        return lower.contains("beta") || lower.contains("alpha") || lower.contains("snapshot");
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(this.width - 16, MAX_PANEL_WIDTH);
        if (panelWidth < 160) {
            panelWidth = Math.max(160, this.width);
        }
        int x = (this.width - panelWidth) / 2;
        int innerX = x + PAD;
        int innerW = panelWidth - PAD * 2;

        this.warnTitle = Component.translatable(
                "gui.stationbroadcast.beta.warning.title", this.version).withStyle(ChatFormatting.BOLD);
        this.warnBodyLines = this.font.split(Component.translatable("gui.stationbroadcast.beta.warning.body"), innerW - 16);
        this.focusLines = this.font.split(Component.translatable("gui.stationbroadcast.beta.focus"), innerW);
        this.siteLines = this.font.split(Component.translatable("gui.stationbroadcast.beta.site"), innerW);

        int headerYRel = PAD;
        int badgeYRel = headerYRel + ICON_SIZE + 8;
        int warnYRel = badgeYRel + BADGE_HEIGHT + 8;
        int warnHeight = 8 + 9 + 4 + this.warnBodyLines.size() * 9 + 8;
        int focusYRel = warnYRel + warnHeight + 9;
        int focusHeight = this.focusLines.size() * 9;
        int siteYRel = focusYRel + focusHeight + 5;
        int siteHeight = this.siteLines.size() * 9;
        int row1YRel = siteYRel + siteHeight + 10;
        int row2YRel = row1YRel + BUTTON_HEIGHT + 6;
        int panelHeight = row2YRel + BUTTON_HEIGHT + PAD;

        this.panelX = x;
        this.panelW = panelWidth;
        this.panelH = panelHeight;
        this.panelY = Math.max(4, Math.min((this.height - panelHeight) / 2, this.height - panelHeight - 4));
        this.contentX = innerX;
        this.contentW = innerW;
        this.headerY = this.panelY + headerYRel;
        this.badgeY = this.panelY + badgeYRel;
        this.badgeWidth = this.font.width(this.badgeText) + 16;
        this.warnY = this.panelY + warnYRel;
        this.warnH = warnHeight;
        this.focusY = this.panelY + focusYRel;
        this.siteY = this.panelY + siteYRel;

        int halfW = (innerW - BUTTON_GAP) / 2;
        this.addRenderableWidget(new ColoredButton(innerX, this.panelY + row1YRel, halfW, BUTTON_HEIGHT,
                Component.translatable("gui.stationbroadcast.beta.button.changelog"),
                0xFFD97A1F, 0xFFF0932F, 0xFFFFC46B,
                button -> openUri(CHANGELOG_URL)));
        this.addRenderableWidget(new ColoredButton(innerX + halfW + BUTTON_GAP, this.panelY + row1YRel,
                halfW, BUTTON_HEIGHT, Component.translatable("gui.stationbroadcast.beta.button.github"),
                0xFF1487A8, 0xFF1FA3C9, 0xFF6FD6F2,
                button -> openUri(ISSUES_URL)));
        this.addRenderableWidget(new ColoredButton(innerX, this.panelY + row2YRel, innerW, BUTTON_HEIGHT,
                Component.translatable("gui.stationbroadcast.beta.button.dismiss"),
                0xFF2E9E4F, 0xFF3BB862, 0xFF7FE39A,
                button -> this.onClose()));
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics, mouseX, mouseY, partialTick);
        int x1 = this.panelX + this.panelW;
        int y1 = this.panelY + this.panelH;
        guiGraphics.fill(this.panelX - 2, this.panelY - 2, x1 + 2, y1 + 2, COLOR_BORDER);
        guiGraphics.fill(this.panelX, this.panelY, x1, y1, COLOR_PANEL);

        guiGraphics.blit(ICON, this.contentX, this.headerY, ICON_SIZE, ICON_SIZE, 0.0F, 0.0F, 64, 64, 64, 64);
        guiGraphics.drawString(this.font, this.title, this.contentX + ICON_SIZE + 8,
                this.headerY + (ICON_SIZE - 8) / 2, COLOR_TITLE, true);

        int bx = this.contentX;
        int by = this.badgeY;
        guiGraphics.fill(bx - 1, by - 1, bx + this.badgeWidth + 1, by + BADGE_HEIGHT + 1, BADGE_BORDER);
        guiGraphics.fill(bx, by, bx + this.badgeWidth, by + BADGE_HEIGHT, BADGE_BG);
        guiGraphics.drawCenteredString(this.font, this.badgeText, bx + this.badgeWidth / 2,
                by + (BADGE_HEIGHT - 8) / 2, BADGE_TEXT);

        int wx0 = this.contentX;
        int wy0 = this.warnY;
        int wx1 = wx0 + this.contentW;
        int wy1 = wy0 + this.warnH;
        guiGraphics.fill(wx0 - 1, wy0 - 1, wx1 + 1, wy1 + 1, WARN_BORDER);
        guiGraphics.fill(wx0, wy0, wx1, wy1, WARN_BG);
        int ty = wy0 + 8;
        guiGraphics.drawString(this.font, this.warnTitle, wx0 + 8, ty, WARN_TITLE, true);
        ty += 9 + 4;
        for (FormattedCharSequence line : this.warnBodyLines) {
            guiGraphics.drawString(this.font, line, wx0 + 8, ty, COLOR_BODY, false);
            ty += 9;
        }

        int fy = this.focusY;
        for (FormattedCharSequence line : this.focusLines) {
            guiGraphics.drawString(this.font, line, this.contentX, fy, COLOR_FOCUS, false);
            fy += 9;
        }
        int sy = this.siteY;
        for (FormattedCharSequence line : this.siteLines) {
            guiGraphics.drawString(this.font, line, this.contentX, sy, COLOR_SITE, false);
            sy += 9;
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    private static void openUri(String url) {
        try {
            Util.getPlatform().openUri(URI.create(url));
        } catch (Exception e) {
            StationBroadcastMod.LOGGER.warn("Failed to open URI {}", url, e);
        }
    }

    private static final class ColoredButton extends Button {
        private final int baseColor;
        private final int hoverColor;
        private final int borderColor;

        private ColoredButton(int x, int y, int width, int height, Component message,
                              int baseColor, int hoverColor, int borderColor, OnPress onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
            this.baseColor = baseColor;
            this.hoverColor = hoverColor;
            this.borderColor = borderColor;
        }

        @Override
        protected void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            int x = this.getX();
            int y = this.getY();
            int w = this.getWidth();
            int h = this.getHeight();
            guiGraphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, this.borderColor);
            guiGraphics.fill(x, y, x + w, y + h, this.isHoveredOrFocused() ? this.hoverColor : this.baseColor);
            guiGraphics.drawCenteredString(Minecraft.getInstance().font, this.getMessage(),
                    x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        }
    }
}
