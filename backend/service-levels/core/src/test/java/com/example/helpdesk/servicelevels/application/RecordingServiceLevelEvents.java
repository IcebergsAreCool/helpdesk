package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.servicelevels.domain.ServiceLevelEvent;
import java.util.ArrayList;
import java.util.List;

public final class RecordingServiceLevelEvents implements ServiceLevelEvents {

    private final List<ServiceLevelEvent> published = new ArrayList<>();

    @Override
    public void publish(List<ServiceLevelEvent> events) {
        published.addAll(events);
    }

    public List<ServiceLevelEvent> published() {
        return List.copyOf(published);
    }
}
