# Firebase Data Shape

Use this structure in Firebase Realtime Database for the demo village.

## Live tractor location

Path:

```text
tractors/primary/location
```

Example:

```json
{
  "latitude": 12.9841,
  "longitude": 77.5134,
  "etaMinutes": 5,
  "routeProgress": 64,
  "updatedAt": "2026-05-08T10:30:00.000Z"
}
```

The mobile app listens to this path when Firebase environment variables are configured. If this path is missing or Firebase is not configured, the app uses its built-in demo route simulation.

## Blackspot reports

Path:

```text
reports/{reportId}
```

Example:

```json
{
  "id": "-NvReportId",
  "title": "Waste piled near bus stop",
  "location": "Near Gram Panchayat office",
  "severity": "Medium",
  "status": "Open",
  "coordinate": {
    "latitude": 12.9841,
    "longitude": 77.5134
  },
  "imageUrl": "https://firebasestorage.googleapis.com/...",
  "submittedAt": "2026-05-08T10:30:00.000Z"
}
```

The admin dashboard listens to this path in realtime. Status buttons update the `status` field to one of:

```text
Open
Assigned
Resolved
```

## Storage

Blackspot photos upload to:

```text
blackspot-reports/{reportId}.jpg
```
