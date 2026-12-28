package com.resumeanalyser.job.feed;

import com.resumeanalyser.job.AtsProvider;
import org.springframework.stereotype.Component;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Every {@link JobFeedClient}, by hiring tool. */
@Component
public class JobFeedRegistry {

    private final Map<AtsProvider, JobFeedClient> byProvider = new EnumMap<>(AtsProvider.class);

    public JobFeedRegistry(List<JobFeedClient> feeds) {
        feeds.forEach(feed -> byProvider.put(feed.provider(), feed));
    }

    public JobFeedClient get(AtsProvider provider) {
        JobFeedClient feed = byProvider.get(provider);
        if (feed == null) {
            throw new IllegalStateException("No job feed for " + provider);
        }
        return feed;
    }

    /** In the order detection tries them. */
    public List<JobFeedClient> all() {
        return List.copyOf(byProvider.values());
    }
}
