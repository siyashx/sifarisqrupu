package com.codesupreme.sifarisqrupu.social;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderChatCleanup {
    private final EntityManager em;
    private final ApplicationEventPublisher events;

    public OrderChatCleanup(EntityManager em, ApplicationEventPublisher events) {
        this.em = em;
        this.events = events;
    }

    // Call with the order locked, in the same transaction as cancellation/completion.
    // Creation and sends also lock the order first. Reads lock the room.
    @Transactional(propagation = Propagation.MANDATORY)
    public void close(Long orderId) {
        var rooms = em.createQuery("""
                select s from SocialSpace s where s.kind='ORDER'
                and s.orderId=:orderId and s.spaceKey like :prefix order by s.id
                """, SocialSpace.class)
                .setParameter("orderId", orderId)
                .setParameter("prefix", "O-" + orderId + "-%")
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();
        for (var room : rooms) {
            // Wait for any in-flight enqueue, then remove only this room's push previews.
            var messages = em.createQuery("select m.id from SocialMessage m where m.spaceId=:room",Long.class)
                    .setParameter("room", room.getId()).setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
            if (!messages.isEmpty()) {
                var keys = new java.util.ArrayList<String>();
                for (Long id : messages) {
                    keys.add("order-chat-" + id);
                    keys.add("social-message-" + id); // Earlier app versions.
                }
                em.createQuery("delete from PushDelivery d where d.appCode='ELEHBER' and d.eventId in :keys")
                        .setParameter("keys",keys).executeUpdate();
            }
            em.createQuery("delete from SocialMessage m where m.spaceId=:room")
                    .setParameter("room", room.getId()).executeUpdate();
            em.createQuery("delete from SocialRead r where r.spaceId=:room")
                    .setParameter("room", room.getId()).executeUpdate();
            em.remove(room);
            events.publishEvent(new SocialChange(room.getId(), null, "ORDER_CLOSED",
                    room.getUserA(), room.getUserB(), orderId));
        }
    }
}
