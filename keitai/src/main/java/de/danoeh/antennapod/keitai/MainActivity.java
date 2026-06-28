package de.danoeh.antennapod.keitai;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import de.danoeh.antennapod.model.feed.Feed;
import de.danoeh.antennapod.net.download.serviceinterface.FeedUpdateManager;
import de.danoeh.antennapod.storage.database.DBReader;
import de.danoeh.antennapod.storage.database.FeedDatabaseWriter;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String TEST_FEED_URL = "https://atp.fm/rss";
    private static final int ROW_NOW_PLAYING = 0;
    private static final int ROW_ADD = 1;
    private static final int ROW_REFRESH = 2;
    private static final int ROW_SETTINGS = 3;
    private static final int ROW_FEEDS_START = 4;

    private TextView status;
    private ListView list;
    private List<Feed> feeds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        status = findViewById(R.id.status);
        list = findViewById(R.id.list);
        list.setOnItemClickListener((parent, view, position, id) -> onRowSelected(position));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFeeds();
    }

    private void onRowSelected(int position) {
        if (position == ROW_NOW_PLAYING) {
            startActivity(new Intent(this, NowPlayingActivity.class));
        } else if (position == ROW_ADD) {
            addTestFeed();
        } else if (position == ROW_REFRESH) {
            loadFeeds();
        } else if (position == ROW_SETTINGS) {
            startActivity(new Intent(this, SettingsActivity.class));
        } else {
            Feed feed = feeds.get(position - ROW_FEEDS_START);
            Intent intent = new Intent(this, EpisodeListActivity.class);
            intent.putExtra(EpisodeListActivity.EXTRA_FEED_ID, feed.getId());
            startActivity(intent);
        }
    }

    private void addTestFeed() {
        status.setText("Adding…");
        new Thread(() -> {
            Feed feed = new Feed(TEST_FEED_URL, null);
            feed.setItems(new ArrayList<>());
            FeedDatabaseWriter.updateFeed(this, feed, false);
            FeedUpdateManager.getInstance().runOnce(this, feed);
            runOnUiThread(() -> {
                Toast.makeText(this, "Subscribed. Fetching in background…", Toast.LENGTH_SHORT).show();
                loadFeeds();
            });
        }).start();
    }

    private void loadFeeds() {
        status.setText("Loading…");
        new Thread(() -> {
            List<Feed> loaded = DBReader.getFeedList();
            List<String> rows = new ArrayList<>();
            rows.add("▶ Now playing");
            rows.add("＋ Add ATP (atp.fm)");
            rows.add("↻ Refresh");
            rows.add("⚙ Settings");
            for (Feed feed : loaded) {
                rows.add(feed.getTitle() == null ? "(fetching…) " + feed.getDownloadUrl() : feed.getTitle());
            }
            runOnUiThread(() -> {
                feeds = loaded;
                list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows));
                status.setText(loaded.size() + " subscriptions");
            });
        }).start();
    }
}
