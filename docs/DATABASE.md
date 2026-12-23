# Database

MySQL 8, managed by [Flyway migrations](../dental-clinic/dental-clinic/src/main/resources/db/migration). Descriptive
columns are omitted here.

```mermaid
erDiagram
    doctors ||--o{ appointments : treats
    patients ||--o{ appointments : books
    services ||--o{ appointments : "is performed in"
    appointments ||--o{ appointment_history : "is recorded in"
    appointments |o--o| doctor_reviews : "is rated by"
    doctors ||--o{ doctor_reviews : receives
    patients ||--o{ doctor_reviews : writes
    doctors ||--o{ doctor_working_hours : works
    doctors |o--o{ time_off : "is absent (none: clinic closed)"
    patients |o--o{ refresh_tokens : has
    doctors |o--o{ refresh_tokens : has
    patients |o--o{ password_reset_tokens : requests
    doctors |o--o{ password_reset_tokens : requests

    appointments {
        bigint id PK
        bigint doctor_id FK
        bigint patient_id FK
        bigint service_id FK
        datetime start_date_time "clinic time"
        datetime end_date_time "clinic time"
        enum status
        datetime active_slot_start "generated, unique per doctor"
    }
    appointment_history {
        bigint appointment_id FK
        varchar action
        varchar from_status
        varchar to_status
        varchar actor_role
        datetime occurred_at "UTC"
    }
    patients {
        bigint id PK
        varchar phone UK
        varchar email UK "NULL for walk-ins"
        varchar password "bcrypt"
        int phone_code_attempts
    }
    doctors {
        bigint id PK
        varchar email UK
        varchar password "bcrypt"
        varchar specialization "comma-separated"
        bit admin
    }
    doctor_working_hours {
        bigint doctor_id FK
        int day_of_week "unique per doctor"
        time start_time
        time break_start
    }
    time_off {
        bigint doctor_id FK "NULL closes the clinic"
        datetime start_date_time
        datetime end_date_time
    }
    refresh_tokens {
        varchar token UK "SHA-256"
        datetime rotated_at
    }
    notifications {
        varchar channel
        varchar status
        int attempts
        datetime next_attempt_at "UTC"
    }
    audit_log {
        varchar action
        varchar actor_role
        bigint actor_id
        datetime occurred_at "UTC"
    }
```

`notifications` and `audit_log` have no foreign keys on purpose: they must outlive what they describe. `nurses` stands
alone, and `doctor_working_hours_archive` holds duplicates replaced during the upgrade.

| Index | Serves |
|---|---|
| `uk_appointments_active_slot (doctor_id, active_slot_start)` | Last line against [double-booking](adr/0002-double-booking.md) |
| `ix_appointments_doctor_start` | Calendar of a doctor, availability check |
| `ix_appointments_patient_start` | Appointments of a patient, one visit per day |
| `ix_appointments_status_end` | Automatic completion |
| `ix_notifications_due (status, next_attempt_at)` | Picking the next messages |
