package com.example.helpdesk.servicelevels.adapters.jobs;

import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.servicelevels.application.CheckDeadlines;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

@ApplicationScoped
@InModule("service-levels")
public class DeadlineJobs {

    private static final Logger LOG = Logger.getLogger(DeadlineJobs.class);

    private final CheckDeadlines checkDeadlines;

    DeadlineJobs(CheckDeadlines checkDeadlines) {
        this.checkDeadlines = checkDeadlines;
    }

    /** Every running clock, once a minute: warnings at 80 % and 100 % of each deadline. */
    @Scheduled(identity = "service-levels-check-deadlines", every = "${helpdesk.service-levels.check.every:1m}",
               delayed = "30s", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void checkDeadlines() {
        var checked = checkDeadlines.checkAll();
        LOG.debugf("Checked %d clocks", checked);
    }
}
