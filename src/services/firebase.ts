import { FirebaseApp, getApp, getApps, initializeApp } from 'firebase/app';
import { getDatabase, onValue, push, ref, set, update } from 'firebase/database';
import { getDownloadURL, getStorage, ref as storageRef, uploadBytes } from 'firebase/storage';

export type ReportPayload = {
  title: string;
  location: string;
  severity: ReportSeverity;
  coordinate: {
    latitude: number;
    longitude: number;
  };
  imageUri?: string | null;
};

export type TractorLocationRecord = {
  latitude: number;
  longitude: number;
  etaMinutes?: number;
  routeProgress?: number;
  updatedAt?: string;
};

export type BlackspotReportRecord = {
  id: string;
  title: string;
  location: string;
  severity: ReportSeverity;
  status: 'Open' | 'Assigned' | 'Resolved';
  coordinate: {
    latitude: number;
    longitude: number;
  };
  imageUrl?: string | null;
  submittedAt: string;
};

type ReportSeverity = 'Low' | 'Medium' | 'High';

const firebaseConfig = {
  apiKey: process.env.EXPO_PUBLIC_FIREBASE_API_KEY,
  authDomain: process.env.EXPO_PUBLIC_FIREBASE_AUTH_DOMAIN,
  databaseURL: process.env.EXPO_PUBLIC_FIREBASE_DATABASE_URL,
  projectId: process.env.EXPO_PUBLIC_FIREBASE_PROJECT_ID,
  storageBucket: process.env.EXPO_PUBLIC_FIREBASE_STORAGE_BUCKET,
  messagingSenderId: process.env.EXPO_PUBLIC_FIREBASE_MESSAGING_SENDER_ID,
  appId: process.env.EXPO_PUBLIC_FIREBASE_APP_ID,
};

export function isFirebaseConfigured() {
  return Object.values(firebaseConfig).every(Boolean);
}

function getFirebaseApp(): FirebaseApp {
  if (!isFirebaseConfigured()) {
    throw new Error('Firebase environment variables are not configured.');
  }

  return getApps().length ? getApp() : initializeApp(firebaseConfig);
}

export async function saveBlackspotReport(payload: ReportPayload) {
  const app = getFirebaseApp();
  const database = getDatabase(app);
  const reportRef = push(ref(database, 'reports'));
  const reportId = reportRef.key ?? `report-${Date.now()}`;
  const imageUrl = payload.imageUri ? await uploadReportImage(reportId, payload.imageUri) : null;

  const reportRecord = {
    id: reportId,
    title: payload.title,
    location: payload.location,
    severity: payload.severity,
    status: 'Open',
    coordinate: payload.coordinate,
    imageUrl,
    submittedAt: new Date().toISOString(),
  };

  await set(reportRef, reportRecord);
  return reportRecord;
}

export function subscribeToTractorLocation(
  tractorId: string,
  onLocation: (location: TractorLocationRecord) => void,
  onError?: (error: Error) => void,
) {
  const app = getFirebaseApp();
  const database = getDatabase(app);
  const locationRef = ref(database, `tractors/${tractorId}/location`);

  return onValue(
    locationRef,
    (snapshot) => {
      const value = snapshot.val() as Partial<TractorLocationRecord> | null;

      if (typeof value?.latitude !== 'number' || typeof value?.longitude !== 'number') {
        return;
      }

      onLocation({
        latitude: value.latitude,
        longitude: value.longitude,
        etaMinutes: value.etaMinutes,
        routeProgress: value.routeProgress,
        updatedAt: value.updatedAt,
      });
    },
    (error) => onError?.(error),
  );
}

export function subscribeToBlackspotReports(
  onReports: (reports: BlackspotReportRecord[]) => void,
  onError?: (error: Error) => void,
) {
  const app = getFirebaseApp();
  const database = getDatabase(app);
  const reportsRef = ref(database, 'reports');

  return onValue(
    reportsRef,
    (snapshot) => {
      const value = snapshot.val() as Record<string, Partial<BlackspotReportRecord>> | null;

      if (!value) {
        onReports([]);
        return;
      }

      const reports = Object.entries(value)
        .map(([key, report]) => normalizeReportRecord(key, report))
        .filter((report): report is BlackspotReportRecord => Boolean(report))
        .sort((first, second) => second.submittedAt.localeCompare(first.submittedAt));

      onReports(reports);
    },
    (error) => onError?.(error),
  );
}

export async function updateBlackspotReportStatus(
  reportId: string,
  status: BlackspotReportRecord['status'],
) {
  const app = getFirebaseApp();
  const database = getDatabase(app);
  await update(ref(database, `reports/${reportId}`), {
    status,
    updatedAt: new Date().toISOString(),
  });
}

function normalizeReportRecord(
  key: string,
  report: Partial<BlackspotReportRecord>,
): BlackspotReportRecord | null {
  if (!report.title || !report.location || !report.coordinate) {
    return null;
  }

  return {
    id: report.id ?? key,
    title: report.title,
    location: report.location,
    severity: report.severity ?? 'Medium',
    status: report.status ?? 'Open',
    coordinate: report.coordinate,
    imageUrl: report.imageUrl ?? null,
    submittedAt: report.submittedAt ?? new Date().toISOString(),
  };
}

async function uploadReportImage(reportId: string, imageUri: string) {
  const app = getFirebaseApp();
  const response = await fetch(imageUri);
  const imageBlob = await response.blob();
  const storage = getStorage(app);
  const imageRef = storageRef(storage, `blackspot-reports/${reportId}.jpg`);

  await uploadBytes(imageRef, imageBlob);
  return getDownloadURL(imageRef);
}
