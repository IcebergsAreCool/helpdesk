package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;

/** Stores the files of tickets, and hands out short-lived links to them. */
public interface Attachments {

    StoredFile store(TicketId ticket, IncomingFile file);

    URI downloadLink(StoredFile file, Duration validFor);

    /** A file that the adapter received, checked, and wrote to a temporary file. */
    record IncomingFile(String name, String type, long size, String sha256, Path path) {}

    /** A file in the storage, with the data that goes into the database. */
    record StoredFile(String key, String name, String type, long size, String sha256) {}
}
