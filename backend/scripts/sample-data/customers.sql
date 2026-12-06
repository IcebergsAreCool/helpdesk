-- Invented customers with their contracts and contacts.
set search_path = customers;

insert into customers (id, name, level, zone, opens, closes, working_days, holidays, targets, version) values
    ('acme', 'ACME Corporation', 'PREMIUM', 'Europe/Berlin', '08:00', '18:00',
     '{MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY}', '{2026-12-25,2026-12-26}',
     '{"CRITICAL": {"response": "PT1H", "resolution": "PT4H"}, "HIGH": {"response": "PT2H", "resolution": "PT8H"},
       "NORMAL": {"response": "PT4H", "resolution": "P2D"}, "LOW": {"response": "P1D", "resolution": "P5D"}}', 3),
    ('globex', 'Globex', 'STANDARD', 'Europe/Vienna', '09:00', '17:00',
     '{MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY}', '{}',
     '{"HIGH": {"response": "PT4H", "resolution": "P1D"}, "NORMAL": {"response": "PT8H", "resolution": "P3D"},
       "LOW": {"response": "P2D", "resolution": "P10D"}}', 1);

insert into contacts (user_id, customer_id, position, name, email) values
    ('contact-acme', 'acme', 0, 'Alex Example', 'alex@acme.example'),
    ('contact-acme-2', 'acme', 1, 'Sam Example', 'sam@acme.example'),
    ('contact-globex', 'globex', 0, 'Kim Example', 'kim@globex.example');
