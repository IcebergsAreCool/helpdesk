package com.example.helpdesk.customers.adapters.persistence;

import com.example.helpdesk.customers.application.Customers;
import com.example.helpdesk.customers.domain.Customer;
import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.CustomerId;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.OptimisticLockException;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
class JpaCustomers implements Customers {

    @Override
    public List<Customer> all() {
        return CustomerEntity.<CustomerEntity>listAll(Sort.by("name")).stream()
                .map(CustomerMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Customer> byId(CustomerId id) {
        return CustomerEntity.<CustomerEntity>findByIdOptional(id.value()).map(CustomerMapper::toDomain);
    }

    @Override
    public void add(Customer customer) {
        var entity = new CustomerEntity();
        CustomerMapper.copy(customer, entity);
        entity.persist();
    }

    @Override
    public long update(Customer customer) {
        CustomerEntity entity = CustomerEntity.findById(customer.id().value());
        if (entity.version != customer.version()) {
            throw new ConcurrentChange();
        }
        CustomerMapper.copy(customer, entity);
        try {
            CustomerEntity.flush();
        } catch (OptimisticLockException e) {
            throw new ConcurrentChange();
        }
        return entity.version;
    }
}
