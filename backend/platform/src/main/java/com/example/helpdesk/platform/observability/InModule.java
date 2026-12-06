package com.example.helpdesk.platform.observability;

import jakarta.enterprise.util.Nonbinding;
import jakarta.interceptor.InterceptorBinding;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a resource, tool, consumer, or job as part of a module. While it runs,
 * every log entry carries the field {@code module}, and an event that a
 * consumer finally fails to process is counted as a dead letter.
 */
@Inherited
@InterceptorBinding
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface InModule {
    @Nonbinding String value();
}
