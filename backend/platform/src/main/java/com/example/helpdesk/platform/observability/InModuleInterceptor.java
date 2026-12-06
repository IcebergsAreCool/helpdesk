package com.example.helpdesk.platform.observability;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.jboss.logging.Logger;
import org.jboss.logging.MDC;

/**
 * Sets the module in the log context. It runs outside the retries of
 * SmallRye Fault Tolerance, so the exception it sees from a consumer is the
 * final one: the event goes to the dead-letter topic next.
 */
@InModule("")
@Interceptor
@Priority(Interceptor.Priority.PLATFORM_BEFORE)
public class InModuleInterceptor {

    private static final Logger LOG = Logger.getLogger(InModuleInterceptor.class);

    @Inject
    MeterRegistry registry;

    @AroundInvoke
    Object inModule(InvocationContext context) throws Exception {
        var module = module(context);
        var previous = MDC.get("module");
        MDC.put("module", module);
        try {
            return context.proceed();
        } catch (Exception e) {
            var incoming = context.getMethod().getAnnotation(Incoming.class);
            if (incoming != null) {
                registry.counter("helpdesk.events.dead-letters", "module", module).increment();
                ErrorCodes.error(LOG, ErrorCodes.DEAD_LETTER, e,
                        "An event of channel %s goes to the dead-letter topic", incoming.value());
            }
            throw e;
        } finally {
            if (previous == null) {
                MDC.remove("module");
            } else {
                MDC.put("module", previous);
            }
        }
    }

    private static String module(InvocationContext context) {
        var onMethod = context.getMethod().getAnnotation(InModule.class);
        if (onMethod != null) {
            return onMethod.value();
        }
        for (var binding : context.getInterceptorBindings()) {
            if (binding instanceof InModule inModule) {
                return inModule.value();
            }
        }
        return "unknown";
    }
}
