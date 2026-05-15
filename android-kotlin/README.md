# Grama-Waste Tracker Android Kotlin App

Native Android Studio project for the internship requirements using Kotlin, Jetpack Compose, Firebase Realtime Database, Firebase Storage, Google Maps-ready configuration, local notifications, text-to-speech voice alerts, and camera/gallery image capture.

## Setup

1. Open `android-kotlin` in Android Studio.
2. Add your Firebase `google-services.json` into `app/`.
3. Add your Google Maps key in `local.properties`:

```properties
MAPS_API_KEY=your-google-maps-api-key
```

4. Sync Gradle and run the app on an Android device/emulator.

## Implemented Kotlin screens

- Live tracking screen with simulated fallback route and Firebase tractor listener.
- Distance-based ETA prediction and arrival notification.
- Kannada/English language toggle and voice alert toggle.
- Blackspot report form with camera capture, gallery picker, GPS-ready data model, severity selection, and Firebase upload path.
- Waste segregation guide.
- Panchayat admin dashboard with stats, report filtering, and status updates.

## Firebase paths

- Tractor live location: `tractors/primary/location`
- Blackspot reports: `reports/{reportId}`
- Blackspot images: `blackspot-reports/{reportId}.jpg`

See the root `FIREBASE_SCHEMA.md` for sample records.
