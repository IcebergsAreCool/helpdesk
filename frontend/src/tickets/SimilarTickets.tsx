import { Link } from "react-router";
import { t } from "../messages";
import { ProblemNotice } from "../ui/ProblemNotice";
import { useSimilarTickets } from "./hooks";

/** Solved tickets with a similar problem, found by their embeddings (Chapter 19). */
export function SimilarTickets({ number }: { number: string }) {
  const similar = useSimilarTickets(number);
  return (
    <section>
      <h2>{t("similar.heading")}</h2>
      {similar.isPending && <p>{t("app.loading")}</p>}
      <ProblemNotice error={similar.error} />
      {similar.data?.length === 0 && <p>{t("similar.none")}</p>}
      <ul className="similar">
        {similar.data?.map((ticket) => (
          <li key={ticket.number}>
            <Link to={`/tickets/${ticket.number}`}>{ticket.number}</Link> {ticket.title}
            <p className="solution">{ticket.solution}</p>
          </li>
        ))}
      </ul>
    </section>
  );
}
