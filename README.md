# 🚌 Grama-Yatri (GramaYatri)
Connecting villages, empowering travelers.

## 🚀 Problem Statement
Public transportation in rural areas (Grama-Yatri) is often unpredictable. Travelers face long wait times, unknown delays, and a lack of real-time information about bus locations.  GramaYatri  is a community-driven transit system designed to bridge this gap by providing live updates, delay notifications, and route timelines to improve rural public transportation accessibility.

## ✨ Key Features
-  Secure Email Authentication : User-friendly login and signup with secure password reset mechanisms via Firebase Authentication.
-  Live Bus Tracking (Ping) : Community-sourced bus location updates that keep everyone informed.
-  Real-time Delay Reports : Users can report specific delays (e.g., punctures, traffic, bus breakdowns) with descriptions.
-  Route Timelines : A visual representation of bus progress through stops, helping travelers plan their journey.
-  Admin Dashboard : Comprehensive management interface for routes, stops, and system alerts.
-  Offline Support : Resilient UI designed to handle low-connectivity scenarios common in rural environments.
-  Alias System : Anonymous reporting to encourage community participation while maintaining privacy.

## 🛠 Tech Stack
-  Frontend : Android Native with  Jetpack Compose  for a modern, responsive UI.
-  Backend :  Firebase Firestore  for real-time data synchronization.
-  Auth :  Firebase Auth  (Email/Password based).
-  Architecture :  MVVM (Model-View-ViewModel)  for clean separation of concerns.
-  Dependency Injection :  Hilt  for robust and testable code.

### 🏗 Directory Map
```text
GramaYatri/
├── app/
│   ├── src/main/java/com/gramayatri/
│   │   ├── ui/             # Jetpack Compose Screens (Auth, Home, Timeline)
│   │   ├── viewmodel/      # State Management & Business Logic
│   │   ├── repository/     # Firestore Data Access Layer
│   │   ├── navigation/     # Type-safe Navigation Graph
│   │   ├── di/             # Hilt Dependency Injection
│   │   └── data/           # Data Models & Constants
│   └── build.gradle.kts    # Build configuration
├── functions/              # Backend logic (Firebase Functions)
├── screenshots/            # UI Previews & Documentation
└── README.md               # Project Documentation
```

## ⚙️ Installation & Setup
1.  Clone the repository :
   ```bash
   git clone https://github.com/jpratap294-maker/GRAMA-YATRI.git
   ```
2.  Firebase Configuration :
   Ensure you have a valid `google-services.json` file in the `app/` directory.
3.  Build & Run :
   Open the project in Android Studio and run the app, or use the CLI:
   ```bash
   ./gradlew installDebug
   ```

## 📸 Screenshots

| Login Screen | Home Dashboard | Route Timeline | Report Status |
| :---: | :---: | :---: | :---: |
| ![Login](screenshots/login.jpg) | ![Home](screenshots/home.jpg) | ![Timeline](screenshots/timeline.jpg) | ![Report](screenshots/report.jpg) |

## 🏗 Build Status & Confidence
- [x]  Compile Success : Verified with `./gradlew compileDebugSources`
- [x]  Lint Pass : Clean code with minimal warnings.
- [x]  Ready for Deployment : Firebase integration complete.

---
Developed as part of the Major Project for rural empowerment.
