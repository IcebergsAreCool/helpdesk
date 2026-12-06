package com.example.helpdesk.platform.observability;

import io.quarkus.security.AuthenticationRedirectException;
import io.quarkus.security.spi.runtime.AuthenticationFailureEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.jboss.logging.Logger;

/** Logs rejected tokens with their code, so that security operations' rule can look for patterns. */
@ApplicationScoped
public class AuthenticationFailures {

    private static final Logger LOG = Logger.getLogger(AuthenticationFailures.class);

    void onFailure(@Observes AuthenticationFailureEvent event) {
        var failure = event.getAuthenticationFailure();
        if (failure instanceof AuthenticationRedirectException) {
            return; // a browser without a session, sent to the login: nothing was rejected
        }
        // the cause names the reason, such as a wrong audience; never the token itself
        ErrorCodes.warn(LOG, ErrorCodes.TOKEN_REJECTED, null, "Authentication failed: %s",
                failure.getClass().getSimpleName());
    }
}
