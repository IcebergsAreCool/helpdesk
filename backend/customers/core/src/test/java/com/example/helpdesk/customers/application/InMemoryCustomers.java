package com.example.helpdesk.customers.application;

import com.example.helpdesk.customers.domain.Customer;
import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.CustomerId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryCustomers implements Customers {

    private final Map<CustomerId, Customer> stored = new LinkedHashMap<>();

    @Override
    public List<Customer> all() {
        return stored.values().stream().map(InMemoryCustomers::copy).toList();
    }

    @Override
    public Optional<Customer> byId(CustomerId id) {
        return Optional.ofNullable(stored.get(id)).map(InMemoryCustomers::copy);
    }

    @Override
    public void add(Customer customer) {
        stored.put(customer.id(), copy(customer));
    }

    @Override
    public long update(Customer customer) {
        var current = stored.get(customer.id());
        if (current == null || current.version() != customer.version()) {
            throw new ConcurrentChange();
        }
        var version = customer.version() + 1;
        stored.put(customer.id(), Customer.restore(customer.id(), customer.name(), customer.contract(),
                customer.contacts(), version));
        return version;
    }

    private static Customer copy(Customer c) {
        return Customer.restore(c.id(), c.name(), c.contract(), c.contacts(), c.version());
    }
}
