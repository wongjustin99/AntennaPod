package de.danoeh.antennapod.keitai;

import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;
import de.danoeh.antennapod.playback.service.Media3PlaybackService;
import de.danoeh.antennapod.storage.preferences.SleepTimerPreferences;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class NowPlayingActivity extends AppCompatActivity {

    private static final long SEEK_MS = 30000;

    private TextView npTitle;
    private TextView npTime;
    private ListView list;
    private MediaController controller;
    private ListenableFuture<MediaController> controllerFuture;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            render();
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
        buildControls();
        list.setOnItemClickListener((parent, view, position, id) -> onControl(position));
    }

    @Override
    protected void onStart() {
        super.onStart();
        SessionToken token = new SessionToken(this, new ComponentName(this, Media3PlaybackService.class));
        controllerFuture = new MediaController.Builder(this, token).buildAsync();
        controllerFuture.addListener(() -> {
            try {
                controller = controllerFuture.get();
                controller.addListener(new Player.Listener() {
                    @Override
                    public void onEvents(Player player, Player.Events events) {
                        render();
                    }
                });
                render();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, MoreExecutors.directExecutor());
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildControls();
        handler.post(ticker);
    }

    private void buildControls() {
        String autoStatus = SleepTimerPreferences.autoEnable() ? "auto on" : "auto off";
        List<String> controls = Arrays.asList(
                "⏯  Play / Pause",
                "⏪  Back 30s",
                "⏩  Forward 30s",
                "⏾  Sleep timer · " + autoStatus);
        list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, controls));
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    @Override
    protected void onStop() {
        super.onStop();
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
                controller.seekTo(Math.max(0, controller.getCurrentPosition() - SEEK_MS));
                return true;
            } else if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                controller.seekTo(controller.getCurrentPosition() + SEEK_MS);
                return true;
            }
        }
        return super.onKeyDown(keyCode, event);
    }

    private void onControl(int position) {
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
            npTitle.setText("Connecting…");
            npTime.setText("–:–– / –:––");
            return;
        }
        MediaMetadata metadata = controller.getMediaMetadata();
        CharSequence title = metadata.title;
        if (title == null) {
            npTitle.setText("Nothing playing");
            npTime.setText("–:–– / –:––");
            return;
        }
        npTitle.setText(title);
        String state = controller.isPlaying() ? "Playing" : "Paused";
        npTime.setText(formatTime(controller.getCurrentPosition()) + " / "
                + formatTime(controller.getDuration()) + "  ·  " + state);
    }

    private static String formatTime(long ms) {
        if (ms < 0) {
            return "–:––";
        }
        long totalSeconds = ms / 1000;
        return String.format(Locale.US, "%d:%02d", totalSeconds / 60, totalSeconds % 60);
    }
}
