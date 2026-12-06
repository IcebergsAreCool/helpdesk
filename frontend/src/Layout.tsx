import { Link, NavLink, Outlet } from "react-router";
import { may, useMe } from "./api/me";
import { t } from "./messages";
import { ProblemNotice } from "./ui/ProblemNotice";

/** The frame of every page. The menu shows the entries the user's permissions allow. */
export function Layout() {
  const me = useMe();
  return (
    <>
      <header>
        <Link to="/" className="brand">{t("app.title")}</Link>
        <nav aria-label={t("app.title")}>
          <NavLink to="/" end>{t("nav.tickets")}</NavLink>
          {may(me.data, "ticket:create") && <NavLink to="/tickets/new">{t("nav.newTicket")}</NavLink>}
          {may(me.data, "contract:maintain") && <NavLink to="/customers">{t("nav.customers")}</NavLink>}
          {may(me.data, "team:maintain") && <NavLink to="/teams">{t("nav.teams")}</NavLink>}
        </nav>
        {me.data && <span className="user" data-testid="user-name">{me.data.name ?? me.data.id}</span>}
        <a href="/logout">{t("nav.logout")}</a>
      </header>
      <main>{me.isError ? <ProblemNotice error={me.error} /> : <Outlet />}</main>
    </>
  );
}
