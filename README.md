# Grama-Waste Tracker

> Native Kotlin Android version: see `android-kotlin/`.

Mobile application for rural waste collection tracking, blackspot reporting, awareness, and Panchayat monitoring.

## Implemented features

- Live KacharaGaadi route screen with simulated 2-3 second location updates.
- Firebase Realtime Database listener for live tractor location at `/tractors/primary/location`.
- Distance-aware proximity arrival alert with in-app alert and Expo local notification support.
- ETA prediction from tractor distance and expected rural collection speed.
- Kannada/English voice arrival alerts using device text-to-speech.
- Blackspot reporting form with camera capture, photo picker, and GPS capture.
- User-selected blackspot severity for Panchayat triage.
- Firebase SDK service for saving report metadata and uploading report photos.
- Firebase report subscription and admin status update actions.
- Offline report persistence with pending-sync badges.
- Panchayat admin dashboard with report stats, map pins, statuses, and image evidence.
- Admin filtering by status and high-priority reports.
- Waste segregation guide for dry, wet, and hazardous waste.
- English/Kannada language toggle for the primary user flows.

## Run locally

```bash
npm install
npm start
```

Then open the app in Expo Go or run:

```bash
npm run web
```

## Production integration notes

The current app uses demo tractor movement and demo reports so it can run without paid API keys. To enable Firebase, copy `.env.example` to `.env` and fill in the Expo public Firebase values from your Firebase project settings.

For the final Android build:

- Replace the drawn `VillageMap` component with `react-native-maps` and a Google Maps API key.
- Store live tractor coordinates in Firebase Realtime Database under `/tractors/{tractorId}/location`.
- Store blackspot report metadata in Firebase Realtime Database under `/reports/{reportId}`.
- Upload report images to Firebase Storage under `blackspot-reports/{reportId}.jpg`.
- Update report statuses from the admin dashboard as `Open`, `Assigned`, or `Resolved`.
- Persist locally submitted reports with AsyncStorage when Firebase is unavailable.
- Use voice alerts to announce tractor arrival for residents who prefer audio prompts.
- Move the proximity check into a background task using WorkManager on native Android or Expo background tasks if keeping the Expo stack.
- Add authenticated admin roles before allowing report status changes.

See `FIREBASE_SCHEMA.md` for exact sample records.

## Requirement coverage

- Real-time tracking: implemented with simulated live updates and map route.
- Nearby notification: implemented with ETA logic and local notifications.
- Proximity logic: implemented with GPS distance calculation and one alert per route cycle.
- ETA prediction: implemented with distance-based arrival estimation.
- Blackspot image report: implemented with image picker, GPS, and report creation.
- Admin map view: implemented with report pins and dashboard cards.
- Waste guide: implemented with visual category cards.
- Kannada support: implemented for primary navigation and user-facing flows.
