package com.example.helpdesk.tickets.adapters.persistence;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.tickets.application.PersonalData;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.UUID;

/**
 * Removes an erased contact from the tickets: their user ID is replaced, and
 * the texts they wrote are replaced by a note. The tickets themselves, their
 * titles, and the agents' answers stay, so the helpdesk's history stays whole.
 */
@ApplicationScoped
class JpaPersonalData implements PersonalData {

    static final String ERASED = "erased";
    static final String REMOVED = "(Removed at the contact's request.)";

    @Override
    @SuppressWarnings("unchecked")
    public List<TicketId> eraseContact(UserId contact) {
        var em = TicketEntity.getEntityManager();
        List<UUID> affected = em.createNativeQuery("""
                        select id from tickets where reporter_id = ?1
                        union
                        select ticket_id from comments where author_id = ?1""", UUID.class)
                .setParameter(1, contact.value())
                .getResultList();
        em.createNativeQuery("update tickets set reporter_id = ?2, description = ?3 where reporter_id = ?1")
                .setParameter(1, contact.value()).setParameter(2, ERASED).setParameter(3, REMOVED)
                .executeUpdate();
        em.createNativeQuery("update comments set author_id = ?2, text = ?3 where author_id = ?1")
                .setParameter(1, contact.value()).setParameter(2, ERASED).setParameter(3, REMOVED)
                .executeUpdate();
        em.createNativeQuery("update attachments set added_by = ?2 where added_by = ?1")
                .setParameter(1, contact.value()).setParameter(2, ERASED)
                .executeUpdate();
        // changed rows behind Hibernate's back: entities loaded earlier in this transaction are stale
        em.clear();
        return affected.stream().map(TicketId::new).toList();
    }
}
