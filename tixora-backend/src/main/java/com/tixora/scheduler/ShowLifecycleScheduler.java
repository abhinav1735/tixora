package com.tixora.scheduler;

import com.tixora.service.ShowService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ShowLifecycleScheduler {
    private static final Logger log = LoggerFactory.getLogger(ShowLifecycleScheduler.class);
    private final ShowService showService;

    public ShowLifecycleScheduler(ShowService showService) { this.showService = showService; }

    /** Runs every minute; ended shows are deactivated, not physically erased. */
    @Scheduled(fixedDelayString = "${tixora.shows.expiry-check-ms:60000}")
    public void deactivateEndedShows() {
        int count = showService.deactivateEndedShows();
        if (count > 0) log.info("Deactivated {} ended show(s)", count);
    }
}
