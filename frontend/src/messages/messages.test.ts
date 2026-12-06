import { expect, test } from "vitest";
import { texts as german } from "./de";
import { texts } from "./en";
import { label, message } from "./index";

test("a code without a text shows the core's English message", () => {
  expect(message({ field: "zone", code: "zone.unknown", message: "There is no time zone Mars/Olympus." }))
    .toBe("There is no time zone Mars/Olympus.");
});

test("a known code shows the app's text", () => {
  expect(message({ field: "priority", code: "priority.critical-not-allowed", message: "anything" }))
    .toBe("Critical priority is reserved for outages and premium contracts.");
});

test("an unknown value of the API is shown as it is", () => {
  expect(label("status", "ESCALATED")).toBe("ESCALATED");
  expect(label("status", "WAITING_FOR_CUSTOMER")).toBe("Waiting for customer");
});

test("every language has every text", () => {
  expect(Object.keys(german).sort()).toEqual(Object.keys(texts).sort());
});
