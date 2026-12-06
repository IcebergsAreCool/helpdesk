import { cloneElement, useId, type ReactElement } from "react";
import type { Violation } from "../api/problems";
import { message } from "../messages";

type InputProps = { id?: string; "aria-describedby"?: string; "aria-invalid"?: boolean };

/**
 * A label, an input, and the core's message for it. The input points to the
 * message with aria-describedby, so screen readers read the error with the field.
 */
export function Field({ name, label, violation, hint, children }: {
  name: string;
  label: string;
  violation?: Violation;
  hint?: string;
  children: ReactElement<InputProps>;
}) {
  const id = `${name}-${useId()}`;
  const hintId = `${id}-hint`;
  const messageId = `${id}-message`;
  const describedBy = [hint && hintId, violation && messageId].filter(Boolean).join(" ");
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      {cloneElement(children, {
        id,
        "aria-describedby": describedBy || undefined,
        "aria-invalid": violation ? true : undefined,
      })}
      {hint && <p id={hintId} className="hint">{hint}</p>}
      {violation && <p id={messageId} className="violation">{message(violation)}</p>}
    </div>
  );
}
