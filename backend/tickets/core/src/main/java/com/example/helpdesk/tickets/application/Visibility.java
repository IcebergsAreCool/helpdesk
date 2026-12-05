package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.CustomerId;

/**
 * Which organizations' tickets an actor may see. Customer contacts and partner
 * systems see their own organization's; staff of the helpdesk see all.
 */
public sealed interface Visibility {

    record OneOrganization(CustomerId customer) implements Visibility {}

    record AllOrganizations() implements Visibility {}

    static Visibility of(Actor actor) {
        return actor.organization()
                .<Visibility>map(OneOrganization::new)
                .orElseGet(AllOrganizations::new);
    }
}
