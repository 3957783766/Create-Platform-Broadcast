package com.stationbroadcast.text;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses broadcast text containing pause tags such as {@code [s:2]} or {@code [s:0.5]}.
 */
public final class BroadcastScript {
    public static final int MAX_SINGLE_PAUSE_MILLIS = 30_000;
    public static final int MAX_TOTAL_PAUSE_MILLIS = 120_000;

    private static final Pattern PAUSE_TAG = Pattern.compile("\\[\\s*[sS]\\s*[:：]\\s*(\\d+(?:\\.\\d+)?)\\s*\\]");
    private static final BroadcastScript EMPTY = new BroadcastScript(List.of(), "", 0, 0);

    public record Segment(String text, int pauseMillis) {
        public Segment {
            text = text == null ? "" : text;
            pauseMillis = Math.max(0, pauseMillis);
        }
    }

    private final List<Segment> segments;
    private final String plainText;
    private final int totalPauseMillis;
    private final int totalChars;

    private BroadcastScript(List<Segment> segments, String plainText, int totalPauseMillis, int totalChars) {
        this.segments = List.copyOf(segments);
        this.plainText = plainText;
        this.totalPauseMillis = totalPauseMillis;
        this.totalChars = totalChars;
    }

    public static BroadcastScript parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return EMPTY;
        }
        Matcher matcher = PAUSE_TAG.matcher(raw);
        List<Segment> parsed = new ArrayList<>();
        int last = 0;
        int totalPause = 0;
        while (matcher.find()) {
            String chunk = cleanChunk(raw.substring(last, matcher.start()));
            int pause = parsePauseMillis(matcher.group(1));
            int remaining = MAX_TOTAL_PAUSE_MILLIS - totalPause;
            pause = Math.max(0, Math.min(pause, remaining));
            totalPause += pause;
            if (!chunk.isEmpty() || pause > 0) {
                parsed.add(new Segment(chunk, pause));
            }
            last = matcher.end();
        }
        String tail = cleanChunk(raw.substring(last));
        if (!tail.isEmpty()) {
            parsed.add(new Segment(tail, 0));
        }
        if (parsed.isEmpty()) {
            return EMPTY;
        }
        StringBuilder plain = new StringBuilder();
        int chars = 0;
        for (Segment segment : parsed) {
            chars += segment.text().length();
            if (!segment.text().isBlank()) {
                if (!plain.isEmpty()) {
                    plain.append(' ');
                }
                plain.append(segment.text());
            }
        }
        return new BroadcastScript(parsed, plain.toString().trim(), totalPause, chars);
    }

    private static String cleanChunk(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String normalized = raw.replace("\r\n", "\n").replace('\r', '\n').replace('\t', ' ').replace('\u3000', ' ');
        StringBuilder sb = new StringBuilder(normalized.length());
        boolean lastSpace = false;
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (c == '\n') {
                while (sb.length() > 0 && sb.charAt(sb.length() - 1) == ' ') {
                    sb.setLength(sb.length() - 1);
                }
                if (sb.length() > 0) {
                    char prev = sb.charAt(sb.length() - 1);
                    if ("，,。.！!？?；;：:、".indexOf(prev) < 0) {
                        sb.append('，');
                    }
                }
                lastSpace = false;
            } else if (c == ' ') {
                if (!lastSpace && sb.length() > 0) {
                    sb.append(' ');
                    lastSpace = true;
                }
            } else {
                sb.append(c);
                lastSpace = false;
            }
        }
        return sb.toString().trim();
    }

    private static int parsePauseMillis(String number) {
        try {
            double seconds = Double.parseDouble(number);
            if (!Double.isFinite(seconds) || seconds <= 0.0) {
                return 0;
            }
            double millis = Math.min(seconds * 1000.0, MAX_SINGLE_PAUSE_MILLIS);
            return (int) Math.round(millis);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public List<Segment> segments() {
        return segments;
    }

    public String plainText() {
        return plainText;
    }

    public int totalPauseMillis() {
        return totalPauseMillis;
    }

    public int totalChars() {
        return totalChars;
    }

    public boolean isEmpty() {
        return plainText.isBlank();
    }
}
