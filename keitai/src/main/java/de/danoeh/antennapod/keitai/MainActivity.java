package de.danoeh.antennapod.keitai;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ListView;
import android.widget.TextView;
import de.danoeh.antennapod.model.feed.Feed;
import dev.keitai.devkit.menu.EvenRowMenuAdapter;
import de.danoeh.antennapod.storage.database.DBReader;

import java.util.ArrayList;
import java.util.List;

import static de.danoeh.antennapod.ui.i18n.R.plurals.keitai_subscriptions;
import static de.danoeh.antennapod.ui.i18n.R.string.keitai_loading;

public class MainActivity extends KeitaiActivity {

    private static final int ROW_NOW_PLAYING = 0;
    private static final int ROW_ADD = 1;
    private static final int ROW_SETTINGS = 2;
    private static final int ROW_FEEDS_START = 3;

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
            startActivity(new Intent(this, AddPodcastActivity.class));
        } else if (position == ROW_SETTINGS) {
            startActivity(new Intent(this, SettingsActivity.class));
        } else {
            Feed feed = feeds.get(position - ROW_FEEDS_START);
            Intent intent = new Intent(this, EpisodeListActivity.class);
            intent.putExtra(EpisodeListActivity.EXTRA_FEED_ID, feed.getId());
            startActivity(intent);
        }
    }

    private void loadFeeds() {
        status.setText(keitai_loading);
        new Thread(() -> {
            final List<Feed> loaded = DBReader.getFeedList();
            List<String> rows = new ArrayList<>();
            rows.add("▶ Now playing");
            rows.add("＋ Add podcast");
            rows.add("⚙ Settings");
            for (Feed feed : loaded) {
                rows.add(feed.getTitle() == null ? "(fetching…) " + feed.getDownloadUrl() : feed.getTitle());
            }
            runOnUiThread(() -> {
                feeds = loaded;
                EvenRowMenuAdapter<String> adapter = new EvenRowMenuAdapter<>(this, rows);
                list.setAdapter(adapter);
                adapter.fitTo(list);
                status.setText(getResources().getQuantityString(
                        keitai_subscriptions, loaded.size(), loaded.size()));
            });
        }).start();
    }
}
