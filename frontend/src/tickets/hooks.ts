import { useInfiniteQuery, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { api } from "../api/client";
import { ProblemError } from "../api/problems";
import type { components } from "../api/schema";

export type TicketDetails = components["schemas"]["TicketDetails"];
export type CreateTicketRequest = components["schemas"]["CreateTicketRequest"];
export type CommentRequest = components["schemas"]["CommentRequest"];
export type ReviewRequest = components["schemas"]["ReviewRequest"];

/** The keys of the cache: one ticket, and the lists that show it. */
const ticketKey = (number: string) => ["tickets", number];
const listsKey = ["ticket-lists"];

/** One ticket, with its version from the ETag, which every change sends back in If-Match. */
export function useTicket(number: string) {
  return useQuery({
    queryKey: ticketKey(number),
    queryFn: async () => {
      const { data, error, response } = await api.GET("/api/tickets/{number}", {
        params: { path: { number } },
      });
      if (!data) throw new ProblemError(error, response.status);
      return { ticket: data, version: response.headers.get("ETag") ?? "" };
    },
  });
}

/** The tickets the user may see, newest first, a page at a time. */
export function useTickets(show: "open" | "all") {
  return useInfiniteQuery({
    queryKey: [...listsKey, show],
    queryFn: async ({ pageParam }) => {
      const { data, error, response } = await api.GET("/api/tickets", {
        params: { query: { state: show === "open" ? ["OPEN"] : undefined, after: pageParam, size: 25 } },
      });
      if (!data) throw new ProblemError(error, response.status);
      return data;
    },
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (page) => page.next ?? undefined,
  });
}

export function useCreateTicket() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (ticket: CreateTicketRequest) => {
      const { data, error, response } = await api.POST("/api/tickets", { body: ticket });
      if (!data) throw new ProblemError(error, response.status);
      return data;
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: listsKey }),
  });
}

/** After a change, the ticket and every list that shows it are loaded again. */
function useRefresh(number: string) {
  const queryClient = useQueryClient();
  return () =>
    Promise.all([
      queryClient.invalidateQueries({ queryKey: ticketKey(number) }),
      queryClient.invalidateQueries({ queryKey: listsKey }),
    ]);
}

export function useResolveTicket(number: string) {
  const refresh = useRefresh(number);
  return useMutation({
    mutationFn: async ({ solution, version }: { solution: string; version: string }) => {
      const { error, response } = await api.POST("/api/tickets/{number}/resolve", {
        params: { path: { number }, header: { "If-Match": version } },
        body: { solution },
      });
      if (!response.ok) throw new ProblemError(error, response.status);
    },
    onSuccess: refresh,
  });
}

export function useReopenTicket(number: string) {
  const refresh = useRefresh(number);
  return useMutation({
    mutationFn: async ({ reason, version }: { reason: string; version: string }) => {
      const { error, response } = await api.POST("/api/tickets/{number}/reopen", {
        params: { path: { number }, header: { "If-Match": version } },
        body: { reason },
      });
      if (!response.ok) throw new ProblemError(error, response.status);
    },
    onSuccess: refresh,
  });
}

export function useAddComment(number: string) {
  const refresh = useRefresh(number);
  return useMutation({
    mutationFn: async (comment: CommentRequest) => {
      const { error, response } = await api.POST("/api/tickets/{number}/comments", {
        params: { path: { number } },
        body: comment,
      });
      if (!response.ok) throw new ProblemError(error, response.status);
    },
    onSuccess: refresh,
  });
}

export function useAttachFile(number: string) {
  const refresh = useRefresh(number);
  return useMutation({
    mutationFn: async (file: File) => {
      const { error, response } = await api.POST("/api/tickets/{number}/attachments", {
        params: { path: { number } },
        // The generated type describes the file as a string; the browser sends the form as it is.
        body: { file: file as unknown as string },
        bodySerializer: (body) => {
          const form = new FormData();
          form.append("file", body.file as unknown as File);
          return form;
        },
      });
      if (!response.ok) throw new ProblemError(error, response.status);
    },
    onSuccess: refresh,
  });
}

export function useReviewSuggestion(number: string) {
  const refresh = useRefresh(number);
  return useMutation({
    mutationFn: async ({ review, version }: { review: ReviewRequest; version: string }) => {
      const { error, response } = await api.POST("/api/tickets/{number}/suggestion/review", {
        params: { path: { number }, header: { "If-Match": version } },
        body: review,
      });
      if (!response.ok) throw new ProblemError(error, response.status);
    },
    onSuccess: refresh,
  });
}

/** Moves the ticket in the Teams module; the ticket shows the new team once the event has arrived. */
export function useReassignTicket(ticketId: string, number: string) {
  const refresh = useRefresh(number);
  return useMutation({
    mutationFn: async ({ team, agent }: { team: string; agent?: string }) => {
      const { data, error, response } = await api.POST("/api/assignments/{ticketId}/reassign", {
        params: { path: { ticketId } },
        body: { team, agent },
      });
      if (!data) throw new ProblemError(error, response.status);
      return data;
    },
    onSuccess: refresh,
  });
}

export function useSimilarTickets(number: string) {
  return useQuery({
    queryKey: ["similar", number],
    queryFn: async () => {
      const { data, error, response } = await api.GET("/api/tickets/{number}/similar", {
        params: { path: { number } },
      });
      if (!data) throw new ProblemError(error, response.status);
      return data;
    },
  });
}
