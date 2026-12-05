package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.servicelevels.domain.ServiceLevelEvent;
import java.util.List;

public interface ServiceLevelEvents {
    void publish(List<ServiceLevelEvent> events);
}
