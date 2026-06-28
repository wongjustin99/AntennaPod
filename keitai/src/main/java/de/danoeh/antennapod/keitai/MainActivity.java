package de.danoeh.antennapod.keitai;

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

    private static final String TEST_FEED_URL = "https://feeds.npr.org/510289/podcast.xml";
    private static final int ROW_ADD = 0;
    private static final int ROW_REFRESH = 1;

    private TextView status;
    private ListView list;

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
        if (position == ROW_ADD) {
            addTestFeed();
        } else if (position == ROW_REFRESH) {
            loadFeeds();
        }
    }

    private void addTestFeed() {
        status.setText("Adding…");
        new Thread(() -> {
            Feed feed = new Feed(TEST_FEED_URL, null);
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
            List<Feed> feeds = DBReader.getFeedList();
            List<String> rows = new ArrayList<>();
            rows.add("＋ Add Planet Money (test)");
            rows.add("↻ Refresh");
            for (Feed feed : feeds) {
                rows.add(feed.getTitle() == null ? "(fetching…) " + feed.getDownloadUrl() : feed.getTitle());
            }
            runOnUiThread(() -> {
                list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows));
                status.setText(feeds.size() + " subscriptions");
            });
        }).start();
    }
}
