import { QueryClient } from "@tanstack/react-query";
import { ProblemError } from "./problems";

/** A request the server rejected will be rejected again: only network errors and 5xx are retried. */
export function createQueryClient() {
  return new QueryClient({
    defaultOptions: {
      queries: {
        retry: (failures, error) => !(error instanceof ProblemError && error.status < 500) && failures < 2,
      },
    },
  });
}
