import { Link, useSearchParams } from "react-router";
import { formatInstant, label, t } from "../messages";
import { ProblemNotice } from "../ui/ProblemNotice";
import { useTickets } from "./hooks";

export function TicketList() {
  const [params, setParams] = useSearchParams();
  const show = params.get("show") === "all" ? "all" : "open";
  const tickets = useTickets(show);
  const items = tickets.data?.pages.flatMap((page) => page.items) ?? [];

  return (
    <section>
      <h1>{t("tickets.heading")}</h1>
      <label>
        {t("tickets.show")}{" "}
        <select value={show} onChange={(event) => setParams({ show: event.target.value })}>
          <option value="open">{t("tickets.show.open")}</option>
          <option value="all">{t("tickets.show.all")}</option>
        </select>
      </label>
      {tickets.isPending && <p>{t("app.loading")}</p>}
      <ProblemNotice error={tickets.error} />
      {tickets.isSuccess && items.length === 0 && <p>{t("tickets.empty")}</p>}
      {items.length > 0 && (
        <table>
          <thead>
            <tr>
              <th scope="col">{t("column.number")}</th>
              <th scope="col">{t("column.title")}</th>
              <th scope="col">{t("column.status")}</th>
              <th scope="col">{t("column.priority")}</th>
              <th scope="col">{t("column.customer")}</th>
              <th scope="col">{t("column.team")}</th>
              <th scope="col">{t("column.serviceLevel")}</th>
              <th scope="col">{t("column.opened")}</th>
            </tr>
          </thead>
          <tbody>
            {items.map((ticket) => (
              <tr key={ticket.number}>
                <td><Link to={`/tickets/${ticket.number}`}>{ticket.number}</Link></td>
                <td>{ticket.title}</td>
                <td>{label("status", ticket.status)}</td>
                <td>{label("priority", ticket.priority)}</td>
                <td>{ticket.customer}</td>
                <td>{ticket.team ?? "–"}</td>
                <td className={`service-level ${ticket.serviceLevel}`}>{label("serviceLevel", ticket.serviceLevel)}</td>
                <td>{formatInstant(ticket.createdAt)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {tickets.hasNextPage && (
        <button type="button" onClick={() => tickets.fetchNextPage()} disabled={tickets.isFetchingNextPage}>
          {t("tickets.more")}
        </button>
      )}
    </section>
  );
}
