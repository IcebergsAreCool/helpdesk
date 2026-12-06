import { t } from "../messages";
import { ProblemNotice } from "../ui/ProblemNotice";
import { useCustomers } from "./hooks";

/** The customers and their contracts. Changing them is done through the API for now. */
export function CustomersPage() {
  const customers = useCustomers();
  return (
    <section>
      <h1>{t("customers.heading")}</h1>
      {customers.isPending && <p>{t("app.loading")}</p>}
      <ProblemNotice error={customers.error} />
      {customers.data && (
        <table>
          <thead>
            <tr>
              <th scope="col">{t("column.customer")}</th>
              <th scope="col">{t("customers.level")}</th>
              <th scope="col">{t("customers.contacts")}</th>
            </tr>
          </thead>
          <tbody>
            {customers.data.map((customer) => (
              <tr key={customer.id}>
                <td>{customer.name}</td>
                <td>{customer.contract.level}</td>
                <td>{customer.contacts.map((contact) => contact.name).join(", ")}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
