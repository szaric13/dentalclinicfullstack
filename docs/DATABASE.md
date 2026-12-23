# Database

PostgreSQL 17, managed by [Flyway migrations](../dental-clinic/dental-clinic/src/main/resources/db/migration). Descriptive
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
        timestamp start_date_time "clinic time"
        timestamp end_date_time "clinic time"
        varchar status
    }
    appointment_history {
        bigint appointment_id FK
        varchar action
        varchar from_status
        varchar to_status
        varchar actor_role
        timestamp occurred_at "UTC"
    }
    patients {
        bigint id PK
        varchar phone UK
        varchar email UK "ignores case; NULL for walk-ins"
        varchar password "bcrypt"
        int phone_code_attempts
    }
    doctors {
        bigint id PK
        varchar email UK
        varchar password "bcrypt"
        varchar specialization "comma-separated"
        boolean admin
    }
    doctor_working_hours {
        bigint doctor_id FK
        int day_of_week "unique per doctor"
        time start_time
        time break_start
    }
    time_off {
        bigint doctor_id FK "NULL closes the clinic"
        timestamp start_date_time
        timestamp end_date_time
    }
    refresh_tokens {
        varchar token UK "SHA-256"
        timestamp rotated_at
    }
    notifications {
        varchar channel
        varchar status
        int attempts
        timestamp next_attempt_at "UTC"
    }
    audit_log {
        varchar action
        varchar actor_role
        bigint actor_id
        timestamp occurred_at "UTC"
    }
```

`notifications` and `audit_log` have no foreign keys on purpose: they must outlive what they describe. `nurses` stands
alone.

| Index or constraint | Serves |
|---|---|
| `ex_appointments_no_overlap` (GiST on doctor and time range, active only) | Last line against [double-booking](adr/0002-double-booking.md) |
| `ix_appointments_doctor_start` | Calendar of a doctor |
| `ix_appointments_patient_start` | Appointments of a patient, one visit per day |
| `ix_appointments_active_end` (active only) | Automatic completion |
| `ix_notifications_due` (pending only) | Picking the next messages |
