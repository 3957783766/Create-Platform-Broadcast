package com.stationbroadcast.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stationbroadcast.auto.AutoBroadcastText;
import com.stationbroadcast.block.PlatformDisplayBlock;
import com.stationbroadcast.block.PlatformDisplayBlockEntity;
import com.stationbroadcast.display.DisplayRow;
import com.stationbroadcast.display.PlatformDisplayConfig;
import com.stationbroadcast.display.PlatformDisplayData;
import com.stationbroadcast.display.PlatformDisplayLogic;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * Renders a platform display block as one tile of a larger virtual LED screen.
 * Quads are clipped to the tile rectangle; text glyphs are drawn by the tile
 * that owns the glyph's horizontal/vertical center, so adjacent tiles form a
 * seamless multi-block display without scissor hacks.
 */
public class PlatformDisplayRenderer implements BlockEntityRenderer<PlatformDisplayBlockEntity> {
    private static final float TILE_UNITS = 128f;
    private static final float EPS = 0.02f;
    private static final float FILL_Z = 1.0f;
    private static final float ALT_Z = 1.25f;
    private static final float LINE_Z = 1.5f;
    private static final float DOT_Z = 2.0f;
    private static final float TEXT_Z = 4.0f;
    private static final int ROW_LIGHT = 0xF000F0;

    private static final int COLOR_BACKGROUND = 0xFF0A0B0A;
    private static final int COLOR_HEADER_BAND = 0xFF141614;
    private static final int COLOR_COLUMN_BAND = 0xFF101210;
    private static final int COLOR_ROW_PANEL = 0xFF0C0E0C;
    private static final int COLOR_ROW_ALT = 0x14FFFFFF;
    private static final int COLOR_TICKER_BAND = 0xFF0E100E;
    private static final int COLOR_ACCENT = 0xFFD9362B;
    private static final int COLOR_SEPARATOR = 0x30FFFFFF;
    private static final int COLOR_TITLE = 0xFFFFB92E;
    private static final int COLOR_SUBTITLE = 0xFFB9822A;
    private static final int COLOR_COLUMN = 0xFFFF3B30;
    private static final int COLOR_TRAIN = 0xFF3DFF66;
    private static final int COLOR_DESTINATION = 0xFF3DFF66;
    private static final int COLOR_PLATFORM = 0xFF3DFF66;
    private static final int COLOR_TIME = 0xFF3DFF66;
    private static final int COLOR_TICKER = 0xFFFF3B30;
    private static final int COLOR_NOTICE_BODY = 0xFFFF4A3A;
    private static final int COLOR_PLACEHOLDER = 0xFF7E8C7F;
    private static final int COLOR_CLOCK = 0xFFFFA726;
    private static final int DOT_GREEN = 0xFF3DFF66;
    private static final int DOT_YELLOW = 0xFFFFB92E;
    private static final int DOT_CYAN = 0xFFFFB92E;

    private static final float[] COL_X = {0.03f, 0.22f, 0.49f, 0.62f, 0.83f};
    private static final float[] COL_W = {0.19f, 0.27f, 0.13f, 0.21f, 0.16f};
    private static final String[] COLUMN_KEYS = {
            "display.stationbroadcast.col.train",
            "display.stationbroadcast.col.destination",
            "display.stationbroadcast.col.platform",
            "display.stationbroadcast.col.status",
            "display.stationbroadcast.col.time"
    };

    private static final ResourceLocation FILL_TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final RenderType FILL_TYPE = RenderType.textPolygonOffset(FILL_TEXTURE);

    private final Font font;

    public PlatformDisplayRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.getFont();
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public void render(PlatformDisplayBlockEntity display, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Level level = display.getLevel();
        if (level == null) {
            return;
        }
        BlockState state = display.getBlockState();
        Direction facing = state.hasProperty(PlatformDisplayBlock.FACING)
                ? state.getValue(PlatformDisplayBlock.FACING) : Direction.NORTH;
        if (facing.getAxis().isVertical()) {
            facing = Direction.NORTH;
        }
        int width = display.getGroupWidth() > 0 ? display.getGroupWidth() : 1;
        int height = display.getGroupHeight() > 0 ? display.getGroupHeight() : 1;
        int col = display.getCol();
        int row = display.getRow();
        if (col < 0 || col >= width) {
            col = 0;
        }
        if (row < 0 || row >= height) {
            row = 0;
        }
        float screenW = width * TILE_UNITS;
        float screenH = height * TILE_UNITS;
        float tileX0 = col * TILE_UNITS;
        float tileX1 = tileX0 + TILE_UNITS;
        float tileY0 = row * TILE_UNITS;
        float tileY1 = tileY0 + TILE_UNITS;

        Matrix4f base = faceMatrix(poseStack, facing, col, row);
        VertexConsumer quads = bufferSource.getBuffer(FILL_TYPE);
        PlatformDisplayConfig config = display.getConfig();
        PlatformDisplayData data = display.getData();

        fillRect(quads, base, 0f, 0f, screenW, screenH, 0f, COLOR_BACKGROUND,
                tileX0, tileX1, tileY0, tileY1);

        if (data.oversized()) {
            drawCenteredText(quads, base, bufferSource, label("display.stationbroadcast.oversized"),
                    8f, 8f, screenW - 8f, screenH - 8f, tileX0, tileX1, tileY0, tileY1,
                    2.2f, DOT_YELLOW);
            return;
        }

        float margin = 6f;
        float pad = 10f;
        float panelX0 = margin;
        float panelX1 = screenW - margin;
        float headerH = screenH * 0.20f;
        float colH = screenH * 0.10f;
        float tickerH = screenH * 0.12f;
        float headerY0 = margin;
        float headerY1 = headerY0 + headerH;
        float accentH = Math.max(1.5f, screenH * 0.008f);
        float colY0 = headerY1 + accentH;
        float colY1 = colY0 + colH;
        float tickerY1 = screenH - margin;
        float tickerY0 = tickerY1 - tickerH;

        fillRect(quads, base, panelX0, headerY0, panelX1, headerY1, FILL_Z, COLOR_HEADER_BAND,
                tileX0, tileX1, tileY0, tileY1);
        fillRect(quads, base, panelX0, headerY1, panelX1, headerY1 + accentH, LINE_Z, COLOR_ACCENT,
                tileX0, tileX1, tileY0, tileY1);

        renderHeader(quads, base, bufferSource, level, config, data, screenW, screenH,
                panelX0, panelX1, headerY0, headerY1, pad, tileX0, tileX1, tileY0, tileY1);

        String notice = effectiveNotice(data, config);
        if (!config.showTrains()) {
            renderNoticeBody(quads, base, bufferSource, notice, panelX0 + pad, headerY1 + accentH + 2f,
                    panelX1 - pad, screenH - margin, tileX0, tileX1, tileY0, tileY1);
            return;
        }

        fillRect(quads, base, panelX0, colY0, panelX1, colY1, FILL_Z, COLOR_COLUMN_BAND,
                tileX0, tileX1, tileY0, tileY1);
        float innerX0 = panelX0 + 4f;
        float innerX1 = panelX1 - 4f;
        float innerW = Math.max(1f, innerX1 - innerX0);
        float colScale = Math.max(0.35f, Math.min(colH * 0.58f / 8f, 2.4f));
        float colTextY = colY0 + (colH - 8f * colScale) * 0.5f;
        for (int i = 0; i < COLUMN_KEYS.length; i++) {
            String header = label(COLUMN_KEYS[i]);
            drawCellText(quads, base, bufferSource, header, i, innerX0, innerW, colScale,
                    colTextY, COLOR_COLUMN, tileX0, tileX1, tileY0, tileY1);
        }

        float rowsY0 = colY1 + 2f;
        float rowsY1 = tickerY0 - 2f;
        float rowsH = Math.max(1f, rowsY1 - rowsY0);
        fillRect(quads, base, panelX0, rowsY0, panelX1, rowsY1, FILL_Z, COLOR_ROW_PANEL,
                tileX0, tileX1, tileY0, tileY1);
        int slots = Math.max(PlatformDisplayConfig.MIN_ROWS, Math.min(PlatformDisplayConfig.MAX_ROWS, config.maxRows()));
        float rowH = rowsH / slots;
        for (int i = 0; i < slots; i++) {
            float ry0 = rowsY0 + i * rowH;
            float ry1 = ry0 + rowH;
            if ((i & 1) == 0) {
                fillRect(quads, base, panelX0 + 2f, ry0, panelX1 - 2f, ry1, ALT_Z, COLOR_ROW_ALT,
                        tileX0, tileX1, tileY0, tileY1);
            }
            if (i < slots - 1) {
                fillRect(quads, base, panelX0 + 2f, ry1 - 0.5f, panelX1 - 2f, ry1 + 0.5f,
                        LINE_Z, COLOR_SEPARATOR, tileX0, tileX1, tileY0, tileY1);
            }
        }
        float timeWidth = this.font.width("00:00") + 1f;
        float rowScale = Math.min(rowH * 0.46f / 8f, (innerW * 0.15f) / Math.max(1f, timeWidth));
        rowScale = Math.max(0.3f, Math.min(rowScale, 3.2f));
        List<DisplayRow> rows = data.rows();
        if (rows.isEmpty()) {
            String emptyKey = !data.railwayAvailable()
                    ? "display.stationbroadcast.no_railway"
                    : data.stationName().isBlank()
                    ? "display.stationbroadcast.no_station"
                    : "display.stationbroadcast.no_trains";
            drawCenteredText(quads, base, bufferSource, label(emptyKey),
                    innerX0, rowsY0, innerX1, rowsY1, tileX0, tileX1, tileY0, tileY1,
                    1.7f, COLOR_PLACEHOLDER);
        } else {
            int count = Math.min(rows.size(), slots);
            for (int i = 0; i < count; i++) {
                DisplayRow displayRow = rows.get(i);
                float textY = rowsY0 + i * rowH + (rowH - 8f * rowScale) * 0.5f;
                drawCellText(quads, base, bufferSource, displayRow.train(), 0, innerX0, innerW,
                        rowScale, textY, COLOR_TRAIN, tileX0, tileX1, tileY0, tileY1);
                drawCellText(quads, base, bufferSource, displayRow.destination(), 1, innerX0, innerW,
                        rowScale, textY, COLOR_DESTINATION, tileX0, tileX1, tileY0, tileY1);
                drawCellText(quads, base, bufferSource, displayRow.platform(), 2, innerX0, innerW,
                        rowScale, textY, COLOR_PLATFORM, tileX0, tileX1, tileY0, tileY1);
                drawCellText(quads, base, bufferSource, statusText(displayRow), 3, innerX0, innerW,
                        rowScale, textY, PlatformDisplayLogic.statusColor(displayRow.status()),
                        tileX0, tileX1, tileY0, tileY1);
                drawCellText(quads, base, bufferSource, displayRow.time(), 4, innerX0, innerW,
                        rowScale, textY, COLOR_TIME, tileX0, tileX1, tileY0, tileY1);
            }
        }

        fillRect(quads, base, panelX0, tickerY0, panelX1, tickerY1, FILL_Z, COLOR_TICKER_BAND,
                tileX0, tileX1, tileY0, tileY1);
        fillRect(quads, base, panelX0, tickerY0, panelX1, tickerY0 + 0.8f, LINE_Z, COLOR_SEPARATOR,
                tileX0, tileX1, tileY0, tileY1);
        if (!notice.isBlank()) {
            float tickerScale = Math.max(0.45f, Math.min(3f, Math.min(tickerH * 0.5f / 8f, 2.6f)));
            float textW = this.font.width(notice) * tickerScale;
            float areaX0 = innerX0;
            float areaX1 = innerX1;
            float areaW = Math.max(1f, areaX1 - areaX0);
            float textY = tickerY0 + (tickerH - 8f * tickerScale) * 0.5f;
            if (textW <= areaW) {
                float tx = areaX0 + (areaW - textW) * 0.5f;
                drawOwnedText(base, bufferSource, notice, tx, textY, tickerScale, COLOR_TICKER,
                        tileX0, tileX1, tileY0, tileY1);
            } else {
                float now = level.getGameTime() + partialTick;
                float span = areaW + textW + 24f;
                float offset = (now * 0.6f) % Math.max(1f, span);
                float tx = areaX1 + 12f - offset;
                drawOwnedText(base, bufferSource, notice, tx, textY, tickerScale, COLOR_TICKER,
                        tileX0, tileX1, tileY0, tileY1);
            }
        }
    }

    private void renderHeader(VertexConsumer quads, Matrix4f base, MultiBufferSource bufferSource,
                              Level level, PlatformDisplayConfig config, PlatformDisplayData data,
                              float screenW, float screenH, float panelX0, float panelX1,
                              float headerY0, float headerY1, float pad,
                              float tileX0, float tileX1, float tileY0, float tileY1) {
        float headerH = headerY1 - headerY0;
        String title = config.title();
        String subtitle = config.subtitle();
        String clock = AutoBroadcastText.formatClock(level.getDayTime());
        float baseTitleScale = Math.min(headerH * 0.42f / 8f, 4.5f);
        float clockScale = Math.max(0.45f, baseTitleScale * 0.9f);
        float clockW = this.font.width(clock) * clockScale;
        float dotSize = Math.max(4f, 7f * clockScale);
        float clockX = panelX1 - pad - clockW;
        float dotX = clockX - dotSize - 4f;
        float leftX = panelX0 + pad;
        float titleMaxW = Math.max(16f, dotX - 8f - leftX);
        float titleW = this.font.width(title);
        float titleScale = Math.min(baseTitleScale, titleMaxW / Math.max(1f, titleW));
        titleScale = Math.max(0.35f, Math.min(titleScale, 5f));
        float titleTextH = 8f * titleScale;
        float titleY = headerY0 + (headerH - titleTextH) * 0.5f;
        drawOwnedText(base, bufferSource, title, leftX, titleY, titleScale, COLOR_TITLE,
                tileX0, tileX1, tileY0, tileY1);
        float titleEndX = leftX + titleW * titleScale;
        if (!subtitle.isBlank()) {
            float subBase = Math.min(baseTitleScale * 0.78f, titleScale * 0.82f);
            float subX = titleEndX + 8f;
            float availSub = dotX - 8f - subX;
            if (availSub > 16f) {
                float subW = this.font.width(subtitle);
                float subScale = Math.min(subBase, availSub / Math.max(1f, subW));
                if (subScale >= 0.45f) {
                    float subY = headerY0 + (headerH - 8f * subScale) * 0.5f;
                    drawOwnedText(base, bufferSource, subtitle, subX, subY, subScale, COLOR_SUBTITLE,
                            tileX0, tileX1, tileY0, tileY1);
                }
            }
        }
        float clockY = headerY0 + (headerH - 8f * clockScale) * 0.5f;
        drawOwnedText(base, bufferSource, clock, clockX, clockY, clockScale, COLOR_CLOCK,
                tileX0, tileX1, tileY0, tileY1);
        int dotColor;
        if (!config.showTrains()) {
            dotColor = DOT_CYAN;
        } else if (data.railwayAvailable()) {
            dotColor = DOT_GREEN;
        } else {
            dotColor = DOT_YELLOW;
        }
        float dotY = headerY0 + (headerH - dotSize) * 0.5f;
        fillRect(quads, base, dotX, dotY, dotX + dotSize, dotY + dotSize, DOT_Z, dotColor,
                tileX0, tileX1, tileY0, tileY1);
    }

    private void renderNoticeBody(VertexConsumer quads, Matrix4f base, MultiBufferSource bufferSource,
                                  String notice, float areaX0, float areaY0, float areaX1, float areaY1,
                                  float tileX0, float tileX1, float tileY0, float tileY1) {
        if (notice == null || notice.isBlank()) {
            return;
        }
        float areaW = Math.max(1f, areaX1 - areaX0);
        float areaH = Math.max(1f, areaY1 - areaY0);
        float scale = Math.min(2.8f, Math.min(areaH * 0.36f / 8f, 4f));
        scale = Math.max(0.45f, scale);
        int maxPx = Math.max(1, (int) (areaW / scale));
        List<String> lines = wrapText(notice, maxPx, 4);
        if (lines.size() > 1) {
            scale = Math.min(scale, areaH / (lines.size() * 10f));
            scale = Math.max(0.4f, scale);
            maxPx = Math.max(1, (int) (areaW / scale));
            lines = wrapText(notice, maxPx, 4);
        }
        if (lines.isEmpty()) {
            return;
        }
        float lineStep = 10f * scale;
        float totalH = lines.size() * 8f * scale + (lines.size() - 1) * 2f * scale;
        float y = areaY0 + Math.max(0f, (areaH - totalH) * 0.5f);
        for (String line : lines) {
            float lineW = this.font.width(line) * scale;
            float tx = areaX0 + Math.max(0f, (areaW - lineW) * 0.5f);
            drawOwnedText(base, bufferSource, line, tx, y, scale, COLOR_NOTICE_BODY,
                    tileX0, tileX1, tileY0, tileY1);
            y += lineStep;
        }
    }

    private void drawCenteredText(VertexConsumer quads, Matrix4f base, MultiBufferSource bufferSource,
                                  String text, float areaX0, float areaY0, float areaX1, float areaY1,
                                  float tileX0, float tileX1, float tileY0, float tileY1,
                                  float preferredScale, int color) {
        if (text == null || text.isBlank()) {
            return;
        }
        float areaW = Math.max(1f, areaX1 - areaX0);
        float areaH = Math.max(1f, areaY1 - areaY0);
        float w = this.font.width(text);
        float scale = Math.min(preferredScale, areaW / Math.max(1f, w));
        scale = Math.min(scale, areaH / 8f);
        scale = Math.max(0.35f, scale);
        String fitted = fitText(text, Math.max(1, (int) (areaW / scale)));
        float fittedW = this.font.width(fitted) * scale;
        float tx = areaX0 + Math.max(0f, (areaW - fittedW) * 0.5f);
        float ty = areaY0 + Math.max(0f, (areaH - 8f * scale) * 0.5f);
        drawOwnedText(base, bufferSource, fitted, tx, ty, scale, color, tileX0, tileX1, tileY0, tileY1);
    }

    private void drawCellText(VertexConsumer quads, Matrix4f base, MultiBufferSource bufferSource,
                              String text, int column, float innerX0, float innerW, float scale,
                              float textY, int color, float tileX0, float tileX1, float tileY0, float tileY1) {
        float cellX = innerX0 + innerW * COL_X[column] + 1f;
        float cellW = Math.max(1f, innerW * COL_W[column] - 2f);
        int maxPx = Math.max(1, (int) (cellW / Math.max(0.01f, scale)));
        String fitted = fitText(text, maxPx);
        if (!fitted.isEmpty()) {
            drawOwnedText(base, bufferSource, fitted, cellX, textY, scale, color,
                    tileX0, tileX1, tileY0, tileY1);
        }
    }

    private void drawOwnedText(Matrix4f base, MultiBufferSource bufferSource, String text,
                               float vx, float vy, float scale, int color,
                               float tileX0, float tileX1, float tileY0, float tileY1) {
        if (text == null || text.isEmpty()) {
            return;
        }
        float centerY = vy + 4f * scale;
        if (centerY < tileY0 || centerY >= tileY1) {
            return;
        }
        int prefixPx = 0;
        int runPrefix = -1;
        StringBuilder run = null;
        int i = 0;
        while (i < text.length()) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            String glyph = new String(Character.toChars(cp));
            int glyphW = this.font.width(glyph);
            float centerX = vx + (prefixPx + glyphW * 0.5f) * scale;
            boolean owner = centerX >= tileX0 && centerX < tileX1
                    && centerY >= tileY0 && centerY < tileY1;
            if (owner) {
                if (run == null) {
                    run = new StringBuilder();
                    runPrefix = prefixPx;
                }
                run.appendCodePoint(cp);
            } else if (run != null) {
                drawRun(base, bufferSource, run.toString(), vx, vy, scale, runPrefix, color);
                run = null;
            }
            prefixPx += glyphW;
        }
        if (run != null) {
            drawRun(base, bufferSource, run.toString(), vx, vy, scale, runPrefix, color);
        }
    }

    private void drawRun(Matrix4f base, MultiBufferSource bufferSource, String run,
                         float vx, float vy, float scale, int prefixPx, int color) {
        if (run.isEmpty()) {
            return;
        }
        Matrix4f textMatrix = new Matrix4f(base).translate(vx, vy, TEXT_Z).scale(scale, scale, 1f);
        this.font.drawInBatch(run, prefixPx, 0f, color, false, textMatrix,
                bufferSource, Font.DisplayMode.POLYGON_OFFSET, 0, ROW_LIGHT);
    }

    private static Matrix4f faceMatrix(PoseStack poseStack, Direction facing, int col, int row) {
        Direction right = facing.getCounterClockWise();
        float nX = facing.getStepX();
        float nZ = facing.getStepZ();
        float rX = right.getStepX();
        float rZ = right.getStepZ();
        float unit = 1f / TILE_UNITS;
        float p0x = 0.5f + nX * (0.5f + EPS) - rX * 0.5f;
        float p0y = 1.0f;
        float p0z = 0.5f + nZ * (0.5f + EPS) - rZ * 0.5f;
        float tx = p0x - rX * col;
        float ty = p0y + row;
        float tz = p0z - rZ * col;
        Matrix4f face = new Matrix4f().set(
                rX * unit, 0f, rZ * unit, 0f,
                0f, -unit, 0f, 0f,
                nX * unit, 0f, nZ * unit, 0f,
                tx, ty, tz, 1f);
        return new Matrix4f(poseStack.last().pose()).mul(face);
    }

    private static void fillRect(VertexConsumer quads, Matrix4f base, float x0, float y0, float x1, float y1,
                                 float z, int argb, float tileX0, float tileX1, float tileY0, float tileY1) {
        float ix0 = Math.max(x0, tileX0);
        float ix1 = Math.min(x1, tileX1);
        float iy0 = Math.max(y0, tileY0);
        float iy1 = Math.min(y1, tileY1);
        if (ix1 <= ix0 || iy1 <= iy0) {
            return;
        }
        int a = (argb >>> 24) & 255;
        int r = (argb >> 16) & 255;
        int g = (argb >> 8) & 255;
        int b = argb & 255;
        quads.addVertex(base, ix0, iy0, z).setColor(r, g, b, a).setUv(0f, 0f).setLight(ROW_LIGHT);
        quads.addVertex(base, ix0, iy1, z).setColor(r, g, b, a).setUv(0f, 1f).setLight(ROW_LIGHT);
        quads.addVertex(base, ix1, iy1, z).setColor(r, g, b, a).setUv(1f, 1f).setLight(ROW_LIGHT);
        quads.addVertex(base, ix1, iy0, z).setColor(r, g, b, a).setUv(1f, 0f).setLight(ROW_LIGHT);
    }

    private String fitText(String text, int maxPx) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (maxPx <= 0) {
            return "";
        }
        if (this.font.width(text) <= maxPx) {
            return text;
        }
        String ellipsis = "…";
        int ellipsisW = this.font.width(ellipsis);
        if (maxPx <= ellipsisW) {
            return this.font.plainSubstrByWidth(ellipsis, maxPx);
        }
        return this.font.plainSubstrByWidth(text, maxPx - ellipsisW) + ellipsis;
    }

    private List<String> wrapText(String text, int maxPx, int maxLines) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty() || maxLines <= 0) {
            return lines;
        }
        StringBuilder line = new StringBuilder();
        int i = 0;
        boolean truncated = false;
        while (i < text.length()) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            String candidate = line.toString() + new String(Character.toChars(cp));
            if (this.font.width(candidate) > maxPx && line.length() > 0) {
                if (lines.size() == maxLines - 1) {
                    truncated = true;
                    break;
                }
                lines.add(line.toString());
                line.setLength(0);
                if (Character.isWhitespace(cp)) {
                    continue;
                }
            }
            line.appendCodePoint(cp);
        }
        if (truncated) {
            lines.add(fitText(line + "…", maxPx));
        } else if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }

    private static String effectiveNotice(PlatformDisplayData data, PlatformDisplayConfig config) {
        if (data != null && !data.notice().isBlank()) {
            return data.notice();
        }
        return config == null ? "" : config.notice();
    }

    private static String statusText(DisplayRow row) {
        DisplayRow.Status status = row.status();
        if (status == DisplayRow.Status.DELAYED) {
            return Component.translatable(status.translationKey(), row.delayMinutes()).getString();
        }
        return Component.translatable(status.translationKey()).getString();
    }

    private static String label(String key) {
        return Component.translatable(key).getString();
    }
}
