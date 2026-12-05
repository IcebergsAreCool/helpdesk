package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class FakeAttachments implements Attachments {

    private final List<StoredFile> stored = new ArrayList<>();

    @Override
    public StoredFile store(TicketId ticket, IncomingFile file) {
        var storedFile = new StoredFile(ticket + "/" + UUID.randomUUID(), file.name(), file.type(), file.size(),
                file.sha256());
        stored.add(storedFile);
        return storedFile;
    }

    @Override
    public URI downloadLink(StoredFile file, Duration validFor) {
        return URI.create("https://storage.example.com/" + file.key() + "?valid=" + validFor.toSeconds());
    }

    public List<StoredFile> stored() {
        return List.copyOf(stored);
    }
}
