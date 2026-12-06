package com.example.helpdesk.customers.application;

import com.example.helpdesk.customers.application.MaintainCustomers.Outcome.Conflict;
import com.example.helpdesk.customers.application.MaintainCustomers.Outcome.Done;
import com.example.helpdesk.customers.application.MaintainCustomers.Outcome.NotAllowed;
import com.example.helpdesk.customers.application.MaintainCustomers.Outcome.NotFound;
import com.example.helpdesk.customers.application.MaintainCustomers.Outcome.Rejected;
import com.example.helpdesk.customers.domain.Contact;
import com.example.helpdesk.customers.domain.Contract;
import com.example.helpdesk.customers.domain.ContractLevel;
import com.example.helpdesk.customers.domain.Customer;
import com.example.helpdesk.customers.domain.EmailAddress;
import com.example.helpdesk.customers.domain.Priority;
import com.example.helpdesk.customers.domain.SupportHours;
import com.example.helpdesk.customers.domain.Targets;
import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.InvalidValue;
import com.example.helpdesk.kernel.Permission;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.kernel.Values;
import com.example.helpdesk.kernel.Violation;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class MaintainCustomersService implements MaintainCustomers {

    private final Customers customers;
    private final CustomerEvents events;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public MaintainCustomersService(Customers customers, CustomerEvents events, UnitOfWork unitOfWork, Clock clock) {
        this.customers = customers;
        this.events = events;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public List<Customer> list(Actor actor) {
        return actor.may(Permission.MAINTAIN_CONTRACTS) ? unitOfWork.inTransaction(customers::all) : List.of();
    }

    @Override
    public Optional<Customer> get(String id, Actor actor) {
        if (!actor.may(Permission.MAINTAIN_CONTRACTS)) {
            return Optional.empty();
        }
        return parseId(id).flatMap(customerId -> unitOfWork.inTransaction(() -> customers.byId(customerId)));
    }

    @Override
    public Outcome register(String id, String name, ContractInput input, Actor actor) {
        if (!actor.may(Permission.MAINTAIN_CONTRACTS)) {
            return notAllowed();
        }
        var violations = new ArrayList<Violation>();
        var customerId = Values.parse("id", id, CustomerId::new, violations);
        var contract = contract(input, violations);
        if (name == null || name.isBlank() || name.strip().length() > 200) {
            violations.add(new Violation("name", "name.length", "A name has between 1 and 200 characters."));
        }
        if (!violations.isEmpty()) {
            return new Rejected(List.copyOf(violations));
        }
        return unitOfWork.inTransaction(() -> {
            if (customers.byId(customerId.get()).isPresent()) {
                return new Rejected(List.of(new Violation("id", "customer.exists", "The customer exists already.")));
            }
            var customer = Customer.register(customerId.get(), name, contract.get(), clock.instant());
            customers.add(customer);
            events.publish(customer.pullEvents());
            return new Done(customer);
        });
    }

    @Override
    public Outcome changeContract(String id, ContractInput input, Actor actor) {
        var violations = new ArrayList<Violation>();
        var contract = contract(input, violations);
        return change(id, actor, violations, customer -> customer.changeContract(contract.orElseThrow(), clock.instant()));
    }

    @Override
    public Outcome addContact(String id, String user, String name, String email, Actor actor) {
        var violations = new ArrayList<Violation>();
        var userId = Values.parse("user", user, UserId::new, violations);
        var address = Values.parse("email", email, EmailAddress::new, violations);
        if (name == null || name.isBlank()) {
            violations.add(new Violation("name", "name.missing", "The name is missing."));
        }
        return change(id, actor, violations,
                customer -> customer.addContact(new Contact(userId.orElseThrow(), name, address.orElseThrow())));
    }

    @Override
    public Outcome eraseContact(String id, String user, Actor actor) {
        var violations = new ArrayList<Violation>();
        var userId = Values.parse("user", user, UserId::new, violations);
        return change(id, actor, violations, customer -> customer.eraseContact(userId.orElseThrow(), clock.instant()));
    }

    private Outcome change(String id, Actor actor, List<Violation> violations, Consumer<Customer> change) {
        if (!actor.may(Permission.MAINTAIN_CONTRACTS)) {
            return notAllowed();
        }
        var customerId = parseId(id);
        if (customerId.isEmpty()) {
            return new NotFound(id);
        }
        try {
            return unitOfWork.inTransaction(() -> {
                var found = customers.byId(customerId.get());
                if (found.isEmpty()) {
                    return new NotFound(id);
                }
                if (!violations.isEmpty()) {
                    return new Rejected(List.copyOf(violations));
                }
                var customer = found.get();
                try {
                    change.accept(customer);
                } catch (InvalidValue invalid) {
                    return new Rejected(List.of(new Violation("customer", invalid.code(), invalid.getMessage())));
                }
                customers.update(customer);
                events.publish(customer.pullEvents());
                return new Done(customers.byId(customer.id()).orElseThrow());
            });
        } catch (ConcurrentChange conflict) {
            return new Conflict(id);
        }
    }

    private static Optional<CustomerId> parseId(String id) {
        try {
            return Optional.of(new CustomerId(id));
        } catch (InvalidValue | NullPointerException e) {
            return Optional.empty();
        }
    }

    private static NotAllowed notAllowed() {
        return new NotAllowed("Only a contract administrator may maintain customers.");
    }

    private static Optional<Contract> contract(ContractInput input, List<Violation> violations) {
        if (input == null) {
            violations.add(new Violation("contract", "contract.missing", "The contract is missing."));
            return Optional.empty();
        }
        var level = Values.parse("contract.level", input.level(), ContractLevel::parse, violations);
        var zone = Values.parse("contract.zone", input.zone(), text -> parse(text, ZoneId::of, "zone.unknown"), violations);
        var opens = Values.parse("contract.opens", input.opens(), text -> parse(text, LocalTime::parse, "time.format"), violations);
        var closes = Values.parse("contract.closes", input.closes(), text -> parse(text, LocalTime::parse, "time.format"), violations);
        Set<DayOfWeek> days = input.workingDays() == null ? Set.of() : input.workingDays().stream()
                .map(day -> Values.parse("contract.workingDays", day, text -> parse(text.toUpperCase(Locale.ROOT), DayOfWeek::valueOf, "day.unknown"), violations))
                .flatMap(Optional::stream).collect(Collectors.toSet());
        Set<LocalDate> holidays = input.holidays() == null ? Set.of() : input.holidays().stream()
                .map(day -> Values.parse("contract.holidays", day, text -> parse(text, LocalDate::parse, "date.format"), violations))
                .flatMap(Optional::stream).collect(Collectors.toSet());
        var targets = new EnumMap<Priority, Targets>(Priority.class);
        if (input.targets() != null) {
            input.targets().forEach((priority, given) -> {
                var parsedPriority = Values.parse("contract.targets", priority, Priority::parse, violations);
                var response = Values.parse("contract.targets." + priority + ".response", given.response(),
                        text -> parse(text, Duration::parse, "duration.format"), violations);
                var resolution = Values.parse("contract.targets." + priority + ".resolution", given.resolution(),
                        text -> parse(text, Duration::parse, "duration.format"), violations);
                if (parsedPriority.isPresent() && response.isPresent() && resolution.isPresent()) {
                    try {
                        targets.put(parsedPriority.get(), new Targets(response.get(), resolution.get()));
                    } catch (InvalidValue invalid) {
                        violations.add(new Violation("contract.targets." + priority, invalid.code(), invalid.getMessage()));
                    }
                }
            });
        }
        if (level.isEmpty() || zone.isEmpty() || opens.isEmpty() || closes.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new Contract(level.get(),
                    new SupportHours(zone.get(), opens.get(), closes.get(), days, holidays), targets));
        } catch (InvalidValue invalid) {
            violations.add(new Violation("contract", invalid.code(), invalid.getMessage()));
            return Optional.empty();
        }
    }

    private static <T> T parse(String text, Function<String, T> parser, String code) {
        try {
            return parser.apply(text.strip());
        } catch (DateTimeException | IllegalArgumentException e) {
            if (e instanceof InvalidValue invalid) {
                throw invalid;
            }
            throw new InvalidValue(code, "'" + text + "' is not valid here.");
        }
    }
}
