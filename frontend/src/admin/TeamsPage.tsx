import { t } from "../messages";
import { ProblemNotice } from "../ui/ProblemNotice";
import { useTeams } from "./hooks";

/** The teams with their skills and members. */
export function TeamsPage() {
  const teams = useTeams();
  return (
    <section>
      <h1>{t("teams.heading")}</h1>
      {teams.isPending && <p>{t("app.loading")}</p>}
      <ProblemNotice error={teams.error} />
      {teams.data && (
        <table>
          <thead>
            <tr>
              <th scope="col">{t("column.team")}</th>
              <th scope="col">{t("teams.skills")}</th>
              <th scope="col">{t("teams.members")}</th>
            </tr>
          </thead>
          <tbody>
            {teams.data.map((team) => (
              <tr key={team.id}>
                <td>{team.name}</td>
                <td>{team.skills.join(", ")}</td>
                <td>{team.members.join(", ")}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
