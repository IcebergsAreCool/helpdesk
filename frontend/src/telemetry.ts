import { getWebInstrumentations, initializeFaro } from "@grafana/faro-web-sdk";
import { TracingInstrumentation } from "@grafana/faro-web-tracing";

/**
 * Records page loads, errors, and the app's requests, and adds the
 * traceparent header to every call to the API, so that a click can be
 * followed from the browser to the database (Chapter 21). The gateway routes
 * /faro/collect to Alloy. The app starts it only in the production build:
 * during development there is no Alloy to send to.
 */
export function startTelemetry() {
  initializeFaro({
    url: "/faro/collect",
    app: { name: "helpdesk-web", version: import.meta.env.VITE_APP_VERSION },
    instrumentations: [...getWebInstrumentations(), new TracingInstrumentation()],
  });
}
