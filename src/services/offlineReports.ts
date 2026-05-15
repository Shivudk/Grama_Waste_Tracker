import AsyncStorage from '@react-native-async-storage/async-storage';

export type OfflineReport = {
  localId: string;
  title: string;
  location: string;
  status: 'Open' | 'Assigned' | 'Resolved';
  severity: ReportSeverity;
  coordinate: {
    latitude: number;
    longitude: number;
  };
  image: string;
  imageUri?: string | null;
  submittedAt: string;
  synced: boolean;
};

type ReportSeverity = 'Low' | 'Medium' | 'High';

const OFFLINE_REPORTS_KEY = 'gramaWaste.offlineReports';

export async function loadOfflineReports() {
  const rawReports = await AsyncStorage.getItem(OFFLINE_REPORTS_KEY);
  if (!rawReports) {
    return [];
  }

  try {
    return JSON.parse(rawReports) as OfflineReport[];
  } catch {
    return [];
  }
}

export async function saveOfflineReports(reports: OfflineReport[]) {
  await AsyncStorage.setItem(OFFLINE_REPORTS_KEY, JSON.stringify(reports));
}

export async function addOfflineReport(report: OfflineReport) {
  const reports = await loadOfflineReports();
  const nextReports = [report, ...reports.filter((item) => item.localId !== report.localId)];
  await saveOfflineReports(nextReports);
  return nextReports;
}

export async function markOfflineReportSynced(localId: string) {
  const reports = await loadOfflineReports();
  const nextReports = reports.map((report) =>
    report.localId === localId ? { ...report, synced: true } : report,
  );

  await saveOfflineReports(nextReports);
  return nextReports;
}

export async function updateOfflineReportStatus(
  localId: string,
  status: OfflineReport['status'],
) {
  const reports = await loadOfflineReports();
  const nextReports = reports.map((report) =>
    report.localId === localId ? { ...report, status } : report,
  );

  await saveOfflineReports(nextReports);
  return nextReports;
}
