-- Double-booking backstop: one active appointment per doctor and start time.
-- Double bookings made before this migration must not block it or be deleted. Every one but the first is
-- exempted, and only for its current start time: once it is moved or cancelled the rule applies to it too.
ALTER TABLE appointments ADD COLUMN legacy_conflict_start datetime(6) NULL;

UPDATE appointments later
JOIN (SELECT doctor_id, start_date_time, MIN(id) AS first_id
      FROM appointments
      WHERE status IN ('SCHEDULED', 'CONFIRMED')
      GROUP BY doctor_id, start_date_time
      HAVING COUNT(*) > 1) booked
  ON booked.doctor_id = later.doctor_id
 AND booked.start_date_time = later.start_date_time
 AND booked.first_id <> later.id
SET later.legacy_conflict_start = later.start_date_time
WHERE later.status IN ('SCHEDULED', 'CONFIRMED');

-- NULL for inactive appointments, and a unique index ignores NULLs, so a cancelled slot can be booked again.
ALTER TABLE appointments ADD COLUMN active_slot_start datetime(6)
    GENERATED ALWAYS AS (
        CASE WHEN status IN ('SCHEDULED', 'CONFIRMED') AND NOT (legacy_conflict_start <=> start_date_time)
             THEN start_date_time END) STORED;

CREATE UNIQUE INDEX uk_appointments_active_slot ON appointments (doctor_id, active_slot_start);
CREATE INDEX ix_appointments_doctor_start ON appointments (doctor_id, start_date_time);
CREATE INDEX ix_appointments_patient_start ON appointments (patient_id, start_date_time);
CREATE INDEX ix_appointments_status_end ON appointments (status, end_date_time);

-- One row per doctor and day. The newest row wins; older duplicates are kept in an archive table.
CREATE TABLE doctor_working_hours_archive AS
SELECT older.*
FROM doctor_working_hours older
WHERE EXISTS (SELECT 1 FROM doctor_working_hours newer
              WHERE newer.doctor_id = older.doctor_id
                AND newer.day_of_week = older.day_of_week
                AND newer.id > older.id);

DELETE FROM doctor_working_hours WHERE id IN (SELECT id FROM doctor_working_hours_archive);
CREATE UNIQUE INDEX uk_working_hours_doctor_day ON doctor_working_hours (doctor_id, day_of_week);

CREATE TABLE time_off (
  id              bigint       NOT NULL AUTO_INCREMENT,
  doctor_id       bigint       NULL COMMENT 'NULL closes the whole clinic',
  start_date_time datetime(6)  NOT NULL,
  end_date_time   datetime(6)  NOT NULL,
  reason          varchar(255) NULL,
  created_at      datetime(6)  NOT NULL,
  PRIMARY KEY (id),
  KEY ix_time_off_doctor_start (doctor_id, start_date_time),
  CONSTRAINT fk_time_off_doctor FOREIGN KEY (doctor_id) REFERENCES doctors (id),
  CONSTRAINT ck_time_off_period CHECK (end_date_time > start_date_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE appointment_history (
  id              bigint       NOT NULL AUTO_INCREMENT,
  appointment_id  bigint       NOT NULL,
  action          varchar(20)  NOT NULL,
  from_status     varchar(20)  NULL,
  to_status       varchar(20)  NOT NULL,
  previous_start  datetime(6)  NULL,
  start_date_time datetime(6)  NOT NULL,
  actor_role      varchar(20)  NOT NULL,
  actor_id        bigint       NULL,
  reason          varchar(255) NULL,
  occurred_at     datetime(6)  NOT NULL COMMENT 'UTC',
  PRIMARY KEY (id),
  KEY ix_appointment_history_appointment (appointment_id, id),
  CONSTRAINT fk_appointment_history_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Walk-in patients have no email. They were given an invented one at a domain that belongs to a stranger.
ALTER TABLE patients MODIFY email varchar(255) NULL;
UPDATE patients SET email = NULL WHERE email = CONCAT(phone, '@temp.com');
