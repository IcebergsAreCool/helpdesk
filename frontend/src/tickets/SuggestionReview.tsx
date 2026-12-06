import type { FormEvent } from "react";
import { violationsByField } from "../api/problems";
import { t } from "../messages";
import { Field } from "../ui/Field";
import { ProblemNotice } from "../ui/ProblemNotice";
import { useReviewSuggestion, type TicketDetails } from "./hooks";
import { CategorySelect, PrioritySelect } from "./selects";

type Suggestion = NonNullable<TicketDetails["suggestion"]>;

/**
 * The model's suggestion, for an agent to accept or change (Chapter 19). The
 * suggestion is a proposal: nothing changes until the agent saves the review.
 */
export function SuggestionReview({ ticket, suggestion, version, onReload }: {
  ticket: TicketDetails;
  suggestion: Suggestion;
  version: string;
  onReload: () => void;
}) {
  const review = useReviewSuggestion(ticket.number);
  const violations = violationsByField(review.error);

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    review.mutate({
      review: {
        category: String(data.get("category")),
        priority: String(data.get("priority")),
        teamAccepted: data.get("teamAccepted") === "on",
      },
      version,
    });
  }

  return (
    <section className="suggestion">
      <h2>{t("suggestion.heading")}</h2>
      {suggestion.summary && (
        <p><strong>{t("suggestion.summary")}:</strong> {suggestion.summary}</p>
      )}
      <form onSubmit={submit}>
        <Field name="category" label={t("ticket.category")} violation={violations.category}>
          <CategorySelect name="category" defaultValue={suggestion.category ?? ticket.category} />
        </Field>
        <Field name="priority" label={t("ticket.priority")} violation={violations.priority}>
          <PrioritySelect name="priority" defaultValue={suggestion.priority ?? ticket.priority} />
        </Field>
        {suggestion.team && (
          <label className="checkbox">
            <input type="checkbox" name="teamAccepted" defaultChecked /> {t("suggestion.teamFits")}: {suggestion.team}
          </label>
        )}
        <ProblemNotice error={review.error} fields={["category", "priority"]}
                       onReload={() => { review.reset(); onReload(); }} />
        <button type="submit" disabled={review.isPending}>{t("suggestion.submit")}</button>
      </form>
    </section>
  );
}
