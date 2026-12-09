import AsyncStorage from "@react-native-async-storage/async-storage";
import * as Notifications from "expo-notifications";
import { DEFAULT_HOURS, rescheduleSavedPrayerNotifications } from "../hooks/usePrayerTimes";
import { scheduleFastingReminders } from "../hooks/useFastingReminders";
import * as KairosAlarm from "../modules/kairos-alarm";

jest.mock("expo-notifications", () => ({
  setNotificationHandler: jest.fn(),
  getPermissionsAsync: jest.fn(async () => ({ status: "granted" })),
  requestPermissionsAsync: jest.fn(async () => ({ status: "granted" })),
  setNotificationChannelAsync: jest.fn(async () => null),
  getAllScheduledNotificationsAsync: jest.fn(async () => []),
  cancelScheduledNotificationAsync: jest.fn(async () => undefined),
  scheduleNotificationAsync: jest.fn(async () => "id"),
  AndroidImportance: { HIGH: 4 },
  SchedulableTriggerInputTypes: { DAILY: "daily", WEEKLY: "weekly" },
}));

jest.mock("../modules/kairos-alarm", () => ({
  isAvailable: jest.fn(() => true),
  setAlarms: jest.fn(async () => undefined),
  cancelGroup: jest.fn(async () => undefined),
}));

const schedule = Notifications.scheduleNotificationAsync as jest.Mock;
const setAlarms = KairosAlarm.setAlarms as jest.Mock;
const cancelGroup = KairosAlarm.cancelGroup as jest.Mock;
const available = KairosAlarm.isAvailable as jest.Mock;

beforeEach(async () => {
  jest.clearAllMocks();
  available.mockReturnValue(true);
  await AsyncStorage.clear();
});

const settings = (s: object) => AsyncStorage.setItem("@kairos/settings", JSON.stringify(s));

it("rings prayer times as alarms, not notifications, when alarms are on", async () => {
  await settings({ alarmStyle: true });
  await rescheduleSavedPrayerNotifications();
  expect(schedule).not.toHaveBeenCalled();
  expect(setAlarms).toHaveBeenCalledTimes(1);
  const [group, alarms] = setAlarms.mock.calls[0];
  expect(group).toBe("prayer");
  const enabled = DEFAULT_HOURS.filter((h) => h.enabled);
  expect(alarms).toHaveLength(enabled.length);
  expect(alarms[0]).toMatchObject({ id: enabled[0].id, hour: 6, minute: 0 });
  expect(alarms[0].title).toContain(enabled[0].name);
});

it("clears the alarms and goes back to notifications when alarms are off", async () => {
  await settings({ alarmStyle: false });
  await rescheduleSavedPrayerNotifications();
  expect(cancelGroup).toHaveBeenCalledWith("prayer");
  expect(setAlarms).not.toHaveBeenCalled();
  expect(schedule).toHaveBeenCalled();
});

it("uses notifications on phones that can't ring alarms (iOS before 26)", async () => {
  available.mockReturnValue(false);
  await settings({ alarmStyle: true });
  await rescheduleSavedPrayerNotifications();
  expect(setAlarms).not.toHaveBeenCalled();
  expect(schedule).toHaveBeenCalled();
});

it("leaves nothing ringing when reminders are off", async () => {
  await settings({ alarmStyle: true, remindersEnabled: false });
  await rescheduleSavedPrayerNotifications();
  expect(cancelGroup).toHaveBeenCalledWith("prayer");
  expect(setAlarms).not.toHaveBeenCalled();
  expect(schedule).not.toHaveBeenCalled();
});

it("rings fasting days as one weekly alarm on the chosen days", async () => {
  await settings({ alarmStyle: true });
  await scheduleFastingReminders(["Mon", "Thu"], false, 5, 30);
  expect(schedule).not.toHaveBeenCalled();
  const [group, alarms] = setAlarms.mock.calls[0];
  expect(group).toBe("fasting");
  expect(alarms[0]).toMatchObject({ hour: 5, minute: 30, weekdays: [2, 5] });
});
