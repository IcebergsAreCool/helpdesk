-- Customers, their contracts, and their contacts.

create table customers (
    id            text        primary key,
    name          text        not null,
    level         text        not null,
    zone          text        not null,
    opens         time        not null,
    closes        time        not null,
    working_days  text[]      not null,
    holidays      date[]      not null,
    targets       jsonb       not null,
    version       bigint      not null
);

create table contacts (
    user_id       text        primary key,
    customer_id   text        not null references customers (id),
    position      integer     not null,
    name          text        not null,
    email         text        not null
);

create index contacts_by_customer on contacts (customer_id);
