package de.danoeh.antennapod.keitai;

import android.content.ComponentName;
import android.os.Bundle;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;
import de.danoeh.antennapod.playback.service.Media3PlaybackService;
import de.danoeh.antennapod.playback.service.internal.MediaLibrarySessionCallback;
import de.danoeh.antennapod.storage.preferences.SleepTimerPreferences;
import dev.keitai.devkit.menu.EvenRowMenuAdapter;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static de.danoeh.antennapod.ui.i18n.R.string.keitai_sleep_timer;

public class SleepTimerActivity extends KeitaiActivity {

    private static final int[] DURATIONS = {15, 30, 45, 60};
    private static final int AUTO_DEFAULT_MINUTES = 30;

    private TextView status;
    private ListView list;
    private MediaController controller;
    private ListenableFuture<MediaController> controllerFuture;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        status = findViewById(R.id.status);
        list = findViewById(R.id.list);
        status.setText(keitai_sleep_timer);
        list.setOnItemClickListener((parent, view, position, id) -> onRowSelected(position));
        renderList();
    }

    @Override
    protected void onStart() {
        super.onStart();
        SessionToken token = new SessionToken(this, new ComponentName(this, Media3PlaybackService.class));
        controllerFuture = new MediaController.Builder(this, token).buildAsync();
        controllerFuture.addListener(() -> {
            try {
                controller = controllerFuture.get();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, MoreExecutors.directExecutor());
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (controllerFuture != null) {
            MediaController.releaseFuture(controllerFuture);
            controllerFuture = null;
        }
        controller = null;
    }

    private void renderList() {
        List<String> rows = new ArrayList<>();
        for (int minutes : DURATIONS) {
            rows.add("Start " + minutes + " min");
        }
        rows.add("Stop timer");
        rows.add("Auto-start on playback: "
                + (SleepTimerPreferences.autoEnable() ? "On (" + AUTO_DEFAULT_MINUTES + " min)" : "Off"));
        EvenRowMenuAdapter<String> adapter = new EvenRowMenuAdapter<>(this, rows);
        list.setAdapter(adapter);
        adapter.fitTo(list);
    }

    private void onRowSelected(int position) {
        if (position < DURATIONS.length) {
            startTimer(DURATIONS[position]);
        } else if (position == DURATIONS.length) {
            stopTimer();
        } else {
            toggleAuto();
        }
    }

    private void startTimer(int minutes) {
        SleepTimerPreferences.setLastTimer(String.valueOf(minutes));
        if (controller == null) {
            KeitaiDiagnostics.recordWarn("sleep_timer_set_no_controller", "minutes=" + minutes);
            Toast.makeText(this, "Start playback first", Toast.LENGTH_SHORT).show();
            return;
        }
        KeitaiDiagnostics.record("sleep_timer_set", "minutes=" + minutes);
        controller.sendCustomCommand(MediaLibrarySessionCallback.SESSION_COMMAND_SET_SLEEP_TIMER,
                MediaLibrarySessionCallback.createBundle(TimeUnit.MINUTES.toMillis(minutes)));
        Toast.makeText(this, "Sleep timer: " + minutes + " min", Toast.LENGTH_SHORT).show();
    }

    private void stopTimer() {
        KeitaiDiagnostics.record("sleep_timer_stop", "hasController=" + (controller != null));
        if (controller != null) {
            controller.sendCustomCommand(MediaLibrarySessionCallback.SESSION_COMMAND_DISABLE_SLEEP_TIMER,
                    Bundle.EMPTY);
        }
        Toast.makeText(this, "Sleep timer stopped", Toast.LENGTH_SHORT).show();
    }

    private void toggleAuto() {
        boolean enable = !SleepTimerPreferences.autoEnable();
        SleepTimerPreferences.setAutoEnable(enable);
        KeitaiDiagnostics.record("sleep_timer_auto_toggle", "enable=" + enable);
        if (enable) {
            SleepTimerPreferences.setLastTimer(String.valueOf(AUTO_DEFAULT_MINUTES));
            SleepTimerPreferences.setAutoEnableFrom(0);
            SleepTimerPreferences.setAutoEnableTo(0);
        }
        renderList();
    }
}
