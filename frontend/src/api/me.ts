import { useQuery } from "@tanstack/react-query";
import { api } from "./client";
import { ProblemError } from "./problems";
import type { components } from "./schema";

export type Me = components["schemas"]["Me"];

/** The user, their organization, and their permissions; asked once, for the parts of the app that do not depend on a ticket. */
export function useMe() {
  return useQuery({
    queryKey: ["me"],
    queryFn: async () => {
      const { data, error, response } = await api.GET("/api/me");
      if (!data) throw new ProblemError(error, response.status);
      return data;
    },
    staleTime: Infinity,
  });
}

export function may(me: Me | undefined, permission: string): boolean {
  return me?.permissions.includes(permission) ?? false;
}
