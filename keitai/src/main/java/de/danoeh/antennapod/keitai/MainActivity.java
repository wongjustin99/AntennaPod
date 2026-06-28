package de.danoeh.antennapod.keitai;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import de.danoeh.antennapod.model.feed.Feed;
import de.danoeh.antennapod.storage.database.DBReader;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private TextView status;
    private ListView list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        status = findViewById(R.id.status);
        list = findViewById(R.id.list);
        status.setText("Loading subscriptions…");
        loadFeeds();
    }

    private void loadFeeds() {
        new Thread(() -> {
            List<Feed> feeds = DBReader.getFeedList();
            List<String> titles = new ArrayList<>();
            for (Feed feed : feeds) {
                titles.add(feed.getTitle());
            }
            runOnUiThread(() -> {
                list.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, titles));
                status.setText(feeds.size() + " subscriptions");
            });
        }).start();
    }
}
