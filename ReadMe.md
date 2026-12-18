# Smart Hospital Management System (CareFlow — Completed)

A complete, single-threaded Java Swing desktop application implementing the Alexandria University Programming II Smart Hospital Management System specification.

> **Cloned & Completed Copy:** All changes were made inside `Smart-Hospital-Management-System-Completed` (the original project directory was kept untouched).

## Key Architectural Highlights
- **Zero Threads / Zero Concurrency APIs:** All `synchronized` keywords, `CopyOnWriteArrayList`, and `SwingUtilities.invokeLater` calls were removed per updated requirements.
- **Two-Layer Proxy Architecture:**
  1. **Proxy #1 — `AuthProxy` (`Login` -> `MainFrame`):** Holds all 5 role-specific staff managers (`AdministratorManager`, `DoctorManager`, `ReceptionistManager`, `PharmacistManager`, `AccountantManager`) and verifies credentials directly against the manager matching the selected role. Replaces the former monolithic `UserManager` / `UserHandler` and `users.csv`.
  2. **Proxy #2 — `HospitalServiceProxy` (`MainFrame` -> Managers):** Implements `HospitalService` (Protection + Activity Logging Proxy). Enforces Role-Based Access Control (RBAC) on every operation (throwing `SecurityException` on unauthorized access) and records live activity events for the Dashboard.
- **Complete Administrator & Staff Management:** Clean `Administrator` model + `AdministratorManager` + `AdministratorHandler` (`data/administrators.csv`), plus dedicated managers/handlers for `Receptionist`, `Pharmacist` (now extending `User`), and `Accountant`.
- **Complete CareFlow GUI (11 Panels):** Overview Dashboard (KPI cards, weekly Java 2D chart, live activity feed, today's schedule), Patients, Departments, Doctors, Appointments (with daily Doctor Schedule Grid), Patient Queue (with live `PriorityFirstStrategy` vs `FifoStrategy` switcher), Consultations (vitals, diagnosis, tests, prescription builder), Pharmacy (inventory, low-stock observer alerts, dispensing, audit log), Billing (master-detail invoices & payments), Reports (with CSV export), and Administration (staff accounts CRUD + RBAC matrix).
- **Reliable CSV Persistence:** UTF-8 safe `FileOperator` with atomic temp-file replacement, plus CSV persistence added to `AppointmentRepository` (`data/appointments.csv`) and `QueueRepository` (`data/queue.csv`).

## Demo Login Accounts
| Role | Username | Password | CSV File |
|---|---|---|---|
| `ADMIN` | `admin` | `admin123` | `data/administrators.csv` |
| `RECEPTIONIST` | `recep` | `recep123` | `data/receptionists.csv` |
| `DOCTOR` | `doctor` | `doctor123` | `data/doctors.csv` |
| `PHARMACIST` | `pharma` | `pharma123` | `data/pharmacists.csv` |
| `ACCOUNTANT` | `account` | `account123` | `data/accountants.csv` |

*(Additional doctor, receptionist, and pharmacist accounts are also seeded in `data/*.csv`.)*

## How to Compile & Run (JDK 25)
From the project root (`Smart-Hospital-Management-System-Completed`):

```powershell
$javac = "C:\Program Files\Java\jdk-25.0.2\bin\javac.exe"
$java  = "C:\Program Files\Java\jdk-25.0.2\bin\java.exe"
$files = Get-ChildItem -Path src -Recurse -Filter "*.java" | ForEach-Object FullName
& $javac -encoding UTF-8 -d out\production\Smart-Hospital-Management-System @files
& $java -cp out\production\Smart-Hospital-Management-System main
```

Or open the folder directly in **IntelliJ IDEA** (JDK 25) and run `src/main.java`.
