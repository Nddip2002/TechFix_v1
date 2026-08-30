# TechFix v1 - On-Demand Technical Repair & Maintenance Mobile Platform

TechFix is a multi-role Android application designed to connect customers with technical repair services and technicians. The platform includes role-specific views for **Customers**, **Technicians**, and **Administrators**, integrated with **Firebase**, **MapLibre GL**, **ImageKit**, and a secure **Node.js backend** for PayHere payment hash generation.

---

## 🛠️ Tech Stack & Dependencies

### **Android App (`/app`)**
- **Language & SDK**: Java, Android SDK (minSdk 33, targetSdk 35, compileSdk 35)
- **Build System**: Gradle Kotlin DSL (`build.gradle.kts`)
- **Backend Services**: Firebase (Authentication, Cloud Firestore, Realtime Database, Analytics)
- **Maps & Location**: MapLibre GL Android SDK (`v11.4.0`)
- **Payments**: PayHere Android SDK (`v3.0.18`)
- **HTTP Client**: OkHttp (`v4.11.0`) & Gson (`v2.10.1`)
- **UI Components**: AndroidX Appcompat, Material Components, ConstraintLayout

### **Backend Hash Server (`/backend`)**
- **Runtime**: Node.js
- **Framework**: Express.js
- **Middleware**: CORS, Dotenv
- **Security**: Crypto (MD5 hash generator for PayHere Sandbox verification)

---

## 📂 Project Structure

```
TechFixv1/
├── app/                        # Android application module
│   ├── google-services.json.example  # Template for Firebase credentials
│   ├── build.gradle.kts        # App Gradle configuration & build fields
│   └── src/main/java/com/example/techfixv1/
│       ├── activities/          # Base & entry activities
│       ├── admin/               # Admin panel features & UI
│       ├── customer/            # Customer portal features & payment UI
│       ├── technician/          # Technician dashboard & job management
│       ├── database/            # Database helpers & Firestore management
│       ├── models/              # Data models & POJOs
│       ├── network/             # API & network utilities
│       └── utils/               # PayHere & image helpers
├── backend/                    # Node.js backend for payment hash calculation
│   ├── .env.example            # Backend environment variables template
│   ├── package.json            # Node dependencies and scripts
│   └── server.js               # Express server endpoint (/generate-hash)
├── local.properties.example    # Template for SDK & API credentials
├── build.gradle.kts            # Root Gradle configuration
├── settings.gradle.kts         # Repository & plugin settings
└── README.md                   # Project documentation
```

---

## 🚀 Getting Started & Configuration

### Prerequisites
- **Android Studio** (Ladybug / Jellyfish or newer recommended)
- **JDK 11+**
- **Node.js** (v16.x or newer) & `npm`
- **Firebase Project** with Auth, Firestore, and Database enabled
- **PayHere Sandbox Account** (Merchant ID & Secret)
- **ImageKit Account** (Public & Private API keys)

---

### 🔨 Setup Instructions

#### 1. Clone the Repository
```bash
git clone <repository-url>
cd TechFixv1
```

#### 2. Configure Android Environment Credentials

1. **Local Properties**:
   Copy `local.properties.example` to `local.properties` in the root directory:
   ```bash
   cp local.properties.example local.properties
   ```
   Fill in your actual local paths and credentials:
   ```properties
   sdk.dir=C\:\\Users\\YOUR_USERNAME\\AppData\\Local\\Android\\Sdk
   IMAGEKIT_PUBLIC_KEY=your_imagekit_public_key_here
   IMAGEKIT_PRIVATE_KEY=your_imagekit_private_key_here
   PAYHERE_MERCHANT_ID=1237668
   PAYHERE_MERCHANT_SECRET=your_payhere_merchant_secret_here
   ```

2. **Firebase Configuration**:
   Download your `google-services.json` from the Firebase Console and place it in the `app/` directory:
   ```
   app/google-services.json
   ```
   *(A reference template is available in `app/google-services.json.example`)*.

---

#### 3. Setup and Run the Backend Server

The backend generates MD5 security hashes required by PayHere when initializing sandbox transactions.

1. Navigate to the `backend` directory:
   ```bash
   cd backend
   ```
2. Copy `.env.example` to `.env`:
   ```bash
   cp .env.example .env
   ```
3. Update `.env` with your PayHere Merchant Secret:
   ```env
   PORT=8080
   PAYHERE_MERCHANT_SECRET=your_payhere_merchant_secret_here
   ```
4. Install dependencies and start the server:
   ```bash
   npm install
   npm start
   ```
   *The server runs by default on `http://localhost:8080`. When testing on an Android Emulator, access the backend via `http://10.0.2.2:8080/generate-hash`.*

---

#### 4. Build & Launch the Mobile App

1. Open `TechFixv1` in **Android Studio**.
2. Sync Project with Gradle Files (`File -> Sync Project with Gradle Files`).
3. Select an Android Virtual Device (AVD) or physical device running **Android 13+ (API level 33+)**.
4. Click **Run** (`Shift + F10`).

---

## 🔒 Environment & Configuration Variables

| Component | Variable | Purpose |
| :--- | :--- | :--- |
| **Android (`local.properties`)** | `sdk.dir` | Path to your Android SDK installation |
| **Android (`local.properties`)** | `IMAGEKIT_PUBLIC_KEY` | Public key for ImageKit upload service |
| **Android (`local.properties`)** | `IMAGEKIT_PRIVATE_KEY` | Private key for ImageKit upload service |
| **Android (`local.properties`)** | `PAYHERE_MERCHANT_ID` | Merchant ID for PayHere Payment Gateway |
| **Android (`local.properties`)** | `PAYHERE_MERCHANT_SECRET` | Merchant Secret for PayHere Payment Gateway |
| **Backend (`.env`)** | `PORT` | Node.js backend port (default: 8080) |
| **Backend (`.env`)** | `PAYHERE_MERCHANT_SECRET` | Merchant Secret used to compute payment verification hash |

---

## 📱 Features & Architecture Overview

- **Customer Portal**:
  - Request technical repair services.
  - Interactive map integration for location selection using MapLibre.
  - Checkout and checkout payment flow integrated with PayHere Sandbox SDK.
- **Technician Portal**:
  - Receive assigned service jobs.
  - Update job status and log completion details.
- **Admin Portal**:
  - Manage services, technicians, and customer requests.
- **Server-Side Security**:
  - Prevents embedding sensitive payment secrets directly inside client-side code by generating transaction hashes on the backend server.
