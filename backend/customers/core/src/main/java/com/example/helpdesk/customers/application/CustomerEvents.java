package com.example.helpdesk.customers.application;

import com.example.helpdesk.customers.domain.CustomerEvent;
import java.util.List;

public interface CustomerEvents {
    void publish(List<CustomerEvent> events);
}
