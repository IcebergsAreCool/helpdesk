package com.example.helpdesk.servicelevels.domain;

import com.example.helpdesk.kernel.TicketId;

public sealed interface ServiceLevelEvent permits DeadlineAtRisk, DeadlineMissed {
    TicketId ticket();
}
