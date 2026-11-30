package de.danoeh.antennapod.keitai;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import de.danoeh.antennapod.model.feed.Feed;
import de.danoeh.antennapod.model.feed.FeedItem;
import de.danoeh.antennapod.model.feed.FeedMedia;
import de.danoeh.antennapod.net.common.NetworkUtils;
import de.danoeh.antennapod.net.download.serviceinterface.DownloadServiceInterface;
import de.danoeh.antennapod.net.download.serviceinterface.FeedUpdateManager;
import de.danoeh.antennapod.playback.service.PlaybackService;
import de.danoeh.antennapod.playback.service.PlaybackServiceStarter;
import de.danoeh.antennapod.storage.database.DBReader;
import de.danoeh.antennapod.storage.preferences.PlaybackPreferences;
import dev.keitai.devkit.menu.EvenRowMenuAdapter;

import java.util.ArrayList;
import java.util.List;

import static de.danoeh.antennapod.ui.i18n.R.string.keitai_feed_not_found;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_fetching_episodes;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_loading;

public class EpisodeListActivity extends KeitaiActivity {

    public static final String EXTRA_FEED_ID = "feedId";
    private static final int KEEP_DOWNLOADED = 5;

    private TextView status;
    private ListView list;
    private long feedId;
    private List<FeedItem> items = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        status = findViewById(R.id.status);
        list = findViewById(R.id.list);
        feedId = getIntent().getLongExtra(EXTRA_FEED_ID, -1);
        list.setOnItemClickListener((parent, view, position, id) -> onRowSelected(position));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadEpisodes();
    }

    private void loadEpisodes() {
        status.setText(keitai_loading);
        new Thread(() -> {
            Feed feed = DBReader.getFeed(feedId, false, 0, Integer.MAX_VALUE);
            List<FeedItem> loaded = feed == null ? new ArrayList<>() : feed.getItems();
            if (feed != null) {
                OfflineDownloads.keepLatest(this, feed, KEEP_DOWNLOADED);
            }
            DownloadServiceInterface downloads = DownloadServiceInterface.get();
            long playingMediaId = PlaybackService.isRunning
                    ? PlaybackPreferences.getCurrentlyPlayingFeedMediaId() : -1;
            List<String> rows = new ArrayList<>();
            rows.add("↻ Get new episodes");
            for (FeedItem item : loaded) {
                rows.add(rowMark(item, downloads, playingMediaId) + item.getTitle());
            }
            runOnUiThread(() -> {
                items = loaded;
                EvenRowMenuAdapter<String> adapter = new EvenRowMenuAdapter<>(this, rows);
                list.setAdapter(adapter);
                adapter.fitTo(list);
                status.setText(feed == null ? getString(keitai_feed_not_found) : feed.getTitle());
            });
        }).start();
    }

    private void onRowSelected(int position) {
        if (position == 0) {
            refresh();
            return;
        }
        playEpisode(position - 1);
    }

    private void refresh() {
        status.setText(keitai_fetching_episodes);
        new Thread(() -> {
            Feed feed = DBReader.getFeed(feedId, false, 0, Integer.MAX_VALUE);
            if (feed != null) {
                FeedUpdateManager.getInstance().runOnce(this, feed);
            }
        }).start();
        handler.postDelayed(this::loadEpisodes, 6000);
    }

    private void playEpisode(int index) {
        if (index < 0 || index >= items.size()) {
            return;
        }
        FeedItem item = items.get(index);
        FeedMedia media = item.getMedia();
        if (media == null) {
            Toast.makeText(this, "No media for this episode", Toast.LENGTH_SHORT).show();
            return;
        }
        boolean downloaded = media.isDownloaded();
        boolean network = NetworkUtils.networkAvailable();
        KeitaiDiagnostics.record("play_episode",
                "mediaId=" + media.getId()
                        + " downloaded=" + downloaded
                        + " network=" + network
                        + " serviceRunning=" + PlaybackService.isRunning);
        // Play the downloaded file if we have it (works offline). Otherwise we need the
        // network to stream/download — if there's none, say so instead of failing silently.
        if (!downloaded && !network) {
            Toast.makeText(this, "Offline — can't download this episode", Toast.LENGTH_SHORT).show();
            return;
        }
        PlaybackServiceStarter starter = new PlaybackServiceStarter(this, media).callEvenIfRunning(true);
        if (!downloaded) {
            starter.shouldStreamThisTime(true);
        }
        starter.start();
        startActivity(new Intent(this, NowPlayingActivity.class));
    }

    private static String rowMark(FeedItem item, DownloadServiceInterface downloads, long playingMediaId) {
        FeedMedia media = item.getMedia();
        if (media == null) {
            return "";
        }
        if (media.getId() == playingMediaId) {
            return "🔊 ";
        }
        if (media.isDownloaded()) {
            return "⬇ ";
        }
        if (downloads != null && downloads.isDownloadingEpisode(media.getDownloadUrl())) {
            return "… ";
        }
        return "";
    }
}
