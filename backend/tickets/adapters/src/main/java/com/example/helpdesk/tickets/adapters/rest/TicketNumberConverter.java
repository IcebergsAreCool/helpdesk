package com.example.helpdesk.tickets.adapters.rest;

import com.example.helpdesk.kernel.InvalidValue;
import com.example.helpdesk.tickets.domain.TicketNumber;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.ext.ParamConverter;
import jakarta.ws.rs.ext.ParamConverterProvider;
import jakarta.ws.rs.ext.Provider;
import java.lang.annotation.Annotation;
import java.lang.reflect.Type;

/**
 * Path parameters arrive as a {@link TicketNumber}. Anything that cannot be a
 * ticket number is answered with 404 and never reaches a use case.
 */
@Provider
public class TicketNumberConverter implements ParamConverterProvider {

    @Override
    @SuppressWarnings("unchecked")
    public <T> ParamConverter<T> getConverter(Class<T> rawType, Type genericType, Annotation[] annotations) {
        if (rawType != TicketNumber.class) {
            return null;
        }
        return (ParamConverter<T>) new ParamConverter<TicketNumber>() {
            @Override
            public TicketNumber fromString(String value) {
                try {
                    return new TicketNumber(value);
                } catch (InvalidValue | NullPointerException e) {
                    throw new NotFoundException(TicketProblems.notFound(String.valueOf(value)));
                }
            }

            @Override
            public String toString(TicketNumber number) {
                return number.value();
            }
        };
    }
}
