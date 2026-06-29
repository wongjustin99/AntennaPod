package de.danoeh.antennapod.keitai;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import de.danoeh.antennapod.model.feed.Feed;
import de.danoeh.antennapod.net.discovery.ItunesPodcastSearcher;
import de.danoeh.antennapod.net.discovery.PodcastSearchResult;
import de.danoeh.antennapod.net.download.serviceinterface.FeedUpdateManager;
import de.danoeh.antennapod.storage.database.FeedDatabaseWriter;

import java.util.ArrayList;
import java.util.List;

public class AddPodcastActivity extends AppCompatActivity {

    private static final int ROW_SEARCH = 0;
    private static final int ROW_URL = 1;
    private static final int ROW_RESULTS_START = 2;

    private EditText query;
    private ListView list;
    private List<PodcastSearchResult> results = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_podcast);
        query = findViewById(R.id.query);
        list = findViewById(R.id.list);
        list.setOnItemClickListener((parent, view, position, id) -> onRowSelected(position));
        render();
    }

    private void render() {
        List<String> rows = new ArrayList<>();
        rows.add("🔍 Search by name");
        rows.add("🔗 Subscribe to RSS URL");
        for (PodcastSearchResult result : results) {
            rows.add("• " + result.title);
        }
        list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, rows));
    }

    private void onRowSelected(int position) {
        if (position >= ROW_RESULTS_START) {
            PodcastSearchResult result = results.get(position - ROW_RESULTS_START);
            if (result.feedUrl != null) {
                subscribe(result.feedUrl);
            }
            return;
        }
        String text = query.getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(this, "Type a name or URL first", Toast.LENGTH_SHORT).show();
            return;
        }
        if (position == ROW_SEARCH) {
            search(text);
        } else if (position == ROW_URL) {
            subscribe(text);
        }
    }

    private void search(String text) {
        Toast.makeText(this, "Searching…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                List<PodcastSearchResult> found = new ItunesPodcastSearcher().search(text).blockingGet();
                runOnUiThread(() -> {
                    results = found;
                    render();
                    if (found.isEmpty()) {
                        Toast.makeText(this, "No results", Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(this, "Search failed", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void subscribe(String url) {
        Toast.makeText(this, "Subscribing…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            Feed feed = new Feed(url, null);
            feed.setItems(new ArrayList<>());
            FeedDatabaseWriter.updateFeed(this, feed, false);
            FeedUpdateManager.getInstance().runOnce(this, feed);
            runOnUiThread(this::finish);
        }).start();
    }
}
