import { expect, test } from "vitest";
import { ProblemError, violationsByField } from "./problems";

test("the kind of a problem is the last part of its type", () => {
  const error = new ProblemError(
    { type: "https://helpdesk.example.com/problems/changed-in-the-meantime", title: "Changed in the meantime", status: 412 },
    412,
  );

  expect(error.kind).toBe("changed-in-the-meantime");
  expect(error.status).toBe(412);
});

test("an answer without Problem Details still becomes a problem", () => {
  expect(new ProblemError("<html>Bad Gateway</html>", 502).status).toBe(502);
  expect(new ProblemError(undefined, 499).kind).toBe("session-expired");
});

test("violations are found by their field", () => {
  const error = new ProblemError(
    {
      type: "https://helpdesk.example.com/problems/invalid-request",
      title: "The request breaks business rules",
      status: 422,
      violations: [{ field: "title", code: "title.length", message: "The title must have between 5 and 200 characters." }],
    },
    422,
  );

  expect(violationsByField(error).title?.code).toBe("title.length");
  expect(violationsByField(new Error("network"))).toEqual({});
});
