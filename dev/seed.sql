-- Demo data for local development only. Every account has the password "demo-lozinka". Safe to run again.
INSERT INTO doctors (id, first_name, last_name, email, password, specialization, years_of_experience, bio,
                     active, deleted, admin, created_at)
VALUES (1, 'Nenad', 'Demo', 'admin@demo.local', '$2a$10$btPuJZtMC3xOyFjCkszuBuvt35ftre9YDrZ5JlNnPoTQcfUEe56wa',
        'Protetika', 25, 'Demo nalog: doktor i administrator.', true, false, true, now() AT TIME ZONE 'UTC'),
       (2, 'Tanja', 'Demo', 'doktor@demo.local', '$2a$10$btPuJZtMC3xOyFjCkszuBuvt35ftre9YDrZ5JlNnPoTQcfUEe56wa',
        'Protetika,Ortodoncija', 12, 'Demo nalog: doktor.', true, false, false, now() AT TIME ZONE 'UTC')
ON CONFLICT DO NOTHING;

INSERT INTO patients (id, phone, email, password, first_name, last_name, active, deleted, email_verified,
                      phone_verified, created_at)
VALUES (1, '0640000001', 'pacijent@demo.local', '$2a$10$btPuJZtMC3xOyFjCkszuBuvt35ftre9YDrZ5JlNnPoTQcfUEe56wa',
        'Petar', 'Demo', true, false, false, true, now() AT TIME ZONE 'UTC')
ON CONFLICT DO NOTHING;

INSERT INTO services (id, name, description, duration_minutes, price, specialization, active, deleted, created_at)
VALUES (1, 'Konsultacija', 'Pregled i plan terapije.', 30, 2000, 'Protetika', true, false, now() AT TIME ZONE 'UTC'),
       (2, 'Keramička krunica', 'Priprema zuba i uzimanje otiska.', 60, 15000, 'Protetika', true, false, now() AT TIME ZONE 'UTC'),
       (3, 'Kontrola aparatića', 'Redovna kontrola.', 30, 3000, 'Ortodoncija', true, false, now() AT TIME ZONE 'UTC')
ON CONFLICT DO NOTHING;

INSERT INTO doctor_working_hours (doctor_id, day_of_week, start_time, end_time, break_start, break_end)
SELECT doctor, day, '08:00', CASE day WHEN 6 THEN time '12:00' ELSE '16:00' END,
       CASE WHEN day < 6 THEN time '12:00' END, CASE WHEN day < 6 THEN time '12:30' END
FROM generate_series(1, 2) doctor, generate_series(1, 6) day
ON CONFLICT DO NOTHING;

-- The rows above have fixed ids, so the next generated ones must start after them.
SELECT setval(pg_get_serial_sequence('doctors', 'id'), (SELECT max(id) FROM doctors)),
       setval(pg_get_serial_sequence('patients', 'id'), (SELECT max(id) FROM patients)),
       setval(pg_get_serial_sequence('services', 'id'), (SELECT max(id) FROM services));
