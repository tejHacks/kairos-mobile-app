import { dailyVerses } from "../constants/daily-verses";
import { dayOfYear, shorten, verseForDate } from "../lib/daily";
import { updateVerseWidget } from "../lib/widget";

describe("daily verse (Meditations screen and widget)", () => {
  it("counts days from the local calendar", () => {
    expect(dayOfYear(new Date(2026, 0, 1, 0, 0))).toBe(1);
    expect(dayOfYear(new Date(2026, 0, 1, 23, 59))).toBe(1);
    expect(dayOfYear(new Date(2026, 11, 31, 12))).toBe(365);
    expect(dayOfYear(new Date(2028, 11, 31, 12))).toBe(366);
  });

  it("is the same verse all day and changes the next day", () => {
    const morning = verseForDate(new Date(2026, 5, 10, 0, 1));
    const night = verseForDate(new Date(2026, 5, 10, 23, 59));
    expect(morning).toBe(night);
    if (dailyVerses.length > 1) expect(verseForDate(new Date(2026, 5, 11, 0, 1))).not.toBe(morning);
  });

  it("keeps the day across daylight-saving changes", () => {
    // 29 March 2026 is the European spring-forward day: 23 hours long
    expect(dayOfYear(new Date(2026, 2, 30, 0, 30)) - dayOfYear(new Date(2026, 2, 29, 0, 30))).toBe(1);
  });

  it("every verse has text and a reference", () => {
    for (const v of dailyVerses) {
      expect(v.text.trim().length).toBeGreaterThan(0);
      expect(v.ref).toMatch(/\d+:\d+/);
    }
  });

  it("shortens at a word boundary", () => {
    const long = "word ".repeat(80).trim();
    const s = shorten(long, 200);
    expect(s.length).toBeLessThanOrEqual(201);
    expect(s.endsWith("…")).toBe(true);
    expect(shorten("short", 200)).toBe("short");
  });

  it("does nothing outside a real build", () => {
    expect(() => updateVerseWidget()).not.toThrow();
  });
});
