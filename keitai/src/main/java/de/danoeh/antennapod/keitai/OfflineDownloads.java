package de.danoeh.antennapod.keitai;

import android.content.Context;
import de.danoeh.antennapod.model.feed.Feed;
import de.danoeh.antennapod.model.feed.FeedItem;
import de.danoeh.antennapod.model.feed.FeedMedia;
import de.danoeh.antennapod.net.download.serviceinterface.DownloadServiceInterface;
import de.danoeh.antennapod.storage.database.DBWriter;
import de.danoeh.antennapod.storage.preferences.PlaybackPreferences;

import java.util.List;

/**
 * Keeps only the latest N episodes of a feed downloaded for offline playback:
 * downloads the newest undownloaded episodes and deletes downloads older than N
 * (never the episode that is currently playing). Feed items are newest-first.
 */
final class OfflineDownloads {

    private OfflineDownloads() {
    }

    static void keepLatest(Context context, Feed feed, int keep) {
        DownloadServiceInterface downloads = DownloadServiceInterface.get();
        if (feed == null || feed.getItems() == null || downloads == null) {
            return;
        }
        List<FeedItem> items = feed.getItems();
        long playingMediaId = PlaybackPreferences.getCurrentlyPlayingFeedMediaId();
        for (int i = 0; i < items.size(); i++) {
            FeedItem item = items.get(i);
            FeedMedia media = item.getMedia();
            if (media == null) {
                continue;
            }
            if (i < keep) {
                if (!media.isDownloaded() && !downloads.isDownloadingEpisode(media.getDownloadUrl())) {
                    // ignore network/battery constraints: keeping episodes offline is the point
                    downloads.downloadNow(context, item, true);
                }
            } else if (media.isDownloaded() && media.getId() != playingMediaId) {
                DBWriter.deleteFeedMediaOfItem(context, media);
            }
        }
    }
}
