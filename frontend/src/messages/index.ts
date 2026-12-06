import type { Violation } from "../api/problems";
import * as de from "./de";
import * as en from "./en";
import type { TextKey } from "./en";

const languages = { en, de };
const language = navigator.language.split("-")[0];
const current = language in languages ? languages[language as keyof typeof languages] : en;
const messages = current.violations;

/** The user's language, for formatting; the backend sends every instant in UTC. */
export const locale = navigator.language;

/** A text of the app in the user's language. */
export function t(key: TextKey): string {
  return current.texts[key];
}

/** The text for one of the core's violations, by its stable code. */
export function message(violation: Violation): string {
  return messages[violation.code] ?? violation.message;
}

/** A value of the API, such as a status or category, as a text; unknown values are shown as they are. */
export function label(kind: "status" | "category" | "priority" | "serviceLevel", value: string): string {
  const key = `${kind}.${value}`;
  return key in current.texts ? current.texts[key as TextKey] : value;
}

const dateTime = new Intl.DateTimeFormat(locale, { dateStyle: "medium", timeStyle: "short" });

/** An instant of the API, in the user's time zone. */
export function formatInstant(instant: string): string {
  return dateTime.format(new Date(instant));
}

/** A file size, such as 1.2 MB. */
export function formatSize(bytes: number): string {
  const units = ["byte", "kilobyte", "megabyte"] as const;
  let value = bytes;
  let unit = 0;
  while (value >= 1000 && unit < units.length - 1) {
    value /= 1000;
    unit++;
  }
  return new Intl.NumberFormat(locale, { style: "unit", unit: units[unit], maximumFractionDigits: 1 }).format(value);
}
