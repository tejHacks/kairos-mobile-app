import { requireOptionalNativeModule } from "expo";

/**
 * One alarm. Weekdays use 1 = Sunday ... 7 = Saturday (the same numbering as
 * expo-notifications); leave it empty for every day.
 */
export interface AlarmSpec {
  id: string;
  hour: number;
  minute: number;
  weekdays?: number[];
  title: string;
  body?: string;
}

export interface AlarmStatus {
  /** iOS: AlarmKit permission. Android: always true. */
  authorized: boolean;
  /** Android 12+: may the app ring at the exact minute? iOS: always true. */
  exact: boolean;
  /** Android 14+: may the alarm take over the lock screen? iOS: always true. */
  fullScreen: boolean;
}

interface NativeAlarm {
  isSupported(): boolean;
  getStatus(): Promise<AlarmStatus>;
  requestAuthorization(): Promise<boolean>;
  setAlarms(group: string, alarms: AlarmSpec[]): Promise<void>;
  cancelGroup(group: string): Promise<void>;
  test(seconds: number, title: string, body: string): Promise<void>;
  openSettings(kind: "exact" | "fullScreen" | "app"): void;
}

// Missing in Expo Go, on the web and in Jest: everything below then does nothing.
const Native = requireOptionalNativeModule<NativeAlarm>("KairosAlarm");

/** True when this phone can ring alarms (Android, or iOS 26 and later). */
export function isAvailable(): boolean {
  try {
    return !!Native && Native.isSupported();
  } catch {
    return false;
  }
}

export async function getStatus(): Promise<AlarmStatus> {
  if (!isAvailable()) return { authorized: false, exact: false, fullScreen: false };
  return Native!.getStatus();
}

export async function requestAuthorization(): Promise<boolean> {
  if (!isAvailable()) return false;
  return Native!.requestAuthorization();
}

/** Replaces every alarm in the group with these. */
export async function setAlarms(group: string, alarms: AlarmSpec[]): Promise<void> {
  if (!isAvailable()) return;
  await Native!.setAlarms(
    group,
    alarms.map((a) => ({ ...a, weekdays: a.weekdays ?? [], body: a.body ?? "" })),
  );
}

export async function cancelGroup(group: string): Promise<void> {
  if (!isAvailable()) return;
  await Native!.cancelGroup(group);
}

/** Rings once, a few seconds from now, so people can hear what it sounds like. */
export async function test(seconds: number, title: string, body: string): Promise<void> {
  if (!isAvailable()) return;
  await Native!.test(seconds, title, body);
}

export function openSettings(kind: "exact" | "fullScreen" | "app"): void {
  if (!isAvailable()) return;
  Native!.openSettings(kind);
}
