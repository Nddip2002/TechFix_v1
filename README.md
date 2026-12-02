# TechFix v1 — Computer & Mobile Repair Service App

> **Academic Note:** This application was designed and developed as part of **Mobile Application Development** coursework to demonstrate native Android UI development, local-first persistence with cloud synchronization, runtime permissions, and real-time geolocation/routing integration.

**TechFix** is a native Android application (Java) built for computer and mobile repair service centers operating across branches in Sri Lanka (Colombo & Galle). It enables customers to register, sign in with offline-capable synchronization, manage repair bookings, and locate the nearest service branch with live road routing on an interactive map.

---

## ✨ Key Features

- **User Authentication & Onboarding**
  - Clean Material 3 **Login** (`MainActivity`) and **Sign Up** (`SignUpActivity`) flows with email format, password length, confirmation matching, and terms-acceptance validation.
  - Seamless email pre-fill handoff from registration to login.
  - Role-ready `User` data model supporting `customer`, `technician`, and `admin` user types.
- **Hybrid Local + Cloud Persistence (Offline-First)**
  - Local **SQLite** database (`DatabaseHelper` / `TechFix.db`) for fast, offline-capable account storage and credential lookup.
  - Asynchronous **Firebase Cloud Firestore** integration (`FirebaseHelper`) providing bi-directional synchronization (`Local ↔ Cloud`) on app launch.
- **Customer Dashboard (`CustomerHomeActivity`)**
  - Dynamic time-of-day greeting (`Good Morning` / `Good Afternoon` / `Good Evening`) and personalized user header.
  - Quick actions for repair tracking, bookings, repair history, ongoing repair status cards, and bottom navigation.
  - Dedicated **New Repair Request** UI layout (`new_repair_request.xml`) featuring device category selection, issue type, branch selection, appointment time slots, issue photo placeholders, and diagnostic notes.
- **Interactive Branch Locator & Turn-by-Turn Route Visualization**
  - Embedded **MapLibre Native SDK** (`MapView`) with live GPS tracking (`ACCESS_FINE_LOCATION`).
  - Automatic nearest-branch calculation (`NearestNodeCalculator`) using spherical distance (`Location.distanceBetween`) between TechFix service nodes (Galle / Node A & Colombo / Node B).
  - Live road-network route fetching via **OSRM** (`RouteApiClient` + `OkHttp`) rendered as a GeoJSON `LineLayer` with automatic camera bounds animation.

---

## 🛠️ Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Java (JDK 11) |
| **Platform** | Android SDK (`minSdk 33` / Android 13, `targetSdk 35`, `compileSdk 35`) |
| **UI Framework** | Android XML Views, Material Components (`1.14.0`), Edge-to-Edge Window Insets |
| **Local Database** | Android SQLite (`SQLiteOpenHelper`) |
| **Cloud Backend** | Firebase BoM (`33.10.0`) — Cloud Firestore, Firebase Auth, Realtime Database, Analytics |
| **Maps & Geolocation** | MapLibre Android SDK (`11.4.0`), Android Location Services |
| **Networking & Routing** | OkHttp (`4.11.0`), Project OSRM Driving Route API (GeoJSON) |
| **Build System** | Gradle (`Kotlin DSL` / `libs.versions.toml`), Android Gradle Plugin `8.9.0` |

---

## 📂 Project Structure

```text
TechFix_v1/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/example/techfixv1/
│   │   │   │   ├── TechFixApplication.java     # Global MapLibre initialization
│   │   │   │   ├── MainActivity.java           # Login screen & startup DB sync
│   │   │   │   ├── SignUpActivity.java         # Customer registration screen
│   │   │   │   ├── CustomerHomeActivity.java   # Dashboard, GPS permission & MapLibre routing
│   │   │   │   ├── DatabaseHelper.java         # Local SQLite CRUD & upsert helper
│   │   │   │   ├── FirebaseHelper.java         # Bi-directional Firestore sync helper
│   │   │   │   ├── NearestNodeCalculator.java  # Nearest repair branch calculator
│   │   │   │   ├── RouteApiClient.java         # Async OSRM GeoJSON route client
│   │   │   │   └── User.java                   # User entity & Firestore mapper
│   │   │   ├── res/
│   │   │   │   ├── drawable/                   # Custom vector icons, badges & card shapes
│   │   │   │   ├── layout/                     # login, sign_up, home_cus, new_repair_request
│   │   │   │   ├── values/                     # Colors, strings, Material 3 themes
│   │   │   │   └── xml/                        # Backup & data extraction rules
│   │   │   └── AndroidManifest.xml             # App permissions & activity declarations
│   │   ├── test/                               # Local unit tests (JUnit 4)
│   │   └── androidTest/                        # Instrumented UI tests (Espresso)
│   ├── .gitignore                              # Excludes google-services.json & build outputs
│   └── build.gradle.kts                        # Module-level Gradle config & dependencies
├── gradle/libs.versions.toml                   # Centralized dependency version catalog
├── build.gradle.kts                            # Top-level Gradle plugins
└── settings.gradle.kts                         # Project repositories & module inclusion
```

> **Note on Branches:** In addition to `main` (core v1 foundation), see the `V-1.1` branch for expanded multi-role portals (Customer, Technician, Admin), inventory management, ImageKit photo uploads, and PayHere sandbox payment integration.

---

## 🚀 Getting Started

### Prerequisites

- **Android Studio** Ladybug (or newer)
- **JDK 11** or higher
- **Android SDK 35** and a physical device or emulator running **Android 13 (API 33)+** with location services enabled
- A **Firebase Project** with **Cloud Firestore** enabled

### Setup & Installation

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd TechFix_v1
   ```

2. **Configure Firebase (`google-services.json`)**
   > `app/google-services.json` is intentionally excluded from Git to prevent leaking Firebase project keys.
   1. Open the [Firebase Console](https://console.firebase.google.com/) and create or select your Firebase project.
   2. Register an Android app with package name **`com.example.techfixv1`**.
   3. Enable **Cloud Firestore** in the Firebase Console.
   4. Download `google-services.json` and place it in the `app/` directory:
      ```text
      TechFix_v1/app/google-services.json
      ```

3. **Sync & Run**
   1. Open the project folder in **Android Studio**.
   2. Run **File → Sync Project with Gradle Files**.
   3. Launch on an Android 13+ emulator or physical device (**Run `app`** / `Shift + F10`).
   4. Grant **Location Permission** when prompted on the Customer Home screen to view live nearest-branch routing.

### Command-Line Build

```powershell
# Windows PowerShell
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```

---

## 🔐 Security & Configuration Notes

- **Never commit secrets:** Ensure `app/google-services.json`, `local.properties`, `.env` files, and signing keystores (`*.jks`, `*.keystore`) remain untracked by Git.
- **API Key Restrictions:** Restrict your Firebase Android API key in the Google Cloud Console to package `com.example.techfixv1` and your signing certificate's SHA-1/SHA-256 fingerprint.
- **Coursework Scope:** This repository was built as an educational prototype for Mobile Application Development coursework. Before deploying to production, migrate custom SQLite/Firestore password fields to **Firebase Authentication**, enforce per-user **Firestore Security Rules**, and ensure all external API endpoints use `https://`.

---

## 📄 License

Created for educational purposes as part of **Mobile Application Development** coursework.
