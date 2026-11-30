package de.danoeh.antennapod.keitai;

import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;
import de.danoeh.antennapod.event.PlayerErrorEvent;
import de.danoeh.antennapod.event.StreamingConfirmationEvent;
import de.danoeh.antennapod.event.playback.SleepTimerUpdatedEvent;
import de.danoeh.antennapod.playback.service.Media3PlaybackService;
import dev.keitai.devkit.menu.EvenRowMenuAdapter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static de.danoeh.antennapod.ui.i18n.R.string.keitai_connecting;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_nothing_playing;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_paused;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_playback_error;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_playback_status;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_playing;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_streaming_blocked;

public class NowPlayingActivity extends KeitaiActivity {

    private static final long SEEK_MS = 30000;

    private TextView npTitle;
    private TextView npTime;
    private ListView list;
    private MediaController controller;
    private ListenableFuture<MediaController> controllerFuture;
    private long sleepTimerMillis = -1;
    private final List<String> controls = new ArrayList<>(Arrays.asList(
            "▶  Play", "⏪  Back 30s", "⏩  Forward 30s", "⏰  Sleep timer"));
    private EvenRowMenuAdapter<String> controlsAdapter;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            render();
            updateControls();
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_now_playing);
        npTitle = findViewById(R.id.npTitle);
        npTime = findViewById(R.id.npTime);
        list = findViewById(R.id.list);
        controlsAdapter = new EvenRowMenuAdapter<>(this, controls);
        list.setAdapter(controlsAdapter);
        controlsAdapter.fitTo(list);
        updateControls();
        list.setOnItemClickListener((parent, view, position, id) -> onControl(position));
    }

    @Override
    protected void onStart() {
        super.onStart();
        KeitaiDiagnostics.record("np_start", "");
        EventBus.getDefault().register(this);
        SessionToken token = new SessionToken(this, new ComponentName(this, Media3PlaybackService.class));
        controllerFuture = new MediaController.Builder(this, token).buildAsync();
        controllerFuture.addListener(() -> {
            try {
                controller = controllerFuture.get();
                KeitaiDiagnostics.record("controller_connected", KeitaiDiagnostics.describePlayer(controller));
                if (controller.getPlayerError() != null) {
                    KeitaiDiagnostics.recordError("controller_pending_error",
                            KeitaiDiagnostics.describePlayer(controller), controller.getPlayerError());
                }
                controller.addListener(new Player.Listener() {
                    @Override
                    public void onPlaybackStateChanged(int playbackState) {
                        KeitaiDiagnostics.record("player_state", KeitaiDiagnostics.describePlayer(controller));
                    }

                    @Override
                    public void onIsPlayingChanged(boolean isPlaying) {
                        KeitaiDiagnostics.record("player_is_playing", KeitaiDiagnostics.describePlayer(controller));
                    }

                    @Override
                    public void onPlayWhenReadyChanged(boolean playWhenReady, int reason) {
                        KeitaiDiagnostics.record("player_pwr",
                                "reason=" + reason + " " + KeitaiDiagnostics.describePlayer(controller));
                    }

                    @Override
                    public void onPlaybackSuppressionReasonChanged(int playbackSuppressionReason) {
                        KeitaiDiagnostics.record("player_suppression",
                                "reason=" + playbackSuppressionReason + " "
                                        + KeitaiDiagnostics.describePlayer(controller));
                    }

                    @Override
                    public void onMediaItemTransition(@Nullable MediaItem mediaItem, int reason) {
                        KeitaiDiagnostics.record("player_media_transition",
                                "reason=" + reason + " " + KeitaiDiagnostics.describePlayer(controller));
                    }

                    @Override
                    public void onPlayerError(@NonNull PlaybackException error) {
                        KeitaiDiagnostics.recordError("player_error",
                                KeitaiDiagnostics.describePlayer(controller), error);
                    }

                    @Override
                    public void onEvents(Player player, Player.Events events) {
                        render();
                        updateControls();
                    }
                });
                render();
                updateControls();
            } catch (Exception e) {
                KeitaiDiagnostics.recordError("controller_connect_error", "", e);
            }
        }, MoreExecutors.directExecutor());
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(ticker);
    }

    private void updateControls() {
        boolean playing = controller != null && controller.isPlaying();
        String playLabel = playing ? "⏸  Pause" : "▶  Play";
        String sleepLabel;
        if (sleepTimerMillis > 0) {
            long minutes = (sleepTimerMillis + 59_999) / 60_000;
            sleepLabel = "⏰  Sleeps in " + minutes + " min";
        } else {
            sleepLabel = "⏰  Sleep timer";
        }
        if (playLabel.equals(controls.get(0)) && sleepLabel.equals(controls.get(3))) {
            return;
        }
        controls.set(0, playLabel);
        controls.set(3, sleepLabel);
        controlsAdapter.submitItems(controls);
        KeitaiDiagnostics.recordAdapterSubmit("play=" + playLabel + " sleep=" + sleepLabel);
    }

    @Subscribe(threadMode = ThreadMode.MAIN, sticky = true)
    public void onSleepTimerUpdated(SleepTimerUpdatedEvent event) {
        sleepTimerMillis = (event.isOver() || event.isCancelled()) ? -1 : event.getMillisTimeLeft();
        updateControls();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onPlayerError(PlayerErrorEvent event) {
        Toast.makeText(this, getString(keitai_playback_error, event.getMessage()), Toast.LENGTH_LONG).show();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onStreamingConfirmation(StreamingConfirmationEvent event) {
        Toast.makeText(this, keitai_streaming_blocked, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    @Override
    protected void onStop() {
        super.onStop();
        KeitaiDiagnostics.record("np_stop", KeitaiDiagnostics.describePlayer(controller));
        EventBus.getDefault().unregister(this);
        handler.removeCallbacks(ticker);
        if (controllerFuture != null) {
            MediaController.releaseFuture(controllerFuture);
            controllerFuture = null;
        }
        controller = null;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (controller != null) {
            if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                long target = Math.max(0, controller.getCurrentPosition() - SEEK_MS);
                KeitaiDiagnostics.record("key_seek", "dir=back target=" + target);
                controller.seekTo(target);
                return true;
            } else if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                long target = controller.getCurrentPosition() + SEEK_MS;
                KeitaiDiagnostics.record("key_seek", "dir=fwd target=" + target);
                controller.seekTo(target);
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    private void onControl(int position) {
        KeitaiDiagnostics.record("np_control",
                "row=" + position + " " + KeitaiDiagnostics.describePlayer(controller));
        if (position == 3) {
            startActivity(new Intent(this, SleepTimerActivity.class));
            return;
        }
        if (controller == null) {
            return;
        }
        if (position == 0) {
            if (controller.isPlaying()) {
                controller.pause();
            } else {
                if (controller.getPlaybackState() == Player.STATE_IDLE && controller.getMediaItemCount() > 0) {
                    KeitaiDiagnostics.record("np_recover_idle", KeitaiDiagnostics.describePlayer(controller));
                    controller.prepare();
                }
                controller.play();
            }
        } else if (position == 1) {
            controller.seekTo(Math.max(0, controller.getCurrentPosition() - SEEK_MS));
        } else if (position == 2) {
            controller.seekTo(controller.getCurrentPosition() + SEEK_MS);
        }
    }

    private void render() {
        if (controller == null) {
            npTitle.setText(keitai_connecting);
            npTime.setText("–:–– / –:––");
            return;
        }
        MediaMetadata metadata = controller.getMediaMetadata();
        CharSequence title = metadata.title;
        if (title == null) {
            npTitle.setText(keitai_nothing_playing);
            npTime.setText("–:–– / –:––");
            return;
        }
        npTitle.setText(title);
        String state = getString(controller.isPlaying() ? keitai_playing : keitai_paused);
        npTime.setText(getString(keitai_playback_status,
                formatTime(controller.getCurrentPosition()), formatTime(controller.getDuration()), state));
    }

    private static String formatTime(long ms) {
        if (ms < 0) {
            return "–:––";
        }
        long totalSeconds = ms / 1000;
        return String.format(Locale.US, "%d:%02d", totalSeconds / 60, totalSeconds % 60);
    }
}
