package com.example.helpdesk.tickets.adapters.storage;

import com.example.helpdesk.platform.observability.InModule;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Object;

/**
 * Removes files that have no record: the file is stored first, then its
 * record, and a crash between the two leaves a file behind. Files younger
 * than a day are left alone, because their upload may still be in progress.
 */
@ApplicationScoped
@InModule("tickets")
public class OrphanedFiles {

    private static final Logger LOG = Logger.getLogger(OrphanedFiles.class);
    private static final Duration GRACE = Duration.ofDays(1);

    private final S3Client s3;
    private final EntityManager entityManager;
    private final String bucket;
    private final Clock clock;

    OrphanedFiles(S3Client s3, @PersistenceUnit("tickets") EntityManager entityManager,
                  @ConfigProperty(name = "helpdesk.tickets.attachments.bucket") String bucket, Clock clock) {
        this.s3 = s3;
        this.entityManager = entityManager;
        this.bucket = bucket;
        this.clock = clock;
    }

    @Scheduled(identity = "tickets-orphaned-files", cron = "${helpdesk.tickets.orphaned-files.cron:0 40 2 * * ?}")
    void removeOrphanedFiles() {
        var cutoff = clock.instant().minus(GRACE);
        var removed = 0;
        for (var page : s3.listObjectsV2Paginator(request -> request.bucket(bucket))) {
            var old = page.contents().stream()
                    .filter(object -> object.lastModified().isBefore(cutoff))
                    .map(S3Object::key)
                    .toList();
            if (old.isEmpty()) {
                continue;
            }
            var known = QuarkusTransaction.requiringNew().call(() -> new HashSet<>(stored(old)));
            for (var key : old) {
                if (!known.contains(key)) {
                    s3.deleteObject(request -> request.bucket(bucket).key(key));
                    removed++;
                }
            }
        }
        LOG.infof("Removed %d orphaned attachment files", removed);
    }

    @SuppressWarnings("unchecked")
    private List<String> stored(List<String> keys) {
        return entityManager.createNativeQuery("select storage_key from attachments where storage_key in (:keys)", String.class)
                .setParameter("keys", keys)
                .getResultList();
    }
}
