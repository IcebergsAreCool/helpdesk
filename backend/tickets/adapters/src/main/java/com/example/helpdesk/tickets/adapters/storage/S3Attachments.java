package com.example.helpdesk.tickets.adapters.storage;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.observability.ErrorCodes;
import com.example.helpdesk.tickets.application.Attachments;
import jakarta.enterprise.context.ApplicationScoped;
import java.net.URI;
import java.time.Duration;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

/** Attachments in the Tickets module's bucket of the S3-compatible object storage. */
@ApplicationScoped
class S3Attachments implements Attachments {

    private static final Logger LOG = Logger.getLogger(S3Attachments.class);

    private final S3Client s3;
    private final S3Presigner presigner;
    private final String bucket;

    S3Attachments(S3Client s3, S3Presigner presigner,
                  @ConfigProperty(name = "helpdesk.tickets.attachments.bucket") String bucket) {
        this.s3 = s3;
        this.presigner = presigner;
        this.bucket = bucket;
    }

    @Override
    public StoredFile store(TicketId ticket, IncomingFile file) {
        // a random part rather than the file name: no collisions, and no guessing
        var key = ticket.value() + "/" + UUID.randomUUID();
        try {
            s3.putObject(PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .contentType(file.type())
                            .build(),
                    RequestBody.fromFile(file.path()));
        } catch (SdkClientException e) {
            ErrorCodes.error(LOG, ErrorCodes.STORAGE_UNAVAILABLE, e, "Cannot store a file for ticket %s", ticket);
            throw e;
        }
        return new StoredFile(key, file.name(), file.type(), file.size(), file.sha256());
    }

    @Override
    public URI downloadLink(StoredFile file, Duration validFor) {
        var request = GetObjectPresignRequest.builder()
                .signatureDuration(validFor)
                .getObjectRequest(get -> get.bucket(bucket).key(file.key())
                        .responseContentDisposition("attachment; filename=\"" + safeName(file.name()) + "\"")
                        .responseContentType(file.type()))
                .build();
        return URI.create(presigner.presignGetObject(request).url().toString());
    }

    /** A file name that cannot break out of the header: letters, digits, dots, dashes, and underscores. */
    static String safeName(String name) {
        var safe = name.replaceAll("[^A-Za-z0-9._-]", "_");
        return safe.isBlank() ? "attachment" : safe;
    }
}
