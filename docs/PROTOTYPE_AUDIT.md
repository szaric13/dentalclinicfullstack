# Audit of the prototype

Audited at commit `1cfcb62`, when the database was still MySQL. Everything below describes the system **before** the
refactoring; [the last section](#7-what-fixed-it) says what was done about it.

**Method.** All backend code and the frontend API layer were read, then the unmodified application was
built and run against MySQL 8.0 and probed over HTTP. Findings marked **[reproduced]** were observed
at runtime, not inferred from the code.

## 1. Verdict

The feature set is real and the frontend is decent, but the backend is not safe to operate with patient
data. It leaks credentials publicly, double-books under load, and has no working automated tests.

| Area | State |
|---|---|
| Automated tests | Do not compile, so none run |
| CI | Workflow is in a directory GitHub ignores; it has never executed (0 runs) |
| Scheduling integrity | Double-booking reproduced, both sequentially and concurrently |
| Data exposure | Password hashes and patient PII on unauthenticated endpoints |
| Schema management | `ddl-auto=update`, no migrations |
| Notifications | Disabled in code (commented out); SMS is a `println` |

## 2. Verified stack

| Assumed | Actual |
|---|---|
| Java 21, Spring Boot, Security, JWT, JPA, MySQL, Docker, JUnit | Confirmed: Boot 4.0.6, Security 7, Hibernate 7, jjwt 0.12.6 |
| React | React **18.3** + Vite 6 (the README says 19) |
| Twilio / email | Dependencies present, but never called for appointments |

README claims with no code behind them: administrator role, holiday management, revenue dashboard,
Thymeleaf templates, "30+ automated tests" that pass, CI that runs on each change.

## 3. Structure

```
Dockerfile                          frontend + backend in one image (used for deployment)
dentafront/dental-clinic-app        React SPA
dental-clinic/dental-clinic         Spring Boot API
  controller/ service/ repository/ model/ dto/ security/ config/
```

Package-by-layer, single Maven module. Controllers hold business logic: `AuthController` (303 lines)
generates codes, encodes passwords and mutates entities. JPA entities are returned as JSON.
All errors are `RuntimeException`, and controllers catch them individually, so response shapes vary
(plain string, `{error}`, or Spring's default 500 body).

## 4. Findings

### Critical

| # | Finding | Evidence |
|---|---|---|
| C1 | **Unauthenticated disclosure of patient data.** `GET /api/reviews/doctors/{id}` serialises `DoctorReview → Patient`, including bcrypt hash, phone, email, date of birth and medical notes | [reproduced] |
| C2 | **Unauthenticated disclosure of doctor password hashes** through `GET /api/public/doctors` | [reproduced] |
| C3 | **Concurrent double-booking.** 20 parallel requests for one slot created **10 appointments**. Check-then-insert with no lock and no constraint | [reproduced] |
| C4 | **Confirmed appointments do not block their slot.** Availability only considers `SCHEDULED`, so once a doctor confirms, the slot is offered again | [reproduced] |
| C5 | **Any doctor can deactivate any other doctor** through `DELETE /api/doctor/{id}` | [reproduced] |
| C6 | **Known default credentials.** Walk-in patients get the password `temp123` with a verified phone, so anyone who knows the number can log in. Placeholder doctor accounts are given `doktor123` at every startup | [reproduced] |
| C7 | **Account takeover by code guessing.** Reset codes have 6 digits, come from `java.util.Random` and allow unlimited attempts | [reproduced: 50 wrong attempts, then success] |

### High

| # | Finding | Evidence |
|---|---|---|
| H1 | Reschedule performs no checks: past dates, Sundays, 03:17 and occupied slots are accepted, and cancelled or completed appointments can be revived | [reproduced: moved to 1999-01-03 03:17] |
| H2 | Appointments can be booked in the past | [reproduced] |
| H3 | Long treatments overlap the doctor's break (60 min at 11:30 with a 12:00 break) | [reproduced] |
| H4 | `LocalDateTime.now()` uses the server zone. In a UTC container the 24-hour rule and auto-completion are off by 1–2 hours for a clinic in Serbia | code |
| H5 | Anyone can review any doctor against someone else's appointment with any rating | [reproduced: rating 99] |
| H6 | The JWT key is regenerated at each start, so restarts end all sessions and two instances cannot share tokens | code |
| H7 | Verification codes are written to the application log with the phone number | [reproduced] |
| H8 | Refresh and reset tokens are stored in plain text. A password reset leaves old sessions valid | code |
| H9 | The reset-password endpoint accepts a 1-character password | [reproduced] |
| H10 | Forgot-password reveals whether an account exists, and fails with 500 when it does not | [reproduced] |
| H11 | Deactivated doctors can keep refreshing their tokens | code |
| H12 | No login throttling | code |

### Medium

| # | Finding |
|---|---|
| M1 | Tests reference removed fields (`verified`, `verificationCode`) and would delete all rows of whatever database they are pointed at |
| M2 | CI file sits in `dental-clinic/dental-clinic/.github`, and its working directories do not exist |
| M3 | No Flyway/Liquibase; no indexes for the hot queries (doctor + date, status + end time) |
| M4 | "One appointment per day" ignores confirmed appointments |
| M5 | No appointment history, no audit trail, `NO_SHOW` is never set |
| M6 | Missing authentication returns 403 instead of 401; the frontend relies on this and also logs out on genuine 403s |
| M7 | The doctor appointment list returns the *patient's* name in the field `doctorName` |
| M8 | Refreshing a nested SPA route such as `/patient/dashboard` returns 404 [reproduced] |
| M9 | Placeholder SMTP and Twilio credentials are hardcoded, and so are two different, outdated base URLs |
| M10 | N+1 queries on every appointment list; open-in-view is enabled |
| M11 | `/verify-email`, called by the frontend, has no backend endpoint |

### Low

Duplicate dependencies in `pom.xml`; two lockfiles (npm and pnpm); unused i18n bundles with corrupted
encoding; no health endpoint; container runs as root; no `docker-compose`; Saturday closing time is 12:00
in the backend and 19:00 in the frontend.

Git history was checked for committed secrets. Only placeholders were found.

## 5. Data model (as generated by Hibernate)

`patients`, `doctors`, `nurses`, `services`, `doctor_working_hours`, `appointments`, `doctor_reviews`,
`refresh_tokens`, `password_reset_tokens`.

Sound: foreign keys exist, and phone, email and token columns are unique. Weak: working hours can be
duplicated per day; nothing prevents overlapping appointments; `specialization` is a comma-separated
string matched to services by text; walk-ins get invented `…@temp.com` addresses because email is mandatory.

## 6. Data at risk in the deployed instance

If the public demo runs this code with real data, treat C1/C2 as an exposure that has already happened:
deploy the fix, then change every doctor password.

## 7. What fixed it

| Findings | Change | Checked by |
|---|---|---|
| M1 | Test suite repaired, running on a real database | `mvn verify` in [CI](../.github/workflows/ci.yml) |
| M2 | CI moved to where GitHub finds it | Its runs |
| M3 | Flyway owns the schema, Hibernate only validates | Every start of the application |
| C1 C2 H5 M6 M7 M8 M10 | DTOs, validation, uniform errors | `DataExposureTest`, `ApiContractTest`, `ReviewTest` |
| C3 C4 H1–H4 M4 M5 | New appointment engine | `ConcurrentBookingTest`, `BookingTest`, `AppointmentLifecycleTest`, `SlotCalculatorTest` |
| C5–C7 H6–H12 | Roles, token rotation, codes, throttling, audit log | `SessionTest`, `PasswordTest`, `RegistrationTest`, `AdministrationTest` |
| M9 | Outbox with retry, configurable providers | `NotificationDeliveryTest` |
| M11 | Frontend aligned with the API, later [rebuilt](adr/0009-frontend.md) | Browser tests in `frontend/e2e` |
