package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TicketId;
import java.time.Duration;
import java.util.Optional;

public interface GetServiceLevel {

    /** The business time used and the targets of a ticket, or empty if the actor may not see it. */
    Optional<ServiceLevelView> get(TicketId ticket, Actor actor);

    record ServiceLevelView(String priority, boolean running, boolean paused, Duration used,
                            Optional<Duration> responseTarget, Optional<Duration> resolutionTarget,
                            boolean responded) {}
}
