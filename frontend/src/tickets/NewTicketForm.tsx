import type { FormEvent } from "react";
import { useNavigate } from "react-router";
import { violationsByField } from "../api/problems";
import { t } from "../messages";
import { Field } from "../ui/Field";
import { ProblemNotice } from "../ui/ProblemNotice";
import { useCreateTicket } from "./hooks";
import { CategorySelect, PrioritySelect } from "./selects";

const FIELDS = ["title", "description", "category", "priority"];

export function NewTicketForm() {
  const createTicket = useCreateTicket();
  const navigate = useNavigate();
  const violations = violationsByField(createTicket.error);

  // The form handles the submit event itself: a form action would reset the
  // inputs, and a user whose ticket the core rejected must not lose their text.
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    createTicket.mutate(
      {
        title: String(form.get("title")),
        description: String(form.get("description")),
        category: String(form.get("category")),
        priority: String(form.get("priority")),
      },
      { onSuccess: (created) => navigate(`/tickets/${created.number}`) },
    );
  }

  return (
    <form onSubmit={submit}>
      <h1>{t("newTicket.heading")}</h1>
      <Field name="title" label={t("newTicket.title")} violation={violations.title}>
        <input name="title" required minLength={5} maxLength={200} />
      </Field>
      <Field name="description" label={t("newTicket.description")} violation={violations.description}>
        <textarea name="description" required rows={8} />
      </Field>
      <Field name="category" label={t("newTicket.category")} violation={violations.category}>
        <CategorySelect name="category" />
      </Field>
      <Field name="priority" label={t("newTicket.priority")} violation={violations.priority}>
        <PrioritySelect name="priority" />
      </Field>
      <ProblemNotice error={createTicket.error} fields={FIELDS} />
      <button type="submit" disabled={createTicket.isPending}>{t("newTicket.submit")}</button>
    </form>
  );
}
