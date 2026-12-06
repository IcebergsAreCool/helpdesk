import { useParams } from "react-router";
import { formatInstant, formatSize, label, t } from "../messages";
import { ProblemNotice } from "../ui/ProblemNotice";
import { AttachFileForm, CommentForm, ReassignForm, ReopenForm, ResolveForm } from "./forms";
import { useTicket } from "./hooks";
import { SimilarTickets } from "./SimilarTickets";
import { SuggestionReview } from "./SuggestionReview";

/**
 * One ticket. The page shows a form for each action the core lists for this
 * user and this ticket, and no other: it decides nothing itself.
 */
export function TicketPage() {
  const { number = "" } = useParams();
  const query = useTicket(number);

  if (query.isPending) {
    return <p>{t("app.loading")}</p>;
  }
  if (query.isError) {
    return <ProblemNotice error={query.error} />;
  }
  const { ticket, version } = query.data;
  const may = (action: string) => ticket.actions.includes(action);
  const reload = () => query.refetch();

  return (
    <article className="ticket">
      <h1>
        <span data-testid="ticket-number">{ticket.number}</span> {ticket.title}
      </h1>
      <dl className="facts">
        <dt>{t("column.status")}</dt>
        <dd data-testid="ticket-status">{label("status", ticket.status)}</dd>
        <dt>{t("ticket.priority")}</dt>
        <dd>{label("priority", ticket.priority)}</dd>
        <dt>{t("ticket.category")}</dt>
        <dd>{label("category", ticket.category)}</dd>
        <dt>{t("ticket.serviceLevel")}</dt>
        <dd className={`service-level ${ticket.serviceLevel}`}>{label("serviceLevel", ticket.serviceLevel)}</dd>
        <dt>{t("ticket.customer")}</dt>
        <dd>{ticket.customer}</dd>
        <dt>{t("ticket.reporter")}</dt>
        <dd>{ticket.reporter}</dd>
        <dt>{t("ticket.team")}</dt>
        <dd data-testid="ticket-team">{ticket.team ?? t("ticket.notAssigned")}</dd>
        <dt>{t("ticket.agent")}</dt>
        <dd>{ticket.agent ?? t("ticket.notAssigned")}</dd>
        <dt>{t("ticket.opened")}</dt>
        <dd>{formatInstant(ticket.createdAt)}</dd>
      </dl>

      <section>
        <h2>{t("ticket.description")}</h2>
        <p className="text">{ticket.description}</p>
      </section>

      {ticket.solution && (
        <section>
          <h2>{t("ticket.solution")}</h2>
          <p className="text">{ticket.solution}</p>
        </section>
      )}

      {may("review-suggestion") && ticket.suggestion && (
        <SuggestionReview ticket={ticket} suggestion={ticket.suggestion} version={version} onReload={reload} />
      )}

      <section>
        <h2>{t("ticket.comments")}</h2>
        {ticket.comments.length === 0 && <p>{t("ticket.noComments")}</p>}
        <ol className="comments">
          {ticket.comments.map((comment) => (
            <li key={comment.writtenAt + comment.author} className={comment.internal ? "internal" : undefined}>
              <p className="meta">
                {comment.author} · {formatInstant(comment.writtenAt)}
                {comment.internal && <> · <strong>{t("ticket.internal")}</strong></>}
              </p>
              <p className="text">{comment.text}</p>
            </li>
          ))}
        </ol>
        {may("comment") && (
          <CommentForm number={ticket.number} internal={may("comment-internally")}
                       waitForCustomer={may("wait-for-customer")} />
        )}
      </section>

      <section>
        <h2>{t("ticket.files")}</h2>
        {ticket.attachments.length === 0 && <p>{t("ticket.noFiles")}</p>}
        <ul className="files">
          {ticket.attachments.map((file) => (
            <li key={file.key}>
              <a href={`/api/tickets/${ticket.number}/attachments/${encodeURI(file.key)}`}>{file.name}</a>{" "}
              ({formatSize(file.size)}, {file.addedBy}, {formatInstant(file.addedAt)})
            </li>
          ))}
        </ul>
        {may("attach") && <AttachFileForm number={ticket.number} />}
      </section>

      {may("resolve") && <ResolveForm number={ticket.number} version={version} onReload={reload} />}
      {may("reopen") && <ReopenForm number={ticket.number} version={version} onReload={reload} />}
      {may("reassign") && <ReassignForm ticketId={ticket.id} number={ticket.number} team={ticket.team} />}
      {may("find-similar") && <SimilarTickets number={ticket.number} />}
    </article>
  );
}
