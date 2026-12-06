package com.example.helpdesk.platform.rest;

import com.example.helpdesk.platform.observability.ErrorCodes;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.sql.SQLTransientConnectionException;
import org.hibernate.exception.JDBCConnectionException;
import org.jboss.logging.Logger;

/**
 * Answers every exception that no other mapper handles with 500 and the
 * trace ID only. The full story is in the log, under the same trace ID.
 */
@Provider
public class UnexpectedErrors implements ExceptionMapper<Exception> {

    private static final Logger LOG = Logger.getLogger(UnexpectedErrors.class);

    @Override
    public Response toResponse(Exception exception) {
        if (exception instanceof WebApplicationException e) {
            return e.getResponse();   // 404 for an unknown path, 415, and the like
        }
        if (databaseUnavailable(exception)) {
            ErrorCodes.error(LOG, ErrorCodes.DATABASE_UNAVAILABLE, exception, "The database cannot be reached");
        } else {
            LOG.error("Unexpected error while handling a request", exception);
        }
        return Problems.internalError();
    }

    private static boolean databaseUnavailable(Throwable exception) {
        for (var cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof JDBCConnectionException || cause instanceof SQLTransientConnectionException) {
                return true;
            }
        }
        return false;
    }
}
