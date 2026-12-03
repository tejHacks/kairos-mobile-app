/**
 * Keeps the "Word for Today" home-screen widget current.
 * iOS: schedules two weeks of verses, each switching at local midnight, so the
 * widget changes daily even if the app is not opened.
 * Android: shows today's verse; it is refreshed each time the app opens.
 * Widgets need a real build, so this does nothing in Expo Go.
 */
import Constants, { ExecutionEnvironment } from "expo-constants";
import { Platform } from "react-native";
import { shorten, verseForDate } from "./daily";

const DAYS_AHEAD = 14;

function propsFor(date: Date) {
  const v = verseForDate(date);
  return { reference: v.ref, text: shorten(v.text, 200) };
}

export function updateVerseWidget(): void {
  if (Platform.OS === "web" || Constants.executionEnvironment === ExecutionEnvironment.StoreClient) return;
  try {
    // Loaded here, not at the top, so Expo Go never touches the native module.
    // eslint-disable-next-line @typescript-eslint/no-require-imports
    const widget = require("../widgets/VerseWidget").default as {
      updateSnapshot(p: ReturnType<typeof propsFor>): void;
      updateTimeline?(entries: { date: Date; props: ReturnType<typeof propsFor> }[]): void;
    } | null;
    if (!widget) return;

    if (Platform.OS === "ios" && widget.updateTimeline) {
      const today = new Date();
      today.setHours(0, 0, 0, 0);
      widget.updateTimeline(
        Array.from({ length: DAYS_AHEAD }, (_, i) => {
          const date = new Date(today);
          date.setDate(today.getDate() + i);
          return { date, props: propsFor(date) };
        }),
      );
    } else {
      widget.updateSnapshot(propsFor(new Date()));
    }
  } catch (e) {
    console.warn("[Kairos] Widget update failed:", e);
  }
}
