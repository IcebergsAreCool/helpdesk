package com.example.helpdesk.platform.observability;

import org.jboss.logging.Logger;
import org.jboss.logging.MDC;

/**
 * The codes of known problems. Rules of the log monitoring and runbooks refer
 * to them, so the message texts can change without breaking anything.
 */
public final class ErrorCodes {

    /** The outbox relay cannot publish to Kafka. */
    public static final String KAFKA_UNAVAILABLE = "HD-KAFKA-001";
    /** An event was moved to a dead-letter topic. */
    public static final String DEAD_LETTER = "HD-KAFKA-002";
    /** A module cannot reach its database. */
    public static final String DATABASE_UNAVAILABLE = "HD-DB-001";
    /** The object storage cannot be reached. */
    public static final String STORAGE_UNAVAILABLE = "HD-STORE-001";
    /** A model call failed or timed out. */
    public static final String MODEL_FAILED = "HD-AI-001";
    /** A token was rejected for its signature or audience. */
    public static final String TOKEN_REJECTED = "HD-AUTH-001";

    private ErrorCodes() {}

    /** Logs an error with its code in the log context. Never pass ticket text or personal data. */
    public static void error(Logger log, String code, Throwable cause, String format, Object... parameters) {
        MDC.put("errorCode", code);
        try {
            log.errorf(cause, format, parameters);
        } finally {
            MDC.remove("errorCode");
        }
    }

    public static void warn(Logger log, String code, Throwable cause, String format, Object... parameters) {
        MDC.put("errorCode", code);
        try {
            log.warnf(cause, format, parameters);
        } finally {
            MDC.remove("errorCode");
        }
    }
}
