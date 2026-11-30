package de.danoeh.antennapod.keitai;

import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ListView;
import android.widget.TextView;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;
import de.danoeh.antennapod.playback.service.Media3PlaybackService;
import de.danoeh.antennapod.playback.service.internal.MediaLibrarySessionCallback;
import de.danoeh.antennapod.storage.preferences.UserPreferences;
import dev.keitai.devkit.menu.EvenRowMenuAdapter;
import dev.keitai.devkit.theme.KeitaiColorTheme;
import dev.keitai.devkit.theme.KeitaiTextPreset;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static de.danoeh.antennapod.ui.i18n.R.string.keitai_text_size_format;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_text_size_large;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_text_size_small;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_text_size_standard;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_settings;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_theme_format;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_theme_midnight_purple;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_theme_silver_blue;

public class SettingsActivity extends KeitaiActivity {

    private static final float[] SPEEDS = {1.0f, 1.2f, 1.5f, 2.0f};
    private static final int ROW_SLEEP = 0;
    private static final int ROW_SPEED = 1;
    private static final int ROW_SKIP_SILENCE = 2;
    private static final int ROW_THEME = 3;
    private static final int ROW_TEXT_SIZE = 4;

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
        status.setText(keitai_settings);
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
        rows.add("Sleep timer");
        rows.add(String.format(Locale.US, "Playback speed: %.1f×", UserPreferences.getPlaybackSpeed()));
        rows.add("Skip silence: " + (UserPreferences.isSkipSilence() ? "On" : "Off"));
        rows.add(getString(keitai_theme_format, themeName()));
        rows.add(getString(keitai_text_size_format, textSizeName()));
        EvenRowMenuAdapter<String> adapter = new EvenRowMenuAdapter<>(this, rows);
        list.setAdapter(adapter);
        adapter.fitTo(list);
    }

    private void onRowSelected(int position) {
        if (position == ROW_SLEEP) {
            startActivity(new Intent(this, SleepTimerActivity.class));
        } else if (position == ROW_SPEED) {
            cycleSpeed();
        } else if (position == ROW_SKIP_SILENCE) {
            toggleSkipSilence();
        } else if (position == ROW_THEME) {
            KeitaiAppearance.cycleColorTheme(this);
            recreate();
        } else if (position == ROW_TEXT_SIZE) {
            KeitaiAppearance.cycleTextPreset(this);
            recreate();
        }
    }

    private void cycleSpeed() {
        float current = UserPreferences.getPlaybackSpeed();
        int next = 0;
        for (int i = 0; i < SPEEDS.length; i++) {
            if (Math.abs(SPEEDS[i] - current) < 0.01f) {
                next = (i + 1) % SPEEDS.length;
                break;
            }
        }
        float speed = SPEEDS[next];
        UserPreferences.setPlaybackSpeed(speed);
        if (controller != null) {
            controller.setPlaybackSpeed(speed);
        }
        renderList();
    }

    private String themeName() {
        return KeitaiAppearance.colorTheme(this) == KeitaiColorTheme.SILVER_BLUE
                ? getString(keitai_theme_silver_blue) : getString(keitai_theme_midnight_purple);
    }

    private String textSizeName() {
        KeitaiTextPreset preset = KeitaiAppearance.textPreset(this);
        switch (preset) {
            case SMALL:
                return getString(keitai_text_size_small);
            case LARGE:
                return getString(keitai_text_size_large);
            case STANDARD:
            default:
                return getString(keitai_text_size_standard);
        }
    }

    private void toggleSkipSilence() {
        boolean enabled = !UserPreferences.isSkipSilence();
        UserPreferences.setSkipSilence(enabled);
        if (controller != null) {
            controller.sendCustomCommand(MediaLibrarySessionCallback.SESSION_COMMAND_SKIP_SILENCE,
                    MediaLibrarySessionCallback.createBundle(enabled));
        }
        renderList();
    }
}
