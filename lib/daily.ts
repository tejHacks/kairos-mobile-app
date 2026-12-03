/**
 * Today's verse, the same one the Meditations screen shows.
 * The day is counted from the local calendar, so it changes at local midnight.
 */
import { dailyVerses } from "../constants/daily-verses";

export function dayOfYear(date: Date = new Date()): number {
  const start = Date.UTC(date.getFullYear(), 0, 0);
  const today = Date.UTC(date.getFullYear(), date.getMonth(), date.getDate());
  return Math.round((today - start) / 86_400_000);
}

export function verseForDate(date: Date = new Date()): { text: string; ref: string } {
  return dailyVerses[dayOfYear(date) % dailyVerses.length];
}

/** Cuts long verses at a word boundary so they fit a small widget. */
export function shorten(text: string, max: number): string {
  if (text.length <= max) return text;
  const cut = text.slice(0, max);
  return `${cut.slice(0, cut.lastIndexOf(" ")).replace(/[,;:]$/, "")}…`;
}
