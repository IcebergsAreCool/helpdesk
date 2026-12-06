package com.example.helpdesk.platform.rest;

import jakarta.ws.rs.core.EntityTag;

/** The version of an aggregate as a strong ETag, such as {@code "3"}. */
public final class ETags {

    /** A version that no aggregate has: an {@code If-Match} that cannot be read never matches. */
    public static final long NO_VERSION = -1;

    private ETags() {}

    public static EntityTag of(long version) {
        return new EntityTag(Long.toString(version));
    }

    /** Reads the version from an {@code If-Match} header value. */
    public static long version(String ifMatch) {
        var value = ifMatch.strip();
        if (value.startsWith("W/")) {
            return NO_VERSION;   // a weak tag never matches for a change (RFC 9110)
        }
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return NO_VERSION;
        }
    }
}
