package com.example.helpdesk.customers.domain;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.InvalidValue;
import com.example.helpdesk.kernel.UserId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** A customer organization with its contract and contacts. Mostly data; its one important event is ContractChanged. */
public final class Customer {

    private final CustomerId id;
    private final String name;
    private Contract contract;
    private final List<Contact> contacts;
    private final long version;
    private final List<CustomerEvent> newEvents = new ArrayList<>();

    private Customer(CustomerId id, String name, Contract contract, List<Contact> contacts, long version) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name").strip();
        if (this.name.isEmpty() || this.name.length() > 200) {
            throw new InvalidValue("name.length", "A name has between 1 and 200 characters.");
        }
        this.contract = Objects.requireNonNull(contract, "contract");
        this.contacts = new ArrayList<>(contacts);
        this.version = version;
    }

    public static Customer register(CustomerId id, String name, Contract contract, Instant now) {
        var customer = new Customer(id, name, contract, List.of(), 0);
        customer.newEvents.add(new ContractChanged(id, contract, now));
        return customer;
    }

    public static Customer restore(CustomerId id, String name, Contract contract, List<Contact> contacts, long version) {
        return new Customer(id, name, contract, contacts, version);
    }

    public void changeContract(Contract newContract, Instant now) {
        if (newContract.equals(contract)) {
            return;
        }
        contract = newContract;
        newEvents.add(new ContractChanged(id, newContract, now));
    }

    public void addContact(Contact contact) {
        if (contacts.stream().anyMatch(existing -> existing.user().equals(contact.user()))) {
            throw new InvalidValue("contact.exists", "The contact belongs to this customer already.");
        }
        contacts.add(contact);
    }

    /** Removes the contact, and tells the other modules to remove the contact's personal data too. */
    public boolean eraseContact(UserId user, Instant now) {
        var removed = contacts.removeIf(contact -> contact.user().equals(user));
        if (removed) {
            newEvents.add(new ContactErased(id, user, now));
        }
        return removed;
    }

    public List<CustomerEvent> pullEvents() {
        var events = List.copyOf(newEvents);
        newEvents.clear();
        return events;
    }

    public CustomerId id() { return id; }
    public String name() { return name; }
    public Contract contract() { return contract; }
    public List<Contact> contacts() { return List.copyOf(contacts); }
    public long version() { return version; }
}
