package com.example.helpdesk.tickets.adapters.rest;

import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.kernel.Permissions;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.platform.rest.ETags;
import com.example.helpdesk.platform.rest.Problems;
import com.example.helpdesk.tickets.adapters.storage.FileTypes;
import com.example.helpdesk.tickets.adapters.storage.MalwareScanner;
import com.example.helpdesk.tickets.application.AddAttachment;
import com.example.helpdesk.tickets.application.AddAttachmentOutcome;
import com.example.helpdesk.tickets.application.Attachments.IncomingFile;
import com.example.helpdesk.tickets.application.GetAttachmentLink;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketState;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.headers.Header;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.multipart.FileUpload;

/**
 * Files on tickets. An upload passes the checks in order: the format here,
 * the malware scan, the business rules in the use case; only then is the
 * file stored, and then its record. Downloads are short-lived links to the
 * storage, never streamed through the application.
 */
@Path("/api/tickets/{number}/attachments")
@Tag(name = "Frontend")
@InModule("tickets")
public class AttachmentResource {

    static final long MAX_SIZE = 20L * 1024 * 1024;

    private final AddAttachment addAttachment;
    private final GetAttachmentLink getAttachmentLink;
    private final MalwareScanner scanner;
    private final TicketActors actors;

    AttachmentResource(AddAttachment addAttachment, GetAttachmentLink getAttachmentLink, MalwareScanner scanner,
                       TicketActors actors) {
        this.addAttachment = addAttachment;
        this.getAttachmentLink = getAttachmentLink;
        this.scanner = scanner;
        this.actors = actors;
    }

    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Produces(MediaType.APPLICATION_JSON)
    @RolesAllowed(Permissions.COMMENT_ON_TICKETS)
    @Operation(summary = "Add a file to a ticket: an image, a PDF, or a text file of up to 20 MB")
    @APIResponse(responseCode = "201", description = "The file was added; the new version is in the ETag",
            headers = {@Header(name = "Location", description = "The address for downloading the file",
                               schema = @Schema(type = SchemaType.STRING)),
                       @Header(name = "ETag", description = "The ticket's new version",
                               schema = @Schema(type = SchemaType.STRING))})
    public Response attach(@PathParam("number") TicketNumber number, @RestForm("file") FileUpload file) throws IOException {
        if (file == null) {
            return Problems.malformed(List.of(new Violation("file", "file.missing", "The file is missing.")));
        }
        if (file.size() > MAX_SIZE) {
            return Problems.malformed(List.of(new Violation("file", "file.too-large", "A file may have up to 20 MB.")));
        }
        var path = file.uploadedFile();
        var type = FileTypes.detect(path);
        if (type.isEmpty()) {
            return Problems.malformed(List.of(new Violation("file", "file.type",
                    "Only images (PNG, JPEG, GIF), PDF files, and text files can be added.")));
        }
        if (!scanner.isClean(path)) {
            return Problems.invalid(List.of(new Violation("file", "file.rejected",
                    "The file was rejected by the malware scan.")));
        }
        var incoming = new IncomingFile(displayName(file.fileName()), type.get(), file.size(), sha256(path), path);
        return switch (addAttachment.add(number, incoming, actors.current(Channel.WEB))) {
            case AddAttachmentOutcome.Added(TicketNumber n, String key, long version) -> Response
                    .created(URI.create("/api/tickets/" + n.value() + "/attachments/" + key))
                    .tag(ETags.of(version))
                    .build();
            case AddAttachmentOutcome.NotFound(TicketNumber n) -> TicketProblems.notFound(n);
            case AddAttachmentOutcome.NotAllowed(String reason) -> Problems.notAllowed(reason);
            case AddAttachmentOutcome.NotOpen(TicketNumber n, TicketState state) -> TicketProblems.notOpen(n, state);
            case AddAttachmentOutcome.LimitReached(TicketNumber n, int limit) ->
                    TicketProblems.attachmentLimitReached(n, limit);
            case AddAttachmentOutcome.Conflict(TicketNumber n) -> TicketProblems.changedInTheMeantime(n);
        };
    }

    @GET
    @Path("/{key: .+}")
    @RolesAllowed(Permissions.READ_TICKETS)
    @Operation(summary = "Download a file: redirects to a link that works for five minutes")
    @APIResponse(responseCode = "303", description = "A link to the file in the storage",
            headers = @Header(name = "Location", description = "The link, which works for five minutes",
                    schema = @Schema(type = SchemaType.STRING)))
    public Response download(@PathParam("number") TicketNumber number, @PathParam("key") String key) {
        return getAttachmentLink.linkTo(number, key, actors.current(Channel.WEB))
                .map(link -> Response.seeOther(link).build())
                .orElseGet(() -> Problems.notFound("attachment-not-found",
                        "Ticket " + number.value() + " has no such file that you may see."));
    }

    /** The name without any path the browser sent, for showing it; the key never contains it. */
    static String displayName(String fileName) {
        var name = fileName == null ? "" : fileName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).strip();
        name = name.chars().filter(c -> !Character.isISOControl(c))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
        if (name.isEmpty()) {
            return "attachment";
        }
        return name.length() > 200 ? name.substring(0, 200) : name;
    }

    private static String sha256(java.nio.file.Path path) {
        try (var in = new DigestInputStream(Files.newInputStream(path), MessageDigest.getInstance("SHA-256"))) {
            in.transferTo(OutputStream.nullOutputStream());
            return HexFormat.of().formatHex(in.getMessageDigest().digest());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
