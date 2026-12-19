# Smart Hospital Management System (CareFlow)

A Java Swing desktop application built for the **Alexandria University — Faculty of Engineering (CCE)** Programming II (Fall 2026) final project. It simulates core daily hospital operations across five staff roles with CSV-based persistence and a layered OOP architecture.

## Features & User Roles
| Role | Primary Responsibilities |
|---|---|
| **Administrator (`ADMIN`)** | Manage departments, doctors, staff accounts (all 5 roles), system overview, billing, reports, and RBAC matrix. |
| **Receptionist (`RECEPTIONIST`)** | Register/edit patients, book/reschedule/cancel appointments, check patients in, issue queue tokens, and view billing. |
| **Doctor (`DOCTOR`)** | Manage own queue, record vitals/diagnoses/medical records, request tests, issue prescriptions, and complete visits. |
| **Pharmacist (`PHARMACIST`)** | Review prescriptions, manage medication inventory, restock items, dispense prescriptions (full/partial/reject), and monitor low-stock alerts. |
| **Accountant (`ACCOUNTANT`)** | Generate invoices with discounts, record full/partial payments, manage unpaid balances, and view financial reports. |

## Architecture & Design Patterns
The project follows a layered structure (`FrontEnd` -> `backend.patterns.proxy` -> `backend.managers` -> `backend.handlers` / `backend.repository` -> `data/*.csv`).

- **Proxy (Structural, 2 layers):** `AuthProxy` (`Login` -> `MainFrame`) authenticates credentials against the selected role's manager and creates a session; `HospitalServiceProxy` enforces RBAC (`SecurityException` on unauthorized calls) and logs dashboard activities.
- **Facade (Structural):** `ConsultationPharmacyFacade` simplifies access across `MedicalRecordManager`, `PrescriptionManager`, `PharmacyManager`, and `DispensingManager`.
- **Builder (Creational):** `InvoiceBuilder` and `PrescriptionBuilder` construct validated `Invoice` and `Prescription` aggregates.
- **Simple Factory (Creational helper):** `PrescriptionStateFactory` maps `PrescriptionStatus` enum values to state objects.
- **State (Behavioral):** `PrescriptionState` (`PendingState`, `PartiallyDispensedState`, `DispensedState`, `RejectedState`, `CancelledState`) enforces valid prescription transitions.
- **Strategy (Behavioral):** `QueueStrategy` switches live queue ordering between `PriorityFirstStrategy` and `FifoStrategy`.
- **Observer (Behavioral):** `DispensingObserver` / `LowStockObserver` generates alerts when dispensing drops stock to or below a medication's reorder level.
- **Singleton:** Used for core managers and CSV handlers (`getInstance()`) *(does not count toward the 5-pattern minimum)*.

> **Execution Model:** This build runs **single-threaded** (no explicit threads, `synchronized` blocks, or concurrent collections) and uses atomic temporary-file replacement (`FileOperator.saveAll`) plus in-memory rollbacks on persistence failure.

## Project Structure
- `src/main.java` — Application entry point (`main` class).
- `src/FrontEnd/` — `Login`, `MainFrame`, 11 Swing panels (`FrontEnd.panels`), and UI utilities (`FrontEnd.util`).
- `src/backend/model/` — Domain models, `Invoices/`, `People/`, `People/Staff/`, and `enums/`.
- `src/backend/managers/` — 14 business-logic managers.
- `src/backend/handlers/` — 14 persistence/coordination handlers.
- `src/backend/repository/` — Generic `Repository<T>`, `FileOperator<T>`, `AppointmentRepository`, and `QueueRepository`.
- `src/backend/patterns/` — `builder/`, `facade/`, `observer/`, `proxy/`, `state/prescription/`, and `strategy/`.
- `src/backend/util/` — `ValidationHelper` and `AllergyChecker`.
- `data/` — 18 CSV files storing staff, patients, departments, appointments, queue, medical records, test requests, prescriptions, medications, dispensing logs, invoices, and payments.

## Demo Login Accounts
| Role | Username | Password | Data File |
|---|---|---|---|
| `ADMIN` | `admin` | `admin123` | `data/administrators.csv` |
| `RECEPTIONIST` | `recep` | `recep123` | `data/receptionists.csv` |
| `DOCTOR` | `doctor` | `doctor123` | `data/doctors.csv` |
| `PHARMACIST` | `pharma` | `pharma123` | `data/pharmacists.csv` |
| `ACCOUNTANT` | `account` | `account123` | `data/accountants.csv` |

*(Additional seeded accounts exist in `data/doctors.csv`, `data/receptionists.csv`, and `data/pharmacists.csv`.)*

## How to Run (JDK 25)
Open the project folder in **IntelliJ IDEA** (configured with JDK 25) and run `src/main.java`, or compile and run from the project root:

**Windows (PowerShell):**
```powershell
$files = Get-ChildItem -Path src -Recurse -Filter "*.java" | ForEach-Object FullName
javac -encoding UTF-8 -d out\production\Smart-Hospital-Management-System @files
java -cp out\production\Smart-Hospital-Management-System main