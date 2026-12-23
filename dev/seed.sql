-- Demo data for local development only. Every account has the password "demo-lozinka". Safe to run again.
SET NAMES utf8mb4;

INSERT IGNORE INTO doctors (id, first_name, last_name, email, password, specialization, years_of_experience, bio,
                            active, deleted, admin, created_at)
VALUES (1, 'Nenad', 'Demo', 'admin@demo.local', '$2a$10$btPuJZtMC3xOyFjCkszuBuvt35ftre9YDrZ5JlNnPoTQcfUEe56wa',
        'Protetika', 25, 'Demo nalog: doktor i administrator.', 1, 0, 1, UTC_TIMESTAMP(6)),
       (2, 'Tanja', 'Demo', 'doktor@demo.local', '$2a$10$btPuJZtMC3xOyFjCkszuBuvt35ftre9YDrZ5JlNnPoTQcfUEe56wa',
        'Protetika,Ortodoncija', 12, 'Demo nalog: doktor.', 1, 0, 0, UTC_TIMESTAMP(6));

INSERT IGNORE INTO patients (id, phone, email, password, first_name, last_name, active, deleted, email_verified,
                             phone_verified, created_at)
VALUES (1, '0640000001', 'pacijent@demo.local', '$2a$10$btPuJZtMC3xOyFjCkszuBuvt35ftre9YDrZ5JlNnPoTQcfUEe56wa',
        'Petar', 'Demo', 1, 0, 0, 1, UTC_TIMESTAMP(6));

INSERT IGNORE INTO services (id, name, description, duration_minutes, price, specialization, active, deleted, created_at)
VALUES (1, 'Konsultacija', 'Pregled i plan terapije.', 30, 2000, 'Protetika', 1, 0, UTC_TIMESTAMP(6)),
       (2, 'Keramička krunica', 'Priprema zuba i uzimanje otiska.', 60, 15000, 'Protetika', 1, 0, UTC_TIMESTAMP(6)),
       (3, 'Kontrola aparatića', 'Redovna kontrola.', 30, 3000, 'Ortodoncija', 1, 0, UTC_TIMESTAMP(6));

INSERT IGNORE INTO doctor_working_hours (doctor_id, day_of_week, start_time, end_time, break_start, break_end)
SELECT d.id, w.day_of_week, '08:00', IF(w.day_of_week = 6, '12:00', '16:00'),
       IF(w.day_of_week = 6, NULL, '12:00'), IF(w.day_of_week = 6, NULL, '12:30')
FROM (SELECT 1 AS id UNION SELECT 2) d
CROSS JOIN (SELECT 1 AS day_of_week UNION SELECT 2 UNION SELECT 3 UNION SELECT 4 UNION SELECT 5 UNION SELECT 6) w;
