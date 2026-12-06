import createClient, { type Middleware } from "openapi-fetch";
import type { paths } from "./schema";

/** Sends the whole page to the login, which returns the user to the same place afterwards. */
export function loginAgain() {
  const returnTo = window.location.pathname + window.location.search;
  window.location.assign(`/login?returnTo=${encodeURIComponent(returnTo)}`);
}

const sessionHandling: Middleware = {
  onRequest({ request }) {
    // Tells Quarkus that a script sends the request (Chapter 17): it answers
    // an expired session with 499 instead of a redirect to Keycloak, and its
    // filter against cross-site requests lets the request through.
    request.headers.set("X-Requested-With", "JavaScript");
    return request;
  },
  onResponse({ response }) {
    if (response.status === 499) {
      loginAgain();
    }
    return response;
  },
};

export const api = createClient<paths>({
  // The API is under the same address the app was loaded from, in every environment.
  baseUrl: window.location.origin,
  // Looks up fetch for each request: the telemetry wraps it after this module is loaded.
  fetch: (request) => globalThis.fetch(request),
});
api.use(sessionHandling);
