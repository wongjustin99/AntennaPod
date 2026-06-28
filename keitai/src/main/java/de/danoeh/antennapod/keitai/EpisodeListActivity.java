package de.danoeh.antennapod.keitai;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import de.danoeh.antennapod.model.feed.Feed;
import de.danoeh.antennapod.model.feed.FeedItem;
import de.danoeh.antennapod.playback.service.PlaybackService;
import de.danoeh.antennapod.playback.service.PlaybackServiceStarter;
import de.danoeh.antennapod.storage.database.DBReader;

import java.util.ArrayList;
import java.util.List;

public class EpisodeListActivity extends AppCompatActivity {

    public static final String EXTRA_FEED_ID = "feedId";

    private TextView status;
    private ListView list;
    private List<FeedItem> items = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        status = findViewById(R.id.status);
        list = findViewById(R.id.list);
        list.setOnItemClickListener((parent, view, position, id) -> play(position));
        loadEpisodes(getIntent().getLongExtra(EXTRA_FEED_ID, -1));
    }

    private void loadEpisodes(long feedId) {
        status.setText("Loading…");
        new Thread(() -> {
            Feed feed = DBReader.getFeed(feedId, false, 0, Integer.MAX_VALUE);
            List<FeedItem> loaded = feed == null ? new ArrayList<>() : feed.getItems();
            List<String> titles = new ArrayList<>();
            for (FeedItem item : loaded) {
                titles.add(item.getTitle());
            }
            runOnUiThread(() -> {
                items = loaded;
                list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, titles));
                status.setText(feed == null ? "Feed not found" : feed.getTitle());
            });
        }).start();
    }

    private void play(int position) {
        if (position < 0 || position >= items.size()) {
            return;
        }
        FeedItem item = items.get(position);
        if (item.getMedia() == null) {
            Toast.makeText(this, "No media for this episode", Toast.LENGTH_SHORT).show();
            return;
        }
        // Only auto-start the clicked episode if nothing is currently playing; otherwise
        // just open the now-playing screen without interrupting current playback.
        if (!PlaybackService.isRunning) {
            new PlaybackServiceStarter(this, item.getMedia())
                    .shouldStreamThisTime(true)
                    .start();
        }
        startActivity(new Intent(this, NowPlayingActivity.class));
    }
}
