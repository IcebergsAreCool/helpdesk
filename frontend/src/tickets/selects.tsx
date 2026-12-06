import type { SelectHTMLAttributes } from "react";
import { label } from "../messages";

// The values the API accepts. Like the length of a title, they are a format,
// not a rule: which priority is allowed for which ticket is the core's decision.
export const categories = ["NETWORK", "HARDWARE", "SOFTWARE", "ACCOUNT", "OUTAGE", "OTHER"];
export const priorities = ["LOW", "NORMAL", "HIGH", "CRITICAL"];

type SelectProps = SelectHTMLAttributes<HTMLSelectElement>;

export function CategorySelect(props: SelectProps) {
  return (
    <select defaultValue="OTHER" {...props}>
      {categories.map((category) => <option key={category} value={category}>{label("category", category)}</option>)}
    </select>
  );
}

export function PrioritySelect(props: SelectProps) {
  return (
    <select defaultValue="NORMAL" {...props}>
      {priorities.map((priority) => <option key={priority} value={priority}>{label("priority", priority)}</option>)}
    </select>
  );
}
