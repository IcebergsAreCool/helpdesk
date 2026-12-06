import { ProblemError } from "../api/problems";
import { message, t } from "../messages";

/**
 * Shows a failed request the same way on every screen, by the kind of
 * problem. Violations of fields that a form shows itself are left to the form.
 */
export function ProblemNotice({ error, fields = [], onReload }: {
  error: unknown;
  fields?: string[];
  onReload?: () => void;
}) {
  if (!error) {
    return null;
  }
  if (!(error instanceof ProblemError)) {
    return <p role="alert" className="problem">{t("problem.unexpected")} {String(error)}</p>;
  }
  switch (error.kind) {
    case "changed-in-the-meantime":
      return (
        <div role="alert" className="problem">
          {t("problem.changed")}{" "}
          {onReload && <button type="button" onClick={onReload}>{t("problem.reload")}</button>}
        </div>
      );
    case "ticket-not-found":
      return <p role="alert" className="problem">{t("problem.notFound")}</p>;
    case "session-expired":
      return <p role="status">{t("problem.sessionExpired")}</p>;
    case "invalid-request":
    case "malformed-request": {
      const others = (error.problem.violations ?? []).filter((violation) => !fields.includes(violation.field));
      if (others.length === 0) {
        return null;
      }
      return (
        <ul role="alert" className="problem">
          {others.map((violation) => <li key={violation.field + violation.code}>{message(violation)}</li>)}
        </ul>
      );
    }
    default:
      if (error.status < 500) {
        return <p role="alert" className="problem">{error.problem.detail ?? error.problem.title}</p>;
      }
      return (
        <p role="alert" className="problem">
          {t("problem.unexpected")} <code>{error.problem.traceId ?? `HTTP ${error.status}`}</code>
        </p>
      );
  }
}
