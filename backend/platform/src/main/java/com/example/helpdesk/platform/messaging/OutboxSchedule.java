package com.example.helpdesk.platform.messaging;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Instance;
import org.jboss.logging.Logger;

/**
 * Runs the outbox relay of every module. A module takes part by producing an
 * {@link OutboxRelay} bean. A failure in one module does not stop the others.
 */
@ApplicationScoped
public class OutboxSchedule {

    private static final Logger LOG = Logger.getLogger(OutboxSchedule.class);

    private final Instance<OutboxRelay> relays;

    OutboxSchedule(@Any Instance<OutboxRelay> relays) {
        this.relays = relays;
    }

    /**
     * Publishes what the modules wrote to their outboxes. The first run waits
     * until the messaging channels are connected, which happens during startup.
     */
    @Scheduled(identity = "outbox-relay", every = "${helpdesk.outbox.interval:1s}",
               delayed = "${helpdesk.outbox.delay:5s}",
               concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void relay() {
        for (var relay : relays.handles()) {
            try {
                relay.get().relay();
            } catch (RuntimeException e) {
                // The relay logs its failures with an error code; the next run tries again.
                LOG.debugf(e, "The outbox relay of a module failed");
            }
        }
    }

    @Scheduled(identity = "outbox-cleanup", cron = "${helpdesk.outbox.cleanup:0 15 3 * * ?}")
    void cleanUp() {
        for (var relay : relays) {
            LOG.infof("Deleted %d published outbox entries of module %s", relay.cleanUp(), relay.module());
        }
    }
}
