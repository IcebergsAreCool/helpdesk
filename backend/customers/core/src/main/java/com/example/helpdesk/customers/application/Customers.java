package com.example.helpdesk.customers.application;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.customers.domain.Customer;
import java.util.List;
import java.util.Optional;

public interface Customers {
    List<Customer> all();
    Optional<Customer> byId(CustomerId id);
    void add(Customer customer);
    long update(Customer customer);   // may throw ConcurrentChange
}
