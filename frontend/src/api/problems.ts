import type { components } from "./schema";

export type Problem = components["schemas"]["Problem"];
export type Violation = components["schemas"]["Violation"];

const TYPE_BASE = "https://helpdesk.example.com/problems/";

/**
 * An error answer of the API, with its Problem Details (Chapter 15). Screens
 * decide by the kind of problem, never by the text.
 */
export class ProblemError extends Error {
  readonly problem: Problem;

  constructor(body: unknown, status: number) {
    const problem = isProblem(body) ? body : unexpected(status);
    super(problem.detail ?? problem.title);
    this.name = "ProblemError";
    this.problem = problem;
  }

  get status(): number {
    return this.problem.status;
  }

  /** The kind of problem, such as "changed-in-the-meantime". */
  get kind(): string {
    const type = this.problem.type;
    return type.startsWith(TYPE_BASE) ? type.slice(TYPE_BASE.length) : type;
  }
}

/** The violations of a rejected request, by field: a form shows each next to its input. */
export function violationsByField(error: unknown): Partial<Record<string, Violation>> {
  if (!(error instanceof ProblemError)) {
    return {};
  }
  return Object.fromEntries((error.problem.violations ?? []).map((violation) => [violation.field, violation]));
}

function isProblem(body: unknown): body is Problem {
  return typeof body === "object" && body !== null && "type" in body && "title" in body && "status" in body;
}

/** An answer without Problem Details: an expired session, or an error of a proxy in between. */
function unexpected(status: number): Problem {
  if (status === 499) {
    return { type: TYPE_BASE + "session-expired", title: "The session has expired", status };
  }
  return { type: "about:blank", title: "Unexpected answer", status };
}
