import { useQuery } from "@tanstack/react-query";
import { api } from "../api/client";
import { ProblemError } from "../api/problems";

/** All teams, for administrators and team leads. */
export function useTeams(enabled = true) {
  return useQuery({
    queryKey: ["teams"],
    queryFn: async () => {
      const { data, error, response } = await api.GET("/api/teams");
      if (!data) throw new ProblemError(error, response.status);
      return data;
    },
    enabled,
  });
}

/** All customers with their contracts, for contract administrators. */
export function useCustomers() {
  return useQuery({
    queryKey: ["customers"],
    queryFn: async () => {
      const { data, error, response } = await api.GET("/api/customers");
      if (!data) throw new ProblemError(error, response.status);
      return data;
    },
  });
}
