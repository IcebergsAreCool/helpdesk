import { useState, type FormEvent } from "react";
import { useTeams } from "../admin/hooks";
import { violationsByField } from "../api/problems";
import { t } from "../messages";
import { Field } from "../ui/Field";
import { ProblemNotice } from "../ui/ProblemNotice";
import { useAddComment, useAttachFile, useReassignTicket, useReopenTicket, useResolveTicket } from "./hooks";

type Props = { number: string; version: string; onReload: () => void };

export function CommentForm({ number, internal, waitForCustomer }: {
  number: string;
  internal: boolean;
  waitForCustomer: boolean;
}) {
  const addComment = useAddComment(number);
  const violations = violationsByField(addComment.error);

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const data = new FormData(form);
    const submitter = (event.nativeEvent as SubmitEvent).submitter as HTMLButtonElement | null;
    addComment.mutate(
      {
        text: String(data.get("text")),
        internal: data.get("internal") === "on",
        waitForCustomer: submitter?.value === "wait",
      },
      { onSuccess: () => form.reset() },
    );
  }

  return (
    <form onSubmit={submit} className="action">
      <Field name="text" label={t("comment.text")} violation={violations.text}>
        <textarea name="text" required maxLength={20000} rows={4} />
      </Field>
      {internal && (
        <label className="checkbox">
          <input type="checkbox" name="internal" /> {t("comment.internal")}
        </label>
      )}
      <ProblemNotice error={addComment.error} fields={["text"]} />
      <button type="submit" value="comment" disabled={addComment.isPending}>{t("comment.submit")}</button>
      {waitForCustomer && (
        <button type="submit" value="wait" disabled={addComment.isPending}>{t("comment.waitForCustomer")}</button>
      )}
    </form>
  );
}

export function ResolveForm({ number, version, onReload }: Props) {
  const resolve = useResolveTicket(number);
  const violations = violationsByField(resolve.error);

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    resolve.mutate({ solution: String(data.get("solution")), version });
  }

  return (
    <form onSubmit={submit} className="action">
      <Field name="solution" label={t("resolve.solution")} violation={violations.solution}>
        <textarea name="solution" required rows={4} />
      </Field>
      <ProblemNotice error={resolve.error} fields={["solution"]} onReload={() => { resolve.reset(); onReload(); }} />
      <button type="submit" disabled={resolve.isPending}>{t("resolve.submit")}</button>
    </form>
  );
}

export function ReopenForm({ number, version, onReload }: Props) {
  const reopen = useReopenTicket(number);
  const violations = violationsByField(reopen.error);

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    reopen.mutate({ reason: String(data.get("reason")), version });
  }

  return (
    <form onSubmit={submit} className="action">
      <Field name="reason" label={t("reopen.reason")} violation={violations.reason}>
        <textarea name="reason" required maxLength={5000} rows={3} />
      </Field>
      <ProblemNotice error={reopen.error} fields={["reason"]} onReload={() => { reopen.reset(); onReload(); }} />
      <button type="submit" disabled={reopen.isPending}>{t("reopen.submit")}</button>
    </form>
  );
}

export function AttachFileForm({ number }: { number: string }) {
  const attach = useAttachFile(number);
  const violations = violationsByField(attach.error);

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = event.currentTarget;
    const file = new FormData(form).get("file");
    if (file instanceof File) {
      attach.mutate(file, { onSuccess: () => form.reset() });
    }
  }

  return (
    <form onSubmit={submit} className="action">
      <Field name="file" label={t("attach.file")} hint={t("attach.hint")} violation={violations.file}>
        <input type="file" name="file" required accept="image/png,image/jpeg,image/gif,application/pdf,text/plain" />
      </Field>
      <ProblemNotice error={attach.error} fields={["file"]} />
      <button type="submit" disabled={attach.isPending}>{t("attach.submit")}</button>
    </form>
  );
}

export function ReassignForm({ ticketId, number, team }: { ticketId: string; number: string; team: string | null }) {
  const teams = useTeams();
  const reassign = useReassignTicket(ticketId, number);
  const violations = violationsByField(reassign.error);
  const [chosen, setChosen] = useState(team ?? "");
  const members = teams.data?.find((candidate) => candidate.id === chosen)?.members ?? [];

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    const agent = String(data.get("agent") ?? "");
    reassign.mutate({ team: chosen, agent: agent || undefined });
  }

  return (
    <form onSubmit={submit} className="action">
      <h2>{t("reassign.heading")}</h2>
      <Field name="team" label={t("reassign.team")} violation={violations.team}>
        <select name="team" value={chosen} onChange={(event) => setChosen(event.target.value)} required>
          <option value="" disabled>–</option>
          {teams.data?.map((candidate) => <option key={candidate.id} value={candidate.id}>{candidate.name}</option>)}
        </select>
      </Field>
      <Field name="agent" label={t("reassign.agent")} violation={violations.agent}>
        <select name="agent" defaultValue="" key={chosen}>
          <option value="">{t("reassign.anyAgent")}</option>
          {members.map((member) => <option key={member} value={member}>{member}</option>)}
        </select>
      </Field>
      <ProblemNotice error={teams.error ?? reassign.error} fields={["team", "agent"]} />
      <button type="submit" disabled={reassign.isPending || !chosen}>{t("reassign.submit")}</button>
    </form>
  );
}
