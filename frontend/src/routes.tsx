import type { RouteObject } from "react-router";
import { CustomersPage } from "./admin/CustomersPage";
import { TeamsPage } from "./admin/TeamsPage";
import { Layout } from "./Layout";
import { NewTicketForm } from "./tickets/NewTicketForm";
import { TicketList } from "./tickets/TicketList";
import { TicketPage } from "./tickets/TicketPage";

export const routes: RouteObject[] = [
  {
    path: "/",
    element: <Layout />,
    children: [
      { index: true, element: <TicketList /> },
      { path: "tickets/new", element: <NewTicketForm /> },
      { path: "tickets/:number", element: <TicketPage /> },
      { path: "customers", element: <CustomersPage /> },
      { path: "teams", element: <TeamsPage /> },
    ],
  },
];
