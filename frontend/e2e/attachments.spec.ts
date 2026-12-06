import { expect, test } from "@playwright/test";
import { readFile } from "node:fs/promises";
import { openTicket, pageFor } from "./helpers";

test("a contact adds a file to a ticket and downloads it again", async ({ browser }) => {
  const contact = await pageFor(browser, "contact-acme");
  await openTicket(contact, "The printer prints strange characters", "HARDWARE");

  await contact.getByLabel("File").setInputFiles({
    name: "printout.txt",
    mimeType: "text/plain",
    buffer: Buffer.from("Strange characters on every page\n"),
  });
  await contact.getByRole("button", { name: "Add file" }).click();

  // The helpdesk answers with a link to the storage that works for five minutes.
  const downloading = contact.waitForEvent("download");
  await contact.getByRole("link", { name: "printout.txt" }).click();
  const download = await downloading;

  expect(download.suggestedFilename()).toBe("printout.txt");
  expect(await readFile(await download.path(), "utf8")).toBe("Strange characters on every page\n");
});
