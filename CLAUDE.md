# Hospital Queue System

A Spring Boot backend where patients book time slots, the receptionist marks arrivals and calls the next patient, and each waiting patient sees "N patients ahead, about X minutes".
It is a student resume project that should also be usable by a small clinic (1-5 doctors).
The student must understand all the code, so keep it simple, and explain every change in simple English.

## Tech and setup
- Java 17, Spring Boot 4.1.x, Maven wrapper (`.\mvnw`), Spring Web, Spring Data JPA, Validation, H2 database (in memory for now, PostgreSQL later)
- Windows 10/11 with PowerShell. Run tests with `.\mvnw clean test`
- Base package: `com.hospitalqueue.hospital_queue` with sub-packages `domain`, `repository`, `service`, `web`, `exception`, `config`
- Never create classes outside this package tree. Never create two classes with the same name (for example there is only one `AppointmentRepository`, in `repository`).

## Architecture rules
- Controllers (`web`) only call a service and return a response record. Business rules live in services. Repositories only contain query methods.
- New endpoints return response records (`AppointmentResponse`, `QueueStatusResponse`), never raw entities.
- Errors are handled in `GlobalExceptionHandler` using ProblemDetail: NotFoundException = 404, SlotUnavailableException and InvalidStateException = 409, IllegalArgumentException and validation errors = 400.
- Every new rule needs a test (in `BookingAndQueueTest` or a new test class). All tests must pass before a task is finished.

## Domain
- Doctor: name, department, workStart, workEnd, slotMinutes
- Patient: name, phone
- Appointment: doctor, patient, slotTime, activeSlot, status, priority, arrivedAt, startedAt, finishedAt (and skipCount if present in the code)
- Status: BOOKED, WAITING, IN_PROGRESS, COMPLETED, NO_SHOW, CANCELLED. Priority: EMERGENCY, NORMAL.
- The unique rule is on (doctor_id, active_slot). `activeSlot` equals `slotTime` while the appointment is active and becomes null after cancelling, so a cancelled slot can be booked again.

## Design decisions (do not change these without asking me)
- Slots are fixed per doctor (`slotMinutes`). The real consultation length is measured, not assumed.
- The queue contains BOOKED (patient still at home) and WAITING (patient arrived). Order: EMERGENCY first, then by effective time, which is the later of slotTime and arrivedAt (a late patient goes behind on-time patients).
- Call next (done by the receptionist) finishes the IN_PROGRESS patient (COMPLETED, finishedAt = now) and starts the first WAITING patient (startedAt = the same now). Patients who are still at home keep their place and are skipped. There is no manual Finish click.
- Wait estimate = patients ahead x average of the doctor's last 10 real consultations (default 10 minutes, ignore durations over 90 minutes). If the doctor is with a patient, patients ahead is increased by 1.
- Emergency walk-in: no slot (slotTime null), status WAITING, priority EMERGENCY, goes to the front of the queue but never interrupts the patient who is with the doctor.
- Cancel: only BOOKED or WAITING can be cancelled. The row stays with status CANCELLED for history.
- Skip: a called patient who is not present goes back to BOOKED with skipCount + 1. The second skip makes the appointment NO_SHOW. A scheduled job later marks BOOKED appointments as NO_SHOW 15 minutes after the slot. A NO_SHOW can be reopened and joins the end of the queue.
- Roles (later): the receptionist does Arrived, Call next and Cancel. The doctor sees the queue (read only). The patient books and sees their own wait. The admin manages doctors.
- Planned for later: doctor breaks, "I'm here" check-in with QR code and location check, login with JWT, PostgreSQL with Flyway, WebSocket live updates, deployment.

## Current status
Verify this by reading the code and running the tests before you rely on it.
- Done (expected): entities, repositories, doctor and patient APIs, booking with slot validation, Arrived, queue, Call next, wait estimate, cancel, and unit tests.
- Maybe done (check the code): free slots endpoint, emergency walk-in endpoint, skip and reopen.
- Not done: simple web pages (receptionist and patient), README, H2 saved to a file, scheduled no-show job, login, PostgreSQL, deployment.

## How to work with me
- Work in small steps. Do one task at a time and wait for my approval before the next one.
- After each change: run `.\mvnw clean test`, fix failures, then explain in simple words what you changed in each file and why.
- Tell me the Thunder Client requests I can use to test the feature by hand.
- If you think a design decision should change, stop and explain first instead of changing it.
- Do not add libraries or frameworks without asking.