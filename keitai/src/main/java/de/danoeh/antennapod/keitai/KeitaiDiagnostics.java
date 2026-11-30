package de.danoeh.antennapod.keitai;

import android.content.Context;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;
import androidx.annotation.Nullable;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import de.danoeh.antennapod.event.PlayerErrorEvent;
import de.danoeh.antennapod.event.PlayerStatusEvent;
import de.danoeh.antennapod.event.StreamingConfirmationEvent;
import de.danoeh.antennapod.event.playback.BufferUpdateEvent;
import de.danoeh.antennapod.event.playback.PlaybackServiceEvent;
import de.danoeh.antennapod.event.playback.SleepTimerUpdatedEvent;
import de.danoeh.antennapod.playback.service.PlaybackServiceInterface;
import de.danoeh.antennapod.storage.preferences.PlaybackPreferences;
import de.danoeh.antennapod.storage.preferences.SleepTimerPreferences;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

final class KeitaiDiagnostics {
    private static final String TAG = "KeitaiDiag";
    private static final int MAX_EVENTS = 500;
    private static final long SLEEP_EXPIRY_LOG_MS = 15_000L;

    private static final KeitaiDiagnostics INSTANCE = new KeitaiDiagnostics();

    private final ArrayDeque<String> events = new ArrayDeque<>(MAX_EVENTS);
    private boolean initialized = false;
    private long startedElapsedMs = 0L;
    private int totalEvents = 0;
    private int droppedEvents = 0;
    private int playerErrorCount = 0;
    private int adapterSubmitCount = 0;
    private String lastStatusKey = "";
    private String lastSleepKey = "";
    private Boolean lastBuffering = null;

    private KeitaiDiagnostics() {
    }

    static synchronized void init(Context context) {
        if (INSTANCE.initialized) {
            return;
        }
        INSTANCE.initialized = true;
        INSTANCE.startedElapsedMs = SystemClock.elapsedRealtime();
        EventBus.getDefault().register(INSTANCE);
        String details = String.format(Locale.US,
                "pid=%d autoSleep=%b sleepVal=%s lastMediaId=%d playerStatus=%d",
                Process.myPid(),
                SleepTimerPreferences.autoEnable(),
                SleepTimerPreferences.lastTimerValue(),
                PlaybackPreferences.getCurrentlyPlayingFeedMediaId(),
                PlaybackPreferences.getCurrentPlayerStatus());
        record("app_start", details);
    }

    static void record(String event, String details) {
        INSTANCE.append(Log.INFO, event, details, null);
    }

    static void recordWarn(String event, String details) {
        INSTANCE.append(Log.WARN, event, details, null);
    }

    static void recordError(String event, String details, @Nullable Throwable error) {
        synchronized (INSTANCE) {
            INSTANCE.playerErrorCount++;
        }
        INSTANCE.append(Log.ERROR, event, details, error);
    }

    static void recordAdapterSubmit(String details) {
        synchronized (INSTANCE) {
            INSTANCE.adapterSubmitCount++;
        }
        INSTANCE.append(Log.INFO, "adapter_submit", details, null);
    }

    static String describePlayer(@Nullable Player player) {
        if (player == null) {
            return "player=null";
        }
        MediaItem item = player.getCurrentMediaItem();
        String mediaId = item != null ? item.mediaId : "none";
        PlaybackException err = player.getPlayerError();
        String errText = err != null ? err.getErrorCodeName() : "none";
        return String.format(Locale.US,
                "state=%s pwr=%b playing=%b sup=%d media=%s items=%d pos=%d dur=%d err=%s",
                stateName(player.getPlaybackState()),
                player.getPlayWhenReady(),
                player.isPlaying(),
                player.getPlaybackSuppressionReason(),
                mediaId,
                player.getMediaItemCount(),
                player.getCurrentPosition(),
                player.getDuration(),
                errText);
    }

    static String describeException(@Nullable Throwable error) {
        if (error == null) {
            return "none";
        }
        StringBuilder sb = new StringBuilder();
        if (error instanceof PlaybackException) {
            PlaybackException pe = (PlaybackException) error;
            sb.append(pe.getErrorCodeName()).append("(").append(pe.errorCode).append(")");
        } else {
            sb.append(error.getClass().getSimpleName());
        }
        if (error.getMessage() != null) {
            sb.append(":").append(error.getMessage());
        }
        Throwable cause = error.getCause();
        int depth = 0;
        while (cause != null && depth < 3) {
            sb.append(" <- ").append(cause.getClass().getSimpleName());
            if (cause.getMessage() != null) {
                sb.append(":").append(cause.getMessage());
            }
            cause = cause.getCause();
            depth++;
        }
        return sb.toString();
    }

    static String stateName(int state) {
        switch (state) {
            case Player.STATE_IDLE:
                return "IDLE";
            case Player.STATE_BUFFERING:
                return "BUFFERING";
            case Player.STATE_READY:
                return "READY";
            case Player.STATE_ENDED:
                return "ENDED";
            default:
                return "STATE_" + state;
        }
    }

    static synchronized void dump(PrintWriter writer) {
        long uptimeSec = INSTANCE.startedElapsedMs > 0
                ? (SystemClock.elapsedRealtime() - INSTANCE.startedElapsedMs) / 1000L
                : 0L;
        writer.println("KeitaiDiagnostics");
        writer.printf(Locale.US,
                "  pid=%d uptimeSec=%d totalEvents=%d buffered=%d dropped=%d errors=%d adapterSubmits=%d%n",
                Process.myPid(),
                uptimeSec,
                INSTANCE.totalEvents,
                INSTANCE.events.size(),
                INSTANCE.droppedEvents,
                INSTANCE.playerErrorCount,
                INSTANCE.adapterSubmitCount);
        writer.printf(Locale.US,
                "  serviceRunning=%b prefMediaId=%d prefStatus=%d autoSleep=%b sleepVal=%s%n",
                PlaybackServiceInterface.isPlaying,
                PlaybackPreferences.getCurrentlyPlayingFeedMediaId(),
                PlaybackPreferences.getCurrentPlayerStatus(),
                SleepTimerPreferences.autoEnable(),
                SleepTimerPreferences.lastTimerValue());
        writer.println("  events:");
        for (String line : INSTANCE.events) {
            writer.print("    ");
            writer.println(line);
        }
    }

    private void append(int level, String event, String details, @Nullable Throwable error) {
        String timestamp = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(new Date());
        long uptimeMs = startedElapsedMs > 0 ? SystemClock.elapsedRealtime() - startedElapsedMs : 0L;
        StringBuilder line = new StringBuilder();
        line.append(timestamp)
                .append(" +")
                .append(uptimeMs / 1000L)
                .append("s ")
                .append(event);
        if (details != null && !details.isEmpty()) {
            line.append(" ").append(details);
        }
        if (error != null) {
            line.append(" ex=").append(describeException(error));
        }
        String entry = line.toString();
        synchronized (this) {
            totalEvents++;
            if (events.size() >= MAX_EVENTS) {
                events.removeFirst();
                droppedEvents++;
            }
            events.addLast(entry);
        }
        if (level == Log.ERROR) {
            Log.e(TAG, entry, error);
        } else if (level == Log.WARN) {
            Log.w(TAG, entry);
        } else {
            Log.i(TAG, entry);
        }
    }

    @Subscribe
    public void onPlayerErrorEvent(PlayerErrorEvent event) {
        recordError("player_error_event", "msg=" + event.getMessage(), null);
    }

    @Subscribe
    public void onPlaybackServiceEvent(PlaybackServiceEvent event) {
        record("service_event", "action=" + event.action);
    }

    @Subscribe
    public void onStreamingConfirmationEvent(StreamingConfirmationEvent event) {
        recordWarn("streaming_confirmation", "serviceRunning=" + PlaybackServiceInterface.isPlaying);
    }

    @Subscribe
    public void onBufferUpdateEvent(BufferUpdateEvent event) {
        boolean buffering = event.hasStarted();
        if (!buffering && !event.hasEnded()) {
            return;
        }
        synchronized (this) {
            if (lastBuffering != null && lastBuffering == buffering) {
                return;
            }
            lastBuffering = buffering;
        }
        record("buffer", buffering ? "started" : "ended");
    }

    @Subscribe
    public void onPlayerStatusEvent(PlayerStatusEvent event) {
        String key = String.format(Locale.US,
                "running=%b status=%d media=%d",
                PlaybackServiceInterface.isPlaying,
                PlaybackPreferences.getCurrentPlayerStatus(),
                PlaybackPreferences.getCurrentlyPlayingFeedMediaId());
        synchronized (this) {
            if (key.equals(lastStatusKey)) {
                return;
            }
            lastStatusKey = key;
        }
        record("player_status", key);
    }

    @Subscribe
    public void onSleepTimerUpdated(SleepTimerUpdatedEvent event) {
        String key;
        if (event.isOver()) {
            key = "over";
        } else if (event.isCancelled()) {
            key = "cancelled";
        } else if (event.wasJustEnabled()) {
            key = "enabled ms=" + event.getMillisTimeLeft();
        } else {
            long ms = event.getMillisTimeLeft();
            if (ms <= SLEEP_EXPIRY_LOG_MS) {
                key = "expiring sec=" + ((ms + 999L) / 1000L);
            } else {
                long mins = (ms + 59_999L) / 60_000L;
                key = "active min=" + mins;
            }
        }
        synchronized (this) {
            if (key.equals(lastSleepKey)) {
                return;
            }
            lastSleepKey = key;
        }
        record("sleep_timer", key);
    }
}
