package com.stationbroadcast.audio;

import com.stationbroadcast.text.BroadcastScript;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Windows speech synthesis through PowerShell + System.Speech (SAPI).
 * Prefers the "Microsoft Huihui Desktop" Chinese voice, then any Chinese voice,
 * then the system default voice. Never throws.
 */
public final class TtsSpeaker {
    private static final String[] PREFERRED_VOICES = {
            "Microsoft Huihui Desktop", "Microsoft Huihui", "Microsoft Yaoyao",
            "Microsoft Kangkang", "Microsoft Tracy", "Microsoft Danny"
    };

    public record Result(boolean success, String detail) {
    }

    private TtsSpeaker() {
    }

    public static boolean isWindows() {
        String osName = System.getProperty("os.name", "");
        return osName.toLowerCase(Locale.ROOT).contains("win");
    }

    public static int clampVolume(int volume) {
        return Math.max(0, Math.min(100, volume));
    }

    /**
     * Maps the UI speed (0.5 - 2.0) to the SAPI rate range (-10 - +10).
     */
    public static int rateForSpeed(double speed) {
        double clamped = Double.isFinite(speed) ? Math.max(0.5, Math.min(2.0, speed)) : 1.0;
        double rawRate = clamped <= 1.0 ? (clamped - 1.0) * 20.0 : (clamped - 1.0) * 10.0;
        return (int) Math.max(-10L, Math.min(10L, Math.round(rawRate)));
    }

    public static Result speak(BroadcastScript script, int volume, double speed) {
        if (script == null || script.isEmpty()) {
            return new Result(false, "empty script");
        }
        if (!isWindows()) {
            return new Result(false, "local TTS is only available on Windows");
        }
        long timeoutMs = Math.min(300_000L, 20_000L + script.totalPauseMillis() + script.totalChars() * 700L);
        Process process = null;
        try {
            String payload = buildPayload(script);
            String encodedScript = Base64.getEncoder().encodeToString(POWERSHELL_SCRIPT.getBytes(StandardCharsets.UTF_16LE));
            ProcessBuilder builder = new ProcessBuilder(
                    powershellPath(),
                    "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
                    "-EncodedCommand", encodedScript);
            Map<String, String> environment = builder.environment();
            environment.put("SB_TTS_VOLUME", String.valueOf(clampVolume(volume)));
            environment.put("SB_TTS_RATE", String.valueOf(rateForSpeed(speed)));
            environment.put("SB_TTS_PAYLOAD", payload);
            builder.redirectErrorStream(true);

            process = builder.start();
            try {
                process.getOutputStream().close();
            } catch (IOException ignored) {
                // PowerShell does not read stdin; closing it simply avoids a lingering pipe.
            }

            final Process running = process;
            StringBuilder output = new StringBuilder();
            Thread drain = new Thread(() -> {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(running.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        synchronized (output) {
                            if (output.length() < 4000) {
                                output.append(line).append('\n');
                            }
                        }
                    }
                } catch (IOException ignored) {
                    // Process ended or output was closed.
                }
            }, "StationBroadcast-TTS-Output");
            drain.setDaemon(true);
            drain.start();

            boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                process.waitFor(2, TimeUnit.SECONDS);
                return new Result(false, "timeout after " + timeoutMs + " ms");
            }
            drain.join(1000L);
            int exitCode = process.exitValue();
            String text;
            synchronized (output) {
                text = output.toString().trim();
            }
            if (exitCode == 0) {
                return new Result(true, text.isEmpty() ? "ok" : text);
            }
            return new Result(false, "powershell exit=" + exitCode + (text.isEmpty() ? "" : " (" + text + ")"));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            if (process != null) {
                process.destroyForcibly();
            }
            return new Result(false, "interrupted");
        } catch (Exception | LinkageError e) {
            if (process != null) {
                process.destroyForcibly();
            }
            return new Result(false, e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private static String buildPayload(BroadcastScript script) {
        StringBuilder lines = new StringBuilder();
        for (BroadcastScript.Segment segment : script.segments()) {
            if (!lines.isEmpty()) {
                lines.append('\n');
            }
            String encodedText = segment.text().isEmpty()
                    ? ""
                    : Base64.getEncoder().encodeToString(segment.text().getBytes(StandardCharsets.UTF_8));
            lines.append(segment.pauseMillis()).append('|').append(encodedText);
        }
        return Base64.getEncoder().encodeToString(lines.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static String powershellPath() {
        try {
            String systemRoot = System.getenv("SystemRoot");
            if (systemRoot == null || systemRoot.isBlank()) {
                systemRoot = "C:\\Windows";
            }
            Path powershell = Path.of(systemRoot, "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
            if (Files.isRegularFile(powershell)) {
                return powershell.toString();
            }
        } catch (Exception ignored) {
            // Fall back to PATH lookup below.
        }
        return "powershell.exe";
    }

    private static final String POWERSHELL_SCRIPT = """
            $ErrorActionPreference = 'Stop'
            $ProgressPreference = 'SilentlyContinue'
            try {
                try { [Console]::OutputEncoding = [System.Text.Encoding]::UTF8 } catch { }
                Add-Type -AssemblyName System.Speech
                $synth = New-Object System.Speech.Synthesis.SpeechSynthesizer
                $voices = @($synth.GetInstalledVoices() | Where-Object { $_.Enabled } | ForEach-Object { $_.VoiceInfo })
                $selected = $null
                foreach ($name in @('Microsoft Huihui Desktop','Microsoft Huihui','Microsoft Yaoyao','Microsoft Kangkang','Microsoft Tracy','Microsoft Danny')) {
                    $v = $voices | Where-Object { $_.Name -eq $name } | Select-Object -First 1
                    if ($v) { $selected = $v; break }
                }
                if (-not $selected) {
                    $selected = $voices | Where-Object { $_.Culture.Name -like 'zh*' } | Select-Object -First 1
                }
                if (-not $selected) {
                    $selected = $voices | Select-Object -First 1
                }
                if (-not $selected) {
                    [Console]::Error.WriteLine('NO_VOICE')
                    $synth.Dispose()
                    exit 2
                }
                $synth.SelectVoice($selected.Name)
                [Console]::Out.WriteLine('VOICE=' + $selected.Name)
                [Console]::Out.Flush()
                $vol = 80
                if ($env:SB_TTS_VOLUME) {
                    $tmp = 0
                    if ([int]::TryParse($env:SB_TTS_VOLUME, [ref]$tmp)) { $vol = $tmp }
                }
                if ($vol -lt 0) { $vol = 0 }
                if ($vol -gt 100) { $vol = 100 }
                $synth.Volume = $vol
                $rate = 0
                if ($env:SB_TTS_RATE) {
                    $tmp = 0
                    if ([int]::TryParse($env:SB_TTS_RATE, [ref]$tmp)) { $rate = $tmp }
                }
                if ($rate -lt -10) { $rate = -10 }
                if ($rate -gt 10) { $rate = 10 }
                $synth.Rate = $rate
                $payload = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($env:SB_TTS_PAYLOAD))
                foreach ($line in ($payload -split "`n")) {
                    if ([string]::IsNullOrWhiteSpace($line)) { continue }
                    $idx = $line.IndexOf('|')
                    if ($idx -lt 0) { continue }
                    $pause = 0
                    [void][int]::TryParse($line.Substring(0, $idx), [ref]$pause)
                    $b64 = $line.Substring($idx + 1)
                    if ($b64.Length -gt 0) {
                        $text = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($b64))
                        if ($text.Length -gt 0) { $synth.Speak($text) }
                    }
                    if ($pause -gt 0) { Start-Sleep -Milliseconds $pause }
                }
                $synth.Dispose()
                exit 0
            } catch {
                [Console]::Error.WriteLine('TTS_ERROR: ' + $_.Exception.Message)
                exit 1
            }
            """;
}
