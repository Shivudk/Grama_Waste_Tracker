import { StatusBar } from 'expo-status-bar';
import * as ImagePicker from 'expo-image-picker';
import * as Location from 'expo-location';
import * as Notifications from 'expo-notifications';
import * as Speech from 'expo-speech';
import { useEffect, useMemo, useState } from 'react';
import {
  Alert,
  Image,
  Platform,
  Pressable,
  SafeAreaView,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import {
  isFirebaseConfigured,
  saveBlackspotReport,
  subscribeToBlackspotReports,
  subscribeToTractorLocation,
  updateBlackspotReportStatus,
} from './src/services/firebase';
import {
  addOfflineReport,
  loadOfflineReports,
  markOfflineReportSynced,
  OfflineReport,
  updateOfflineReportStatus,
} from './src/services/offlineReports';

Notifications.setNotificationHandler({
  handleNotification: async () => ({
    shouldPlaySound: true,
    shouldSetBadge: false,
    shouldShowBanner: true,
    shouldShowList: true,
  }),
});

type Language = 'en' | 'kn';
type Tab = 'track' | 'report' | 'guide' | 'admin';
type ReportStatus = 'Open' | 'Assigned' | 'Resolved';
type ReportSeverity = 'Low' | 'Medium' | 'High';
type AdminFilter = 'All' | ReportStatus | ReportSeverity;

type Coordinate = {
  latitude: number;
  longitude: number;
};

type Tractor = Coordinate & {
  routeProgress: number;
  etaMinutes: number;
  lastUpdated: string;
};

type ArrivalAlertState = {
  routeCycle: number;
  notifiedAtEta: number | null;
};

const COLLECTION_SPEED_KMPH = 12;

type BlackspotReport = {
  id: string;
  title: string;
  location: string;
  status: ReportStatus;
  severity: ReportSeverity;
  coordinate: Coordinate;
  image: string;
  submittedAt: string;
  synced?: boolean;
};

const copy = {
  en: {
    appName: 'Grama-Waste Tracker',
    subtitle: 'Track the collection tractor, report blackspots, and learn segregation.',
    track: 'Live Track',
    report: 'Report',
    guide: 'Guide',
    admin: 'Admin',
    tractorNearby: 'Tractor is nearby',
    tractorMessage: 'The tractor will reach your location in',
    minutes: 'minutes',
    notify: 'Proximity alert is active',
    sourceLive: 'Firebase live sync',
    sourceDemo: 'Demo route simulation',
    voiceAlert: 'Voice alert',
    voiceOn: 'On',
    voiceOff: 'Off',
    distanceAway: 'away from you',
    distanceUnknown: 'Waiting for your GPS',
    etaPrediction: 'ETA prediction',
    speedBasis: 'Based on tractor distance and rural route speed',
    liveMap: 'Live village route',
    update: 'Updates every 2-3 seconds',
    userLocation: 'Your home',
    tractor: 'KacharaGaadi',
    route: 'collection route',
    reportTitle: 'Report a garbage blackspot',
    reportName: 'Short description',
    reportPlaceholder: 'Example: Waste piled near bus stop',
    reportLocation: 'Location note',
    locationPlaceholder: 'Example: Near Gram Panchayat office',
    severity: 'Severity',
    low: 'Low',
    medium: 'Medium',
    high: 'High',
    takePhoto: 'Take photo',
    addPhoto: 'Choose photo',
    attach: 'Photo and GPS will be attached',
    gpsReady: 'GPS location captured',
    submit: 'Submit report',
    saving: 'Submitting report...',
    guideTitle: 'Waste segregation guide',
    adminTitle: 'Panchayat report dashboard',
    openReports: 'Open reports',
    highPriority: 'High priority',
    resolved: 'Resolved',
    markAssigned: 'Assign',
    markResolved: 'Resolve',
    firebaseReports: 'Firebase reports',
    localReports: 'Local demo reports',
    offlineReady: 'Offline storage ready',
    pendingSync: 'Pending sync',
    all: 'All',
  },
  kn: {
    appName: 'ಗ್ರಾಮ ವೇಸ್ಟ್ ಟ್ರ್ಯಾಕರ್',
    subtitle: 'ಕಸ ವಾಹನವನ್ನು ಟ್ರ್ಯಾಕ್ ಮಾಡಿ, ಕಸದ ಸ್ಥಳಗಳನ್ನು ವರದಿ ಮಾಡಿ.',
    track: 'ಲೈವ್ ಟ್ರ್ಯಾಕ್',
    report: 'ವರದಿ',
    guide: 'ಮಾರ್ಗದರ್ಶಿ',
    admin: 'ನಿರ್ವಹಣೆ',
    tractorNearby: 'ಟ್ರ್ಯಾಕ್ಟರ್ ಹತ್ತಿರದಲ್ಲಿದೆ',
    tractorMessage: 'ಟ್ರ್ಯಾಕ್ಟರ್ ನಿಮ್ಮ ಸ್ಥಳಕ್ಕೆ ತಲುಪಲು',
    minutes: 'ನಿಮಿಷ',
    notify: 'ಹತ್ತಿರದ ಎಚ್ಚರಿಕೆ ಸಕ್ರಿಯವಾಗಿದೆ',
    sourceLive: 'Firebase ಲೈವ್ ಸಿಂಕ್',
    sourceDemo: 'ಡೆಮೋ ಮಾರ್ಗ ಸಿಮ್ಯುಲೇಶನ್',
    voiceAlert: 'ಧ್ವನಿ ಎಚ್ಚರಿಕೆ',
    voiceOn: 'ಆನ್',
    voiceOff: 'ಆಫ್',
    distanceAway: 'ನಿಮ್ಮಿಂದ ದೂರ',
    distanceUnknown: 'ನಿಮ್ಮ GPS ಗಾಗಿ ಕಾಯುತ್ತಿದೆ',
    etaPrediction: 'ETA ಅಂದಾಜು',
    speedBasis: 'ಟ್ರ್ಯಾಕ್ಟರ್ ದೂರ ಮತ್ತು ಗ್ರಾಮ ಮಾರ್ಗದ ವೇಗ ಆಧಾರಿತ',
    liveMap: 'ಗ್ರಾಮದ ಲೈವ್ ಮಾರ್ಗ',
    update: 'ಪ್ರತಿ 2-3 ಸೆಕೆಂಡಿಗೆ ನವೀಕರಣ',
    userLocation: 'ನಿಮ್ಮ ಮನೆ',
    tractor: 'ಕಚರಾ ಗಾಡಿ',
    route: 'ಸಂಗ್ರಹ ಮಾರ್ಗ',
    reportTitle: 'ಕಸದ ಕಪ್ಪು ಸ್ಥಳ ವರದಿ ಮಾಡಿ',
    reportName: 'ಸಣ್ಣ ವಿವರಣೆ',
    reportPlaceholder: 'ಉದಾ: ಬಸ್ ನಿಲ್ದಾಣದ ಬಳಿ ಕಸ',
    reportLocation: 'ಸ್ಥಳದ ವಿವರ',
    locationPlaceholder: 'ಉದಾ: ಗ್ರಾಮ ಪಂಚಾಯತ್ ಕಚೇರಿ ಬಳಿ',
    severity: 'ತೀವ್ರತೆ',
    low: 'ಕಡಿಮೆ',
    medium: 'ಮಧ್ಯಮ',
    high: 'ಹೆಚ್ಚು',
    takePhoto: 'ಫೋಟೋ ತೆಗೆಯಿರಿ',
    addPhoto: 'ಫೋಟೋ ಆಯ್ಕೆಮಾಡಿ',
    attach: 'ಫೋಟೋ ಮತ್ತು GPS ಸ್ಥಳ ಸೇರಿಸಲಾಗುತ್ತದೆ',
    gpsReady: 'GPS ಸ್ಥಳ ಸಿದ್ಧವಾಗಿದೆ',
    submit: 'ವರದಿ ಸಲ್ಲಿಸಿ',
    saving: 'ವರದಿ ಸಲ್ಲಿಸಲಾಗುತ್ತಿದೆ...',
    guideTitle: 'ಕಸ ವಿಂಗಡಣೆ ಮಾರ್ಗದರ್ಶಿ',
    adminTitle: 'ಪಂಚಾಯತ್ ವರದಿ ಡ್ಯಾಶ್ಬೋರ್ಡ್',
    openReports: 'ತೆರೆದ ವರದಿ',
    highPriority: 'ಹೆಚ್ಚಿನ ಆದ್ಯತೆ',
    resolved: 'ಪರಿಹರಿಸಲಾಗಿದೆ',
    markAssigned: 'ನಿಯೋಜಿಸಿ',
    markResolved: 'ಪರಿಹರಿಸಿ',
    firebaseReports: 'Firebase ವರದಿಗಳು',
    localReports: 'ಸ್ಥಳೀಯ ಡೆಮೋ ವರದಿಗಳು',
    offlineReady: 'ಆಫ್‌ಲೈನ್ ಸಂಗ್ರಹ ಸಿದ್ಧವಾಗಿದೆ',
    pendingSync: 'ಸಿಂಕ್ ಬಾಕಿ',
    all: 'ಎಲ್ಲ',
  },
};

const wasteGuide = [
  {
    type: 'Dry waste',
    kannada: 'ಒಣ ಕಸ',
    color: '#2F80ED',
    icon: '□',
    examples: 'Paper, plastic, glass, metal',
  },
  {
    type: 'Wet waste',
    kannada: 'ಒದ್ದೆ ಕಸ',
    color: '#219653',
    icon: '●',
    examples: 'Food scraps, vegetable peels, garden waste',
  },
  {
    type: 'Hazardous waste',
    kannada: 'ಅಪಾಯಕಾರಿ ಕಸ',
    color: '#EB5757',
    icon: '!',
    examples: 'Batteries, bulbs, chemicals, medicines',
  },
];

const initialReports: BlackspotReport[] = [
  {
    id: 'GW-104',
    title: 'Waste pile near school compound',
    location: 'Govt School Road',
    status: 'Open',
    severity: 'High',
    coordinate: { latitude: 12.9866, longitude: 77.5121 },
    image:
      'https://images.unsplash.com/photo-1604187351574-c75ca79f5807?auto=format&fit=crop&w=900&q=80',
    submittedAt: 'Today, 8:40 AM',
  },
  {
    id: 'GW-103',
    title: 'Drain blocked by plastic bags',
    location: 'Market cross',
    status: 'Assigned',
    severity: 'Medium',
    coordinate: { latitude: 12.9822, longitude: 77.5161 },
    image:
      'https://images.unsplash.com/photo-1532996122724-e3c354a0b15b?auto=format&fit=crop&w=900&q=80',
    submittedAt: 'Yesterday, 5:10 PM',
  },
  {
    id: 'GW-102',
    title: 'Cleaned dumping point',
    location: 'Lake bund',
    status: 'Resolved',
    severity: 'Low',
    coordinate: { latitude: 12.9799, longitude: 77.5082 },
    image:
      'https://images.unsplash.com/photo-1528323273322-d81458248d40?auto=format&fit=crop&w=900&q=80',
    submittedAt: 'May 6, 2026',
  },
];

const route = [
  { x: 13, y: 72 },
  { x: 27, y: 58 },
  { x: 42, y: 61 },
  { x: 55, y: 45 },
  { x: 70, y: 42 },
  { x: 84, y: 26 },
];

const home = { x: 72, y: 36 };

export default function App() {
  const [tab, setTab] = useState<Tab>('track');
  const [language, setLanguage] = useState<Language>('en');
  const [tractor, setTractor] = useState<Tractor>({
    latitude: 12.981,
    longitude: 77.509,
    routeProgress: 18,
    etaMinutes: 9,
    lastUpdated: 'just now',
  });
  const [reports, setReports] = useState(initialReports);
  const [title, setTitle] = useState('');
  const [location, setLocation] = useState('');
  const [selectedImage, setSelectedImage] = useState<string | null>(null);
  const [userLocation, setUserLocation] = useState<Coordinate | null>(null);
  const [isSavingReport, setIsSavingReport] = useState(false);
  const [trackingSource, setTrackingSource] = useState<'live' | 'demo'>('demo');
  const [reportsSource, setReportsSource] = useState<'live' | 'demo'>('demo');
  const [voiceAlertsEnabled, setVoiceAlertsEnabled] = useState(true);
  const [reportSeverity, setReportSeverity] = useState<ReportSeverity>('Medium');
  const [adminFilter, setAdminFilter] = useState<AdminFilter>('All');
  const [arrivalAlertState, setArrivalAlertState] = useState<ArrivalAlertState>({
    routeCycle: 0,
    notifiedAtEta: null,
  });
  const t = copy[language];

  const tractorDistanceMeters = useMemo(
    () => (userLocation ? distanceBetweenMeters(userLocation, tractor) : null),
    [tractor, userLocation],
  );
  const predictedEtaMinutes = useMemo(
    () =>
      tractorDistanceMeters === null
        ? tractor.etaMinutes
        : estimateEtaFromDistance(tractorDistanceMeters),
    [tractor.etaMinutes, tractorDistanceMeters],
  );

  useEffect(() => {
    const prepareDeviceServices = async () => {
      if (Platform.OS !== 'web') {
        await Notifications.requestPermissionsAsync();
      }

      const locationPermission = await Location.requestForegroundPermissionsAsync();
      if (locationPermission.status === 'granted') {
        const current = await Location.getCurrentPositionAsync({});
        setUserLocation({
          latitude: current.coords.latitude,
          longitude: current.coords.longitude,
        });
      } else {
        setUserLocation({ latitude: 12.9841, longitude: 77.5134 });
      }
    };

    prepareDeviceServices().catch(() => {
      setUserLocation({ latitude: 12.9841, longitude: 77.5134 });
    });
  }, []);

  useEffect(() => {
    loadOfflineReports()
      .then((offlineReports) => {
        if (offlineReports.length > 0) {
          setReports((items) => mergeReports(offlineReports.map(mapOfflineReport), items));
        }
      })
      .catch(() => undefined);
  }, []);

  useEffect(() => {
    if (isFirebaseConfigured()) {
      try {
        const unsubscribe = subscribeToTractorLocation(
          'primary',
          (location) => {
            setTrackingSource('live');
            setTractor((current) => {
              const routeProgress = location.routeProgress ?? current.routeProgress;

              return {
                latitude: location.latitude,
                longitude: location.longitude,
                routeProgress,
                etaMinutes: location.etaMinutes ?? estimateEtaMinutes(routeProgress),
                lastUpdated: formatUpdatedAt(location.updatedAt),
              };
            });
          },
          () => setTrackingSource('demo'),
        );

        return unsubscribe;
      } catch {
        setTrackingSource('demo');
      }
    }

    const timer = setInterval(() => {
      setTractor((current) => {
        const nextProgress = current.routeProgress >= 88 ? 18 : current.routeProgress + 7;
        if (nextProgress < current.routeProgress) {
          setArrivalAlertState((state) => ({
            routeCycle: state.routeCycle + 1,
            notifiedAtEta: null,
          }));
        }

        return {
          latitude: current.latitude + 0.0004,
          longitude: current.longitude + 0.0005,
          routeProgress: nextProgress,
          etaMinutes: estimateEtaMinutes(nextProgress),
          lastUpdated: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
        };
      });
    }, 2600);

    return () => clearInterval(timer);
  }, []);

  useEffect(() => {
    const isNearEnough = tractorDistanceMeters === null || tractorDistanceMeters <= 700;
    const shouldNotify =
      predictedEtaMinutes <= 5 &&
      isNearEnough &&
      arrivalAlertState.notifiedAtEta !== arrivalAlertState.routeCycle;

    if (shouldNotify) {
      const alertMessage = `${t.tractorMessage} ${predictedEtaMinutes} ${t.minutes}.`;
      Alert.alert(t.tractorNearby, alertMessage);
      setArrivalAlertState((state) => ({
        ...state,
        notifiedAtEta: state.routeCycle,
      }));
      if (voiceAlertsEnabled) {
        Speech.stop();
        Speech.speak(alertMessage, {
          language: language === 'kn' ? 'kn-IN' : 'en-IN',
          pitch: 1,
          rate: 0.9,
        });
      }
      if (Platform.OS !== 'web') {
        Notifications.scheduleNotificationAsync({
          content: {
            title: t.tractorNearby,
            body: alertMessage,
          },
          trigger: null,
        }).catch(() => undefined);
      }
    }
  }, [
    arrivalAlertState.notifiedAtEta,
    arrivalAlertState.routeCycle,
    language,
    t,
    tractorDistanceMeters,
    predictedEtaMinutes,
    voiceAlertsEnabled,
  ]);

  useEffect(() => {
    if (!isFirebaseConfigured()) {
      return undefined;
    }

    try {
      return subscribeToBlackspotReports(
        (remoteReports) => {
          setReportsSource('live');
          setReports(remoteReports.map(mapRemoteReport));
        },
        () => setReportsSource('demo'),
      );
    } catch {
      setReportsSource('demo');
      return undefined;
    }
  }, []);

  useEffect(() => {
    if (!isFirebaseConfigured()) {
      return;
    }

    loadOfflineReports()
      .then(async (offlineReports) => {
        const pendingReports = offlineReports.filter((report) => !report.synced);

        for (const report of pendingReports) {
          try {
            await saveBlackspotReport({
              title: report.title,
              location: report.location,
              severity: report.severity,
              coordinate: report.coordinate,
              imageUri: report.imageUri,
            });
            await markOfflineReportSynced(report.localId);
          } catch {
            return;
          }
        }
      })
      .catch(() => undefined);
  }, []);

  const stats = useMemo(
    () => ({
      open: reports.filter((item) => item.status !== 'Resolved').length,
      high: reports.filter((item) => item.severity === 'High').length,
      resolved: reports.filter((item) => item.status === 'Resolved').length,
    }),
    [reports],
  );

  const filteredReports = useMemo(
    () =>
      reports.filter((report) => {
        if (adminFilter === 'All') {
          return true;
        }

        return report.status === adminFilter || report.severity === adminFilter;
      }),
    [adminFilter, reports],
  );

  const pickImage = async () => {
    const permission = await ImagePicker.requestMediaLibraryPermissionsAsync();
    if (permission.status !== 'granted') {
      Alert.alert('Permission needed', 'Please allow photo access to attach blackspot images.');
      return;
    }

    const result = await ImagePicker.launchImageLibraryAsync({
      allowsEditing: true,
      aspect: [4, 3],
      quality: 0.8,
    });

    if (!result.canceled) {
      setSelectedImage(result.assets[0].uri);
    }
  };

  const takePhoto = async () => {
    const permission = await ImagePicker.requestCameraPermissionsAsync();
    if (permission.status !== 'granted') {
      Alert.alert('Permission needed', 'Please allow camera access to capture blackspot images.');
      return;
    }

    const result = await ImagePicker.launchCameraAsync({
      allowsEditing: true,
      aspect: [4, 3],
      quality: 0.8,
    });

    if (!result.canceled) {
      setSelectedImage(result.assets[0].uri);
    }
  };

  const submitReport = async () => {
    if (!title.trim() || !location.trim()) {
      Alert.alert('Missing details', 'Please add a description and location note.');
      return;
    }

    const coordinate = userLocation ?? { latitude: 12.9841, longitude: 77.5134 };
    const fallbackImage =
      selectedImage ??
      'https://images.unsplash.com/photo-1611284446314-60a58ac0deb9?auto=format&fit=crop&w=900&q=80';
    const localId = `local-${Date.now()}`;
    const offlineReport: OfflineReport = {
      localId,
      title: title.trim(),
      location: location.trim(),
      status: 'Open',
      severity: reportSeverity,
      coordinate,
      image: fallbackImage,
      imageUri: selectedImage,
      submittedAt: new Date().toISOString(),
      synced: false,
    };
    setIsSavingReport(true);

    if (isFirebaseConfigured()) {
      try {
        await saveBlackspotReport({
          title: title.trim(),
          location: location.trim(),
          severity: reportSeverity,
          coordinate,
          imageUri: selectedImage,
        });
        offlineReport.synced = true;
      } catch {
        Alert.alert('Demo mode', 'Firebase save failed, so this report was kept locally for the demo.');
      }
    }

    await addOfflineReport(offlineReport);

    const newReport: BlackspotReport = {
      id: localId,
      title: title.trim(),
      location: location.trim(),
      status: 'Open',
      severity: reportSeverity,
      coordinate,
      image: fallbackImage,
      submittedAt: 'Just now',
      synced: offlineReport.synced,
    };

    setReports((items) => [newReport, ...items]);
    setTitle('');
    setLocation('');
    setSelectedImage(null);
    setReportSeverity('Medium');
    setIsSavingReport(false);
    Alert.alert('Report submitted', 'The Panchayat dashboard has received this blackspot report.');
  };

  const changeReportStatus = async (reportId: string, status: ReportStatus) => {
    setReports((items) =>
      items.map((item) => (item.id === reportId ? { ...item, status } : item)),
    );

    if (reportId.startsWith('local-')) {
      await updateOfflineReportStatus(reportId, status);
      return;
    }

    if (isFirebaseConfigured()) {
      try {
        await updateBlackspotReportStatus(reportId, status);
      } catch {
        Alert.alert('Demo mode', 'Firebase update failed, so the status was changed locally.');
        setReportsSource('demo');
      }
    }
  };

  return (
    <SafeAreaView style={styles.safe}>
      <StatusBar style="dark" />
      <View style={styles.app}>
        <View style={styles.header}>
          <View style={styles.brandMark}>
            <Text style={styles.brandMarkText}>G</Text>
          </View>
          <View style={styles.headerText}>
            <Text style={styles.title}>{t.appName}</Text>
            <Text style={styles.subtitle}>{t.subtitle}</Text>
          </View>
          <Pressable
            accessibilityRole="button"
            style={styles.languageButton}
            onPress={() => setLanguage(language === 'en' ? 'kn' : 'en')}
          >
            <Text style={styles.languageText}>{language === 'en' ? 'ಕನ್ನಡ' : 'EN'}</Text>
          </Pressable>
        </View>

        <View style={styles.tabs}>
          {(['track', 'report', 'guide', 'admin'] as Tab[]).map((item) => (
            <Pressable
              key={item}
              accessibilityRole="tab"
              style={[styles.tab, tab === item && styles.activeTab]}
              onPress={() => setTab(item)}
            >
              <Text style={[styles.tabText, tab === item && styles.activeTabText]}>{t[item]}</Text>
            </Pressable>
          ))}
        </View>

        <ScrollView contentContainerStyle={styles.content} showsVerticalScrollIndicator={false}>
          {tab === 'track' && (
            <TrackScreen
              tractor={tractor}
              distanceMeters={tractorDistanceMeters}
              predictedEtaMinutes={predictedEtaMinutes}
              trackingSource={trackingSource}
              voiceAlertsEnabled={voiceAlertsEnabled}
              setVoiceAlertsEnabled={setVoiceAlertsEnabled}
              t={t}
            />
          )}
          {tab === 'report' && (
            <ReportScreen
              t={t}
              title={title}
              location={location}
              reportSeverity={reportSeverity}
              setTitle={setTitle}
              setLocation={setLocation}
              setReportSeverity={setReportSeverity}
              selectedImage={selectedImage}
              userLocation={userLocation}
              isSavingReport={isSavingReport}
              takePhoto={takePhoto}
              pickImage={pickImage}
              submitReport={submitReport}
            />
          )}
          {tab === 'guide' && <GuideScreen t={t} language={language} />}
          {tab === 'admin' && (
            <AdminScreen
              reports={filteredReports}
              selectedFilter={adminFilter}
              setSelectedFilter={setAdminFilter}
              reportsSource={reportsSource}
              stats={stats}
              t={t}
              changeReportStatus={changeReportStatus}
            />
          )}
        </ScrollView>
      </View>
    </SafeAreaView>
  );
}

function TrackScreen({
  tractor,
  distanceMeters,
  predictedEtaMinutes,
  trackingSource,
  voiceAlertsEnabled,
  setVoiceAlertsEnabled,
  t,
}: {
  tractor: Tractor;
  distanceMeters: number | null;
  predictedEtaMinutes: number;
  trackingSource: 'live' | 'demo';
  voiceAlertsEnabled: boolean;
  setVoiceAlertsEnabled: (enabled: boolean) => void;
  t: (typeof copy)['en'];
}) {
  return (
    <View style={styles.screen}>
      <View style={styles.alertPanel}>
        <View>
          <Text style={styles.panelEyebrow}>{t.notify}</Text>
          <Text style={styles.alertTitle}>{t.tractorMessage}</Text>
          <Text style={styles.alertMeta}>
            {distanceMeters === null
              ? t.distanceUnknown
              : `${formatDistance(distanceMeters)} ${t.distanceAway}`}
          </Text>
        </View>
        <View style={styles.etaBadge}>
          <Text style={styles.etaNumber}>{predictedEtaMinutes}</Text>
          <Text style={styles.etaLabel}>{t.minutes}</Text>
        </View>
      </View>

      <View style={styles.predictionPanel}>
        <View>
          <Text style={styles.voiceTitle}>{t.etaPrediction}</Text>
          <Text style={styles.muted}>{t.speedBasis}</Text>
        </View>
        <View style={styles.predictionBadge}>
          <Text style={styles.predictionValue}>{predictedEtaMinutes}</Text>
          <Text style={styles.predictionLabel}>{t.minutes}</Text>
        </View>
      </View>

      <View style={styles.mapHeader}>
        <View>
          <Text style={styles.sectionTitle}>{t.liveMap}</Text>
          <Text style={styles.muted}>
            {t.update} - {trackingSource === 'live' ? t.sourceLive : t.sourceDemo}
          </Text>
        </View>
        <Text style={styles.timestamp}>{tractor.lastUpdated}</Text>
      </View>
      <VillageMap progress={tractor.routeProgress} reports={[]} showReports={false} />

      <View style={styles.legendRow}>
        <Legend color="#F2994A" label={t.tractor} />
        <Legend color="#2F80ED" label={t.userLocation} />
        <Legend color="#6FCF97" label={t.route} />
      </View>

      <View style={styles.voicePanel}>
        <View>
          <Text style={styles.voiceTitle}>{t.voiceAlert}</Text>
          <Text style={styles.muted}>{voiceAlertsEnabled ? t.voiceOn : t.voiceOff}</Text>
        </View>
        <Pressable
          accessibilityRole="switch"
          accessibilityState={{ checked: voiceAlertsEnabled }}
          style={[styles.switchTrack, voiceAlertsEnabled && styles.switchTrackActive]}
          onPress={() => setVoiceAlertsEnabled(!voiceAlertsEnabled)}
        >
          <View style={[styles.switchThumb, voiceAlertsEnabled && styles.switchThumbActive]} />
        </Pressable>
      </View>
    </View>
  );
}

function ReportScreen({
  t,
  title,
  location,
  reportSeverity,
  setTitle,
  setLocation,
  setReportSeverity,
  selectedImage,
  userLocation,
  isSavingReport,
  takePhoto,
  pickImage,
  submitReport,
}: {
  t: (typeof copy)['en'];
  title: string;
  location: string;
  reportSeverity: ReportSeverity;
  setTitle: (value: string) => void;
  setLocation: (value: string) => void;
  setReportSeverity: (severity: ReportSeverity) => void;
  selectedImage: string | null;
  userLocation: Coordinate | null;
  isSavingReport: boolean;
  takePhoto: () => void;
  pickImage: () => void;
  submitReport: () => void;
}) {
  return (
    <View style={styles.screen}>
      <Text style={styles.sectionTitle}>{t.reportTitle}</Text>
      <Image
        style={styles.reportImage}
        source={{
          uri:
            selectedImage ??
            'https://images.unsplash.com/photo-1592919505780-303950717480?auto=format&fit=crop&w=1200&q=80',
        }}
      />
      <View style={styles.photoActions}>
        <Pressable style={styles.secondaryButton} onPress={takePhoto}>
          <Text style={styles.secondaryButtonText}>{t.takePhoto}</Text>
        </Pressable>
        <Pressable style={styles.secondaryButton} onPress={pickImage}>
          <Text style={styles.secondaryButtonText}>{t.addPhoto}</Text>
        </Pressable>
      </View>
      <Text style={styles.label}>{t.reportName}</Text>
      <TextInput
        style={styles.input}
        value={title}
        onChangeText={setTitle}
        placeholder={t.reportPlaceholder}
        placeholderTextColor="#7B8B83"
      />
      <Text style={styles.label}>{t.reportLocation}</Text>
      <TextInput
        style={[styles.input, styles.multiline]}
        value={location}
        onChangeText={setLocation}
        placeholder={t.locationPlaceholder}
        placeholderTextColor="#7B8B83"
        multiline
      />
      <Text style={styles.label}>{t.severity}</Text>
      <View style={styles.segmentedControl}>
        {(['Low', 'Medium', 'High'] as ReportSeverity[]).map((severity) => (
          <Pressable
            key={severity}
            style={[styles.segment, reportSeverity === severity && styles.activeSegment]}
            onPress={() => setReportSeverity(severity)}
          >
            <Text
              style={[
                styles.segmentText,
                reportSeverity === severity && styles.activeSegmentText,
              ]}
            >
              {severity === 'Low' ? t.low : severity === 'Medium' ? t.medium : t.high}
            </Text>
          </Pressable>
        ))}
      </View>
      <View style={styles.gpsPanel}>
        <Text style={styles.gpsIcon}>⌖</Text>
        <Text style={styles.gpsText}>
          {userLocation
            ? `${t.gpsReady}: ${userLocation.latitude.toFixed(4)}, ${userLocation.longitude.toFixed(4)}`
            : t.attach}
        </Text>
      </View>
      <Pressable
        disabled={isSavingReport}
        style={[styles.primaryButton, isSavingReport && styles.disabledButton]}
        onPress={submitReport}
      >
        <Text style={styles.primaryButtonText}>{isSavingReport ? t.saving : t.submit}</Text>
      </Pressable>
    </View>
  );
}

function GuideScreen({ t, language }: { t: (typeof copy)['en']; language: Language }) {
  return (
    <View style={styles.screen}>
      <Text style={styles.sectionTitle}>{t.guideTitle}</Text>
      {wasteGuide.map((item) => (
        <View key={item.type} style={styles.guideCard}>
          <View style={[styles.guideIcon, { backgroundColor: item.color }]}>
            <Text style={styles.guideIconText}>{item.icon}</Text>
          </View>
          <View style={styles.guideText}>
            <Text style={styles.guideTitle}>{language === 'kn' ? item.kannada : item.type}</Text>
            <Text style={styles.muted}>{item.examples}</Text>
          </View>
        </View>
      ))}
    </View>
  );
}

function AdminScreen({
  reports,
  selectedFilter,
  setSelectedFilter,
  reportsSource,
  stats,
  t,
  changeReportStatus,
}: {
  reports: BlackspotReport[];
  selectedFilter: AdminFilter;
  setSelectedFilter: (filter: AdminFilter) => void;
  reportsSource: 'live' | 'demo';
  stats: { open: number; high: number; resolved: number };
  t: (typeof copy)['en'];
  changeReportStatus: (reportId: string, status: ReportStatus) => void;
}) {
  return (
    <View style={styles.screen}>
      <View style={styles.mapHeader}>
        <Text style={styles.sectionTitle}>{t.adminTitle}</Text>
        <Text style={styles.timestamp}>
          {reportsSource === 'live' ? t.firebaseReports : t.localReports}
        </Text>
      </View>
      <View style={styles.statsRow}>
        <Stat value={stats.open} label={t.openReports} />
        <Stat value={stats.high} label={t.highPriority} />
        <Stat value={stats.resolved} label={t.resolved} />
      </View>
      <ScrollView
        horizontal
        contentContainerStyle={styles.filterRow}
        showsHorizontalScrollIndicator={false}
      >
        {(['All', 'Open', 'Assigned', 'Resolved', 'High'] as AdminFilter[]).map((filter) => (
          <Pressable
            key={filter}
            style={[styles.filterChip, selectedFilter === filter && styles.activeFilterChip]}
            onPress={() => setSelectedFilter(filter)}
          >
            <Text
              style={[
                styles.filterChipText,
                selectedFilter === filter && styles.activeFilterChipText,
              ]}
            >
              {filter === 'All'
                ? t.all
                : filter === 'High'
                  ? t.high
                  : filter}
            </Text>
          </Pressable>
        ))}
      </ScrollView>
      <VillageMap progress={62} reports={reports} showReports />
      {reports.map((report) => (
        <View key={report.id} style={styles.reportCard}>
          <Image style={styles.reportThumb} source={{ uri: report.image }} />
          <View style={styles.reportBody}>
            <View style={styles.reportTopLine}>
              <Text style={styles.reportId}>{report.id}</Text>
              <View style={styles.reportBadges}>
                <Text style={[styles.status, styles[`severity${report.severity}`]]}>
                  {report.severity}
                </Text>
                <Text style={[styles.status, styles[`status${report.status}`]]}>{report.status}</Text>
              </View>
            </View>
            <Text style={styles.reportTitle}>{report.title}</Text>
            <Text style={styles.muted}>
              {report.location} - {report.submittedAt}
            </Text>
            {report.synced === false && (
              <Text style={styles.syncBadge}>{t.pendingSync}</Text>
            )}
            <View style={styles.statusActions}>
              {report.status === 'Open' && (
                <Pressable
                  style={styles.statusButton}
                  onPress={() => changeReportStatus(report.id, 'Assigned')}
                >
                  <Text style={styles.statusButtonText}>{t.markAssigned}</Text>
                </Pressable>
              )}
              {report.status !== 'Resolved' && (
                <Pressable
                  style={[styles.statusButton, styles.resolveButton]}
                  onPress={() => changeReportStatus(report.id, 'Resolved')}
                >
                  <Text style={[styles.statusButtonText, styles.resolveButtonText]}>
                    {t.markResolved}
                  </Text>
                </Pressable>
              )}
            </View>
          </View>
        </View>
      ))}
    </View>
  );
}

function VillageMap({
  progress,
  reports,
  showReports,
}: {
  progress: number;
  reports: BlackspotReport[];
  showReports: boolean;
}) {
  const tractorPoint = pointOnRoute(progress);

  return (
    <View style={styles.map}>
      <View style={[styles.road, styles.roadOne]} />
      <View style={[styles.road, styles.roadTwo]} />
      <View style={[styles.road, styles.roadThree]} />
      {route.map((point, index) => (
        <View
          key={`${point.x}-${point.y}`}
          style={[
            styles.routeDot,
            { left: `${point.x}%`, top: `${point.y}%` },
            index === 0 && styles.routeStart,
          ]}
        />
      ))}
      <View style={[styles.homePin, { left: `${home.x}%`, top: `${home.y}%` }]}>
        <Text style={styles.pinText}>H</Text>
      </View>
      <View style={[styles.tractorPin, { left: `${tractorPoint.x}%`, top: `${tractorPoint.y}%` }]}>
        <Text style={styles.pinText}>T</Text>
      </View>
      {showReports &&
        reports.slice(0, 3).map((report, index) => (
          <View
            key={report.id}
            style={[
              styles.reportPin,
              {
                left: `${24 + index * 18}%`,
                top: `${33 + index * 13}%`,
                backgroundColor: report.severity === 'High' ? '#EB5757' : '#F2C94C',
              },
            ]}
          >
            <Text style={styles.pinText}>!</Text>
          </View>
        ))}
    </View>
  );
}

function pointOnRoute(progress: number) {
  const clamped = Math.max(0, Math.min(100, progress));
  const segment = Math.min(route.length - 2, Math.floor((clamped / 100) * (route.length - 1)));
  const segmentProgress = (clamped / 100) * (route.length - 1) - segment;
  const start = route[segment];
  const end = route[segment + 1];

  return {
    x: start.x + (end.x - start.x) * segmentProgress,
    y: start.y + (end.y - start.y) * segmentProgress,
  };
}

function estimateEtaMinutes(routeProgress: number) {
  return Math.max(1, Math.round((88 - routeProgress) / 8));
}

function estimateEtaFromDistance(distanceMeters: number) {
  const metersPerMinute = (COLLECTION_SPEED_KMPH * 1000) / 60;
  return Math.max(1, Math.ceil(distanceMeters / metersPerMinute));
}

function formatUpdatedAt(updatedAt?: string) {
  if (!updatedAt) {
    return new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  }

  const parsed = new Date(updatedAt);
  if (Number.isNaN(parsed.getTime())) {
    return updatedAt;
  }

  return parsed.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

function distanceBetweenMeters(first: Coordinate, second: Coordinate) {
  const earthRadiusMeters = 6371000;
  const latitudeDelta = toRadians(second.latitude - first.latitude);
  const longitudeDelta = toRadians(second.longitude - first.longitude);
  const firstLatitude = toRadians(first.latitude);
  const secondLatitude = toRadians(second.latitude);

  const haversine =
    Math.sin(latitudeDelta / 2) * Math.sin(latitudeDelta / 2) +
    Math.cos(firstLatitude) *
      Math.cos(secondLatitude) *
      Math.sin(longitudeDelta / 2) *
      Math.sin(longitudeDelta / 2);

  return 2 * earthRadiusMeters * Math.atan2(Math.sqrt(haversine), Math.sqrt(1 - haversine));
}

function toRadians(value: number) {
  return (value * Math.PI) / 180;
}

function formatDistance(distanceMeters: number) {
  if (distanceMeters >= 1000) {
    return `${(distanceMeters / 1000).toFixed(1)} km`;
  }

  return `${Math.round(distanceMeters)} m`;
}

function mapRemoteReport(report: {
  id: string;
  title: string;
  location: string;
  severity: 'Low' | 'Medium' | 'High';
  status: ReportStatus;
  coordinate: Coordinate;
  imageUrl?: string | null;
  submittedAt: string;
}): BlackspotReport {
  return {
    id: report.id,
    title: report.title,
    location: report.location,
    status: report.status,
    severity: report.severity,
    coordinate: report.coordinate,
    image:
      report.imageUrl ??
      'https://images.unsplash.com/photo-1611284446314-60a58ac0deb9?auto=format&fit=crop&w=900&q=80',
    submittedAt: formatReportDate(report.submittedAt),
    synced: true,
  };
}

function mapOfflineReport(report: OfflineReport): BlackspotReport {
  return {
    id: report.localId,
    title: report.title,
    location: report.location,
    status: report.status,
    severity: report.severity,
    coordinate: report.coordinate,
    image: report.image,
    submittedAt: report.synced ? formatReportDate(report.submittedAt) : 'Saved offline',
    synced: report.synced,
  };
}

function mergeReports(primary: BlackspotReport[], secondary: BlackspotReport[]) {
  const byId = new Map<string, BlackspotReport>();

  [...secondary, ...primary].forEach((report) => {
    byId.set(report.id, report);
  });

  return Array.from(byId.values());
}

function formatReportDate(value: string) {
  const parsed = new Date(value);
  if (Number.isNaN(parsed.getTime())) {
    return value;
  }

  return parsed.toLocaleString([], {
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

function Legend({ color, label }: { color: string; label: string }) {
  return (
    <View style={styles.legend}>
      <View style={[styles.legendDot, { backgroundColor: color }]} />
      <Text style={styles.legendText}>{label}</Text>
    </View>
  );
}

function Stat({ value, label }: { value: number; label: string }) {
  return (
    <View style={styles.stat}>
      <Text style={styles.statValue}>{value}</Text>
      <Text style={styles.statLabel}>{label}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  safe: {
    flex: 1,
    backgroundColor: '#F4F7F1',
  },
  app: {
    flex: 1,
    paddingHorizontal: 18,
    paddingTop: 12,
  },
  header: {
    alignItems: 'center',
    flexDirection: 'row',
    gap: 12,
    paddingBottom: 14,
  },
  brandMark: {
    alignItems: 'center',
    backgroundColor: '#145A32',
    borderRadius: 8,
    height: 44,
    justifyContent: 'center',
    width: 44,
  },
  brandMarkText: {
    color: '#FFFFFF',
    fontSize: 24,
    fontWeight: '800',
  },
  headerText: {
    flex: 1,
  },
  title: {
    color: '#113C2B',
    fontSize: 21,
    fontWeight: '800',
  },
  subtitle: {
    color: '#52635A',
    fontSize: 12,
    lineHeight: 17,
    marginTop: 2,
  },
  languageButton: {
    alignItems: 'center',
    backgroundColor: '#FFFFFF',
    borderColor: '#D8E4DA',
    borderRadius: 8,
    borderWidth: 1,
    minHeight: 40,
    justifyContent: 'center',
    paddingHorizontal: 10,
  },
  languageText: {
    color: '#145A32',
    fontWeight: '800',
  },
  tabs: {
    backgroundColor: '#E3ECE5',
    borderRadius: 8,
    flexDirection: 'row',
    gap: 4,
    padding: 4,
  },
  tab: {
    alignItems: 'center',
    borderRadius: 6,
    flex: 1,
    minHeight: 40,
    justifyContent: 'center',
    paddingHorizontal: 4,
  },
  activeTab: {
    backgroundColor: '#FFFFFF',
  },
  tabText: {
    color: '#486057',
    fontSize: 12,
    fontWeight: '700',
    textAlign: 'center',
  },
  activeTabText: {
    color: '#145A32',
  },
  content: {
    paddingBottom: 28,
    paddingTop: 16,
  },
  screen: {
    gap: 16,
  },
  alertPanel: {
    alignItems: 'center',
    backgroundColor: '#113C2B',
    borderRadius: 8,
    flexDirection: 'row',
    justifyContent: 'space-between',
    padding: 16,
  },
  panelEyebrow: {
    color: '#A7E0BC',
    fontSize: 12,
    fontWeight: '800',
    textTransform: 'uppercase',
  },
  alertTitle: {
    color: '#FFFFFF',
    fontSize: 18,
    fontWeight: '800',
    marginTop: 4,
    maxWidth: 210,
  },
  alertMeta: {
    color: '#CFE8D6',
    fontSize: 12,
    fontWeight: '700',
    marginTop: 6,
    maxWidth: 230,
  },
  etaBadge: {
    alignItems: 'center',
    backgroundColor: '#F2C94C',
    borderRadius: 8,
    minWidth: 78,
    paddingHorizontal: 10,
    paddingVertical: 8,
  },
  etaNumber: {
    color: '#113C2B',
    fontSize: 28,
    fontWeight: '900',
  },
  etaLabel: {
    color: '#113C2B',
    fontSize: 11,
    fontWeight: '800',
  },
  mapHeader: {
    alignItems: 'flex-end',
    flexDirection: 'row',
    justifyContent: 'space-between',
  },
  sectionTitle: {
    color: '#113C2B',
    fontSize: 21,
    fontWeight: '900',
  },
  muted: {
    color: '#607269',
    fontSize: 13,
    lineHeight: 18,
  },
  timestamp: {
    color: '#145A32',
    fontSize: 12,
    fontWeight: '800',
  },
  map: {
    aspectRatio: 1.1,
    backgroundColor: '#D8EED4',
    borderColor: '#B9D1BF',
    borderRadius: 8,
    borderWidth: 1,
    overflow: 'hidden',
    position: 'relative',
  },
  road: {
    backgroundColor: '#F7F3DF',
    height: 18,
    position: 'absolute',
    width: '120%',
  },
  roadOne: {
    left: '-8%',
    top: '63%',
    transform: [{ rotate: '-28deg' }],
  },
  roadTwo: {
    left: '9%',
    top: '45%',
    transform: [{ rotate: '12deg' }],
  },
  roadThree: {
    left: '34%',
    top: '28%',
    transform: [{ rotate: '-38deg' }],
  },
  routeDot: {
    backgroundColor: '#6FCF97',
    borderColor: '#FFFFFF',
    borderRadius: 999,
    borderWidth: 3,
    height: 18,
    marginLeft: -9,
    marginTop: -9,
    position: 'absolute',
    width: 18,
  },
  routeStart: {
    backgroundColor: '#145A32',
  },
  tractorPin: {
    alignItems: 'center',
    backgroundColor: '#F2994A',
    borderColor: '#FFFFFF',
    borderRadius: 999,
    borderWidth: 3,
    height: 42,
    justifyContent: 'center',
    marginLeft: -21,
    marginTop: -21,
    position: 'absolute',
    width: 42,
  },
  homePin: {
    alignItems: 'center',
    backgroundColor: '#2F80ED',
    borderColor: '#FFFFFF',
    borderRadius: 999,
    borderWidth: 3,
    height: 38,
    justifyContent: 'center',
    marginLeft: -19,
    marginTop: -19,
    position: 'absolute',
    width: 38,
  },
  reportPin: {
    alignItems: 'center',
    borderColor: '#FFFFFF',
    borderRadius: 999,
    borderWidth: 3,
    height: 34,
    justifyContent: 'center',
    marginLeft: -17,
    marginTop: -17,
    position: 'absolute',
    width: 34,
  },
  pinText: {
    color: '#FFFFFF',
    fontWeight: '900',
  },
  legendRow: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 10,
  },
  legend: {
    alignItems: 'center',
    backgroundColor: '#FFFFFF',
    borderRadius: 8,
    flexDirection: 'row',
    gap: 8,
    paddingHorizontal: 10,
    paddingVertical: 8,
  },
  legendDot: {
    borderRadius: 999,
    height: 10,
    width: 10,
  },
  legendText: {
    color: '#31433A',
    fontSize: 12,
    fontWeight: '700',
  },
  voicePanel: {
    alignItems: 'center',
    backgroundColor: '#FFFFFF',
    borderColor: '#D8E4DA',
    borderRadius: 8,
    borderWidth: 1,
    flexDirection: 'row',
    justifyContent: 'space-between',
    padding: 14,
  },
  voiceTitle: {
    color: '#113C2B',
    fontSize: 16,
    fontWeight: '900',
  },
  predictionPanel: {
    alignItems: 'center',
    backgroundColor: '#FFFFFF',
    borderColor: '#D8E4DA',
    borderRadius: 8,
    borderWidth: 1,
    flexDirection: 'row',
    gap: 12,
    justifyContent: 'space-between',
    padding: 14,
  },
  predictionBadge: {
    alignItems: 'center',
    backgroundColor: '#E7F0FF',
    borderRadius: 8,
    minWidth: 70,
    paddingHorizontal: 10,
    paddingVertical: 8,
  },
  predictionValue: {
    color: '#1D4ED8',
    fontSize: 24,
    fontWeight: '900',
  },
  predictionLabel: {
    color: '#1D4ED8',
    fontSize: 11,
    fontWeight: '800',
  },
  switchTrack: {
    backgroundColor: '#C7D7CD',
    borderRadius: 999,
    height: 32,
    justifyContent: 'center',
    padding: 3,
    width: 58,
  },
  switchTrackActive: {
    backgroundColor: '#145A32',
  },
  switchThumb: {
    backgroundColor: '#FFFFFF',
    borderRadius: 999,
    height: 26,
    width: 26,
  },
  switchThumbActive: {
    alignSelf: 'flex-end',
  },
  reportImage: {
    aspectRatio: 1.8,
    borderRadius: 8,
    width: '100%',
  },
  label: {
    color: '#31433A',
    fontSize: 14,
    fontWeight: '800',
    marginBottom: -8,
  },
  input: {
    backgroundColor: '#FFFFFF',
    borderColor: '#CCDDD1',
    borderRadius: 8,
    borderWidth: 1,
    color: '#113C2B',
    fontSize: 16,
    minHeight: 52,
    paddingHorizontal: 14,
  },
  multiline: {
    minHeight: 82,
    paddingTop: 14,
    textAlignVertical: 'top',
  },
  segmentedControl: {
    backgroundColor: '#E3ECE5',
    borderRadius: 8,
    flexDirection: 'row',
    gap: 4,
    padding: 4,
  },
  segment: {
    alignItems: 'center',
    borderRadius: 6,
    flex: 1,
    minHeight: 42,
    justifyContent: 'center',
    paddingHorizontal: 8,
  },
  activeSegment: {
    backgroundColor: '#FFFFFF',
  },
  segmentText: {
    color: '#486057',
    fontSize: 13,
    fontWeight: '800',
  },
  activeSegmentText: {
    color: '#145A32',
  },
  gpsPanel: {
    alignItems: 'center',
    backgroundColor: '#E3ECE5',
    borderRadius: 8,
    flexDirection: 'row',
    gap: 10,
    padding: 14,
  },
  gpsIcon: {
    color: '#145A32',
    fontSize: 24,
    fontWeight: '900',
  },
  gpsText: {
    color: '#31433A',
    flex: 1,
    fontWeight: '700',
  },
  primaryButton: {
    alignItems: 'center',
    backgroundColor: '#145A32',
    borderRadius: 8,
    minHeight: 54,
    justifyContent: 'center',
  },
  disabledButton: {
    opacity: 0.7,
  },
  primaryButtonText: {
    color: '#FFFFFF',
    fontSize: 16,
    fontWeight: '900',
  },
  secondaryButton: {
    alignItems: 'center',
    backgroundColor: '#FFFFFF',
    borderColor: '#145A32',
    borderRadius: 8,
    borderWidth: 1,
    minHeight: 48,
    justifyContent: 'center',
    flex: 1,
  },
  secondaryButtonText: {
    color: '#145A32',
    fontSize: 15,
    fontWeight: '900',
    textAlign: 'center',
  },
  photoActions: {
    flexDirection: 'row',
    gap: 10,
  },
  guideCard: {
    alignItems: 'center',
    backgroundColor: '#FFFFFF',
    borderColor: '#D8E4DA',
    borderRadius: 8,
    borderWidth: 1,
    flexDirection: 'row',
    gap: 14,
    padding: 14,
  },
  guideIcon: {
    alignItems: 'center',
    borderRadius: 8,
    height: 56,
    justifyContent: 'center',
    width: 56,
  },
  guideIconText: {
    color: '#FFFFFF',
    fontSize: 26,
    fontWeight: '900',
  },
  guideText: {
    flex: 1,
  },
  guideTitle: {
    color: '#113C2B',
    fontSize: 17,
    fontWeight: '900',
    marginBottom: 4,
  },
  statsRow: {
    flexDirection: 'row',
    gap: 8,
  },
  stat: {
    backgroundColor: '#FFFFFF',
    borderColor: '#D8E4DA',
    borderRadius: 8,
    borderWidth: 1,
    flex: 1,
    minHeight: 80,
    justifyContent: 'center',
    padding: 10,
  },
  statValue: {
    color: '#113C2B',
    fontSize: 24,
    fontWeight: '900',
  },
  statLabel: {
    color: '#607269',
    fontSize: 11,
    fontWeight: '800',
    marginTop: 2,
  },
  reportCard: {
    backgroundColor: '#FFFFFF',
    borderColor: '#D8E4DA',
    borderRadius: 8,
    borderWidth: 1,
    flexDirection: 'row',
    gap: 12,
    padding: 10,
  },
  reportThumb: {
    borderRadius: 6,
    height: 76,
    width: 76,
  },
  reportBody: {
    flex: 1,
    gap: 4,
  },
  reportTopLine: {
    alignItems: 'center',
    flexDirection: 'row',
    gap: 8,
    justifyContent: 'space-between',
  },
  reportBadges: {
    alignItems: 'center',
    flexDirection: 'row',
    flexShrink: 0,
    flexWrap: 'wrap',
    gap: 6,
    justifyContent: 'flex-end',
  },
  reportId: {
    color: '#145A32',
    fontSize: 12,
    fontWeight: '900',
  },
  reportTitle: {
    color: '#113C2B',
    fontSize: 15,
    fontWeight: '800',
  },
  status: {
    borderRadius: 6,
    fontSize: 11,
    fontWeight: '900',
    overflow: 'hidden',
    paddingHorizontal: 8,
    paddingVertical: 4,
  },
  statusOpen: {
    backgroundColor: '#FDECEC',
    color: '#B42318',
  },
  statusAssigned: {
    backgroundColor: '#FFF3C4',
    color: '#8A5B00',
  },
  statusResolved: {
    backgroundColor: '#DCFCE7',
    color: '#166534',
  },
  severityLow: {
    backgroundColor: '#E7F0FF',
    color: '#1D4ED8',
  },
  severityMedium: {
    backgroundColor: '#FFF3C4',
    color: '#8A5B00',
  },
  severityHigh: {
    backgroundColor: '#FDECEC',
    color: '#B42318',
  },
  filterRow: {
    gap: 8,
    paddingRight: 18,
  },
  filterChip: {
    alignItems: 'center',
    backgroundColor: '#FFFFFF',
    borderColor: '#D8E4DA',
    borderRadius: 8,
    borderWidth: 1,
    minHeight: 38,
    justifyContent: 'center',
    paddingHorizontal: 12,
  },
  activeFilterChip: {
    backgroundColor: '#145A32',
    borderColor: '#145A32',
  },
  filterChipText: {
    color: '#486057',
    fontSize: 12,
    fontWeight: '900',
  },
  activeFilterChipText: {
    color: '#FFFFFF',
  },
  syncBadge: {
    alignSelf: 'flex-start',
    backgroundColor: '#FFF3C4',
    borderRadius: 6,
    color: '#8A5B00',
    fontSize: 11,
    fontWeight: '900',
    marginTop: 4,
    overflow: 'hidden',
    paddingHorizontal: 8,
    paddingVertical: 4,
  },
  statusActions: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 8,
    marginTop: 6,
  },
  statusButton: {
    alignItems: 'center',
    backgroundColor: '#E3ECE5',
    borderRadius: 6,
    minHeight: 34,
    justifyContent: 'center',
    paddingHorizontal: 10,
  },
  statusButtonText: {
    color: '#145A32',
    fontSize: 12,
    fontWeight: '900',
  },
  resolveButton: {
    backgroundColor: '#145A32',
  },
  resolveButtonText: {
    color: '#FFFFFF',
  },
});
