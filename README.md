
# PharmaCare
### A Connected Android Platform for Medication Management and Pharmacy Coordination

PharmaCare is an Android application developed with **Kotlin** to simplify medication management and improve communication between patients and pharmacists.

The application brings together treatment scheduling, medication reminders, patient health routines, pharmacy inventory management, and prescription-related requests in one connected platform.

Built around two complementary user roles, PharmaCare provides dedicated experiences for patients and pharmacists, supported by Firebase cloud services and local data persistence.

---

## Table of Contents

- [Project Overview](#project-overview)
- [Key Features](#key-features)
- [Patient Module](#1-patient-module)
- [Pharmacist Module](#2-pharmacist-module)
- [Technical Architecture](#technical-architecture)
- [Technology Stack](#technology-stack)
- [Data Management](#data-management)
- [Reliability and Data Integrity](#reliability-and-data-integrity)
- [User Experience](#user-experience)
- [Installation and Setup](#installation-and-setup)
- [Build and Run](#build-and-run)
- [Application Demonstration](#application-demonstration)
- [Validation and Testing](#validation-and-testing)

---

## Project Overview

Managing medication schedules and coordinating with pharmacies can involve several disconnected tasks. Patients need to keep track of their treatments and doses, while pharmacists need an organized way to manage medicine availability and handle incoming requests.

PharmaCare addresses these needs through a unified mobile application.

The platform is designed around three main objectives:

- **Medication adherence:** Help patients organize their treatments, monitor their progress, and receive timely reminders.
- **Pharmacy management:** Give pharmacists tools to maintain their pharmacy profiles, manage medicine stock, and process patient requests.
- **Connected data management:** Synchronize application data with Firebase while supporting local persistence.

Rather than providing two independent applications, PharmaCare connects both roles through shared data and coordinated workflows.

## Key Features

| Area | Implemented capabilities |
|---|---|
| Authentication | Patient and pharmacist registration and login |
| Role management | Dedicated patient and pharmacist interfaces |
| Treatment management | Add and manage treatments with configurable schedules |
| Dose scheduling | Generate scheduled doses based on treatment parameters |
| Notifications | Medication reminders and notification handling |
| Patient dashboard | Treatment progress, remaining pills, daily doses, and next-dose countdown |
| Pharmacy profiles | Pharmacist-specific pharmacy information |
| Inventory management | Add and manage medicines and available quantities |
| Pharmacy requests | Submit, receive, filter, and update patient requests |
| Cloud persistence | Firebase Authentication and Cloud Firestore integration |
| Local persistence | Room database integration and synchronization status tracking |

---

## 1. Patient Module

The patient interface focuses on treatment organization, daily medication tracking, and pharmacy interaction.

### 1.1 Patient Dashboard

The dashboard provides an overview of the patient's medication routine through dedicated indicators:

- **Next Dose:** Displays the time remaining until the next scheduled dose.
- **Treatment Progress:** Provides an overview of ongoing treatment progress.
- **Doses Taken Today:** Tracks the number of doses marked as taken during the current day.
- **Remaining Pills:** Displays the remaining medication quantity.

These indicators help patients understand their treatment status without navigating through multiple screens.

### 1.2 Treatment Management

Patients can add treatments through a dedicated form containing:

- Medication name
- Dosage per intake
- Frequency in hours
- Treatment duration in days
- Initial quantity of tablets

After a treatment is registered, the application generates its corresponding dose schedule.

Patients can view their treatments, inspect scheduled doses, and update dose status.

### 1.3 Medication Reminders

PharmaCare integrates Android notifications to remind patients about scheduled medication doses.

The reminder system is connected to the treatment scheduling functionality, helping patients stay informed about upcoming doses.

### 1.4 Dose Tracking and Quantity Management

Patients can mark scheduled doses as taken.

The application updates the dose status and adjusts the remaining medication quantity accordingly.

Duplicate dose updates are prevented through transactional repository operations, ensuring that a dose is not counted multiple times.

### 1.5 Patient Profile

Patients can access and update their profile information.

Profile data is persisted and remains available when the user returns to the application.

### 1.6 Pharmacy Requests

Patients can interact with pharmacies through a dedicated request interface.

They can:

- Browse available pharmacy options.
- Select a pharmacy.
- Submit a request.
- Consult their request history.
- Follow request status updates.

Requests are associated with the selected pharmacy, allowing the corresponding pharmacist to manage them.

---

## 2. Pharmacist Module

The pharmacist interface provides dedicated tools for pharmacy administration and patient request management.

### 2.1 Pharmacy Profile Management

Pharmacists can access and manage their pharmacy information through a dedicated profile screen.

Pharmacy records are associated with the corresponding pharmacist account.

### 2.2 Medicine Stock Management

PharmaCare provides an inventory management interface allowing pharmacists to:

- Add medicines to their stock.
- Specify medicine names and categories.
- Set available quantities.
- Define medicine prices.
- View and manage their inventory.

Stock information is associated with the pharmacist's pharmacy rather than being shared indiscriminately across accounts.

### 2.3 Patient Request Inbox

Pharmacists receive patient requests through a dedicated inbox.

The interface provides:

- Pharmacy-specific request retrieval.
- Request history.
- Status filtering.
- Request status management.
- Request-related countdown information.

This creates a connected workflow between the patient submitting a request and the pharmacist handling it.

### 2.4 Request Lifecycle

The application connects the patient request interface with the pharmacist inbox.

When a patient submits a request, it is associated with the selected pharmacy. The corresponding pharmacist can retrieve and manage that request, with status changes reflected through the application's data layer.

---

## Technical Architecture

PharmaCare follows a repository-oriented architecture that separates user interfaces, application operations, and data persistence.

### Architecture Overview

```mermaid
flowchart TD
    A["Android Application - Kotlin"] --> B["Patient Interface"]
    A --> C["Pharmacist Interface"]

    B --> D["Repository Layer"]
    C --> D

    D --> E["Firebase Repositories"]
    D --> F["Local Room Repositories"]
    D --> G["Fake Repositories"]

    E --> H["Firebase Authentication"]
    E --> I["Cloud Firestore"]

    F --> J["Room Database"]
    G --> K["Simulated Application Data"]
```

### Main Architectural Components

**Presentation Layer**

Contains the Android activities and user interfaces for patient and pharmacist workflows.

**Repository Layer**

Provides a common abstraction for accessing application data. It separates business operations from the underlying persistence implementation.

**Firebase Data Layer**

Handles authentication and cloud data operations through Firebase repositories.

**Local Data Layer**

Uses Room to support local persistence and synchronization-state tracking.

**Fake Data Layer**

Provides simulated repositories and data for development and testing without requiring every workflow to depend on live cloud data.

---

## Technology Stack

| Technology | Purpose |
|---|---|
| Kotlin | Main application programming language |
| Android SDK | Native Android application development |
| Android Studio | Development environment |
| Firebase Authentication | User authentication |
| Cloud Firestore | Cloud-based data persistence |
| Room | Local database persistence |
| Kotlin Coroutines | Asynchronous application operations |
| Kotlin Flow | Reactive observation of application data |
| Android Notifications | Medication reminders |
| Gradle | Build automation and dependency management |
| Git and GitHub | Version control and collaborative development |

---

## Data Management

PharmaCare manages several interconnected data entities.

| Entity | Responsibility |
|---|---|
| Users | Authentication-related user information and roles |
| Patients | Patient profile information |
| Pharmacies | Pharmacy information associated with pharmacists |
| Medicines | Pharmacy inventory records |
| Treatments | Patient treatment information |
| Doses | Individual scheduled dose records |
| Requests | Patient-to-pharmacy requests |

### Firebase Integration

Firebase provides the application's cloud authentication and persistence infrastructure.

Cloud data is organized around the application's main entities, allowing patient and pharmacist workflows to operate on shared information.

Important data collections include:

- `users`
- `patients`
- `pharmacies`
- `medicines`
- `treatments`
- `requests`

Scheduled doses are also stored in treatment-related dose subcollections.

### Local Persistence

The application also integrates Room as a local persistence layer.

Synchronization states such as `PENDING` and `SYNCED` are used to track local data synchronization.

The repository abstraction allows the application to work with different data sources while keeping the presentation layer independent of their implementation.

---

## Reliability and Data Integrity

Beyond implementing the main application workflows, PharmaCare incorporates mechanisms intended to maintain consistent application data.

### Atomic Dose Updates

Marking a dose as taken involves coordinated updates to the dose record and the corresponding treatment quantity.

Firestore transactions are used to ensure these operations are handled together.

### Duplicate Action Protection

A dose is checked before being marked as taken. Already processed doses cannot trigger another medication quantity decrement.

### Pharmacy-Specific Request Routing

Requests are associated with a pharmacy identifier.

The pharmacist inbox retrieves requests for the corresponding pharmacy, preventing unrelated pharmacy requests from being mixed together.

### Reactive Data Observation

Kotlin Flow and Firestore snapshot listeners allow relevant screens to observe changes in application data.

### Input Validation

Treatment forms validate entered information before attempting to save treatment and dose schedule records.

---

## User Experience

The application provides separate interfaces for patients and pharmacists while maintaining a consistent visual identity.

The interface includes:

- French-language user-facing content.
- Dedicated navigation for each user role.
- Consistent colors, typography, and component styling.
- Structured information cards.
- Status indicators and readable request states.
- Scrollable screens and forms.
- Clear feedback through notifications and application messages.

The visual design uses a consistent green-based palette, with light backgrounds, white cards, and clear visual hierarchy.

---

## Installation and Setup

### Prerequisites

- Android Studio
- Android SDK
- JDK compatible with the project's Gradle configuration
- A Firebase project

### Firebase Configuration

1. Create or select a Firebase project.
2. Register the Android application in Firebase using the application's configured package identifier.
3. Download the `google-services.json` configuration file.
4. Place it inside the application's `app/` directory.
5. Enable the required Firebase Authentication sign-in method.
6. Create and configure a Cloud Firestore database.
7. Ensure the Firebase project is configured with the required application permissions and security rules.

**Important:** Do not commit private credentials, service-account keys, or other sensitive configuration files to a public repository.

---

## Build and Run

Clone the repository:

```bash
git clone https://github.com/Emna8888/PharmaCare.git
```

Navigate to the project:

```bash
cd PharmaCare
```

Build the application:

```bash
./gradlew assembleDebug
```

Compile the Kotlin application:

```bash
./gradlew :app:compileDebugKotlin
```

Open the project in Android Studio, allow Gradle synchronization to complete, and run the application on an Android emulator or compatible device.

---

## Application Demonstration

The application can be demonstrated through two complementary user journeys.

### Patient Journey

1. Register or log in as a patient.
2. Explore the patient dashboard and its indicators.
3. Add a treatment and configure its schedule.
4. Observe the generated doses.
5. Receive a medication reminder.
6. Mark a scheduled dose as taken.
7. Explore the pharmacy request interface.
8. Submit a request and follow its status.

### Pharmacist Journey

1. Register or log in as a pharmacist.
2. Access the pharmacy profile.
3. Add medicines to the pharmacy stock.
4. Consult the request inbox.
5. Filter incoming requests.
6. Manage request statuses.

These workflows demonstrate how both user roles interact through the same application and its connected data infrastructure.

---

## Validation and Testing

The application has undergone build verification and manual functional testing.

The validation process covered:

- Application compilation.
- Patient authentication and dashboard access.
- Patient profile updates and persistence.
- Treatment creation and dose scheduling.
- Medication notification delivery.
- Dose tracking and treatment quantity updates.
- Patient pharmacy request submission and history.
- Pharmacist account access.
- Pharmacy profile and stock management.
- Pharmacist request inbox and status handling.

The main patient and pharmacist workflows were exercised in the running application.

---

## Project Scope

PharmaCare brings together several aspects of mobile application development:

- Role-based application workflows.
- Native Android interface development.
- Cloud authentication and database integration.
- Local database persistence.
- Repository-based data access.
- Reactive data observation.
- Scheduled notifications.
- Transactional data updates.
- Cross-role communication and request management.
- Application testing and interface consistency.

The result is a connected medication and pharmacy management application that combines practical user workflows with a structured Android and Firebase implementation.

---

**PharmaCare — Connecting patients, treatments, and pharmacies through one mobile platform.**
