package com.codesupreme.sifarisqrupu.adminchat;

import com.codesupreme.sifarisqrupu.dao.chat.ChatRepository;
import com.codesupreme.sifarisqrupu.model.chat.Chat;
import com.codesupreme.sifarisqrupu.model.user.User;
import com.codesupreme.sifarisqrupu.push.AdminPushAuth;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DataJpaTest(properties={"spring.jpa.hibernate.ddl-auto=create-drop","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.database-platform=org.hibernate.dialect.H2Dialect","spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect","spring.jpa.properties.hibernate.generate_statistics=true","spring.datasource.url=jdbc:h2:mem:adminchat;MODE=MySQL;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER"})
@org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase(replace=org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes=AdminChatFeedTest.Config.class)
class AdminChatFeedTest {
    @Configuration @EntityScan(basePackageClasses={Chat.class,User.class})
    @EnableJpaRepositories(basePackageClasses={ChatRepository.class,AdminChatDirectory.class})
    @Import(AdminChatService.class) static class Config {}
    @Autowired AdminChatService service;
    @Autowired EntityManager em;
    @Test void feedIsLimitedOrderedAndBatchLoadsOnlyMinimalProfiles() {
        var user=User.builder().name("Reader").password("private-password").identifyPhoto(List.of("https://example.com/profile.jpg","https://example.com/private-document.jpg")).build();
        em.persist(user);
        for(int i=0;i<130;i++) em.persist(Chat.builder().groupId(i%2==0?"1":"0").message("Message "+i).userId(user.getId()).username("Sender").isSeenIds(List.of(user.getId().toString(),"invalid","-1")).thumbnail("x".repeat(10000)).build());
        em.persist(Chat.builder().groupId("3").message("Other group").build());
        em.flush();em.clear();
        var stats=em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();stats.clear();
        var result=service.feed("moto");
        var messages=(List<AdminChatMessage>)result.get("messages");
        assertEquals(52,messages.size());assertTrue(messages.stream().allMatch(m->"1".equals(m.groupId())));
        assertEquals("Message 128",messages.get(51).message());
        for(int i=1;i<messages.size();i++)assertTrue(messages.get(i).id()>messages.get(i-1).id());
        var profiles=(Map<String,Object>)result.get("profiles");
        assertEquals(Map.of("id",user.getId(),"name","Reader","photo","https://example.com/profile.jpg"),profiles.get(user.getId().toString()));
        assertEquals(2,stats.getQueryExecutionCount(),"One bounded chat query and one batched profile query");
        assertEquals(0,stats.getEntityLoadCount(),"Heavy Chat/User entities must not be loaded");
        var orders=(List<AdminChatMessage>)service.feed("orders").get("messages");assertEquals(52,orders.size());assertEquals("Message 129",orders.get(51).message());
        assertThrows(ResponseStatusException.class,()->service.feed("arbitrary-group"));
    }
    @Test void authenticationIsRequiredBeforeAnyChatRead() {
        var auth=mock(AdminPushAuth.class);var feed=mock(AdminChatService.class);
        when(auth.requireAdmin(null)).thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        assertThrows(ResponseStatusException.class,()->new AdminChatController(auth,feed).feed(null,"moto",null,null,52));
        verifyNoInteractions(feed);
    }

    @Test void historyUsesExclusiveCursorsAndDoesNotShiftWhenMessagesAreInsertedOrDeleted() {
        var original = new ArrayList<Long>();
        for (int i = 0; i < 135; i++) {
            var chat = Chat.builder().groupId("1").message("Moto " + i)
                    .timestamp(i < 70 ? "2026-11-20 23:59:59" : "2026-11-21 00:00:01").build();
            em.persist(chat);
            original.add(chat.getId());
            em.persist(Chat.builder().groupId("0").message("Other " + i).build());
        }
        em.flush();
        var first = service.feed("moto", null, null, 52);
        var firstMessages = (List<AdminChatMessage>) first.get("messages");
        assertEquals(52, firstMessages.size());
        assertEquals(true, first.get("hasMore"));
        var newest = firstMessages.get(firstMessages.size() - 1).id();

        // Remove an unread message and create more than one page of new messages.
        var removed = original.remove(20);
        em.remove(em.find(Chat.class, removed));
        var added = new ArrayList<Long>();
        for (int i = 0; i < 65; i++) {
            var chat = Chat.builder().groupId("1").message("New " + i).build();
            em.persist(chat);
            added.add(chat.getId());
        }
        em.flush();
        em.clear();
        var historyIds = new HashSet<Long>();
        firstMessages.forEach(message -> assertTrue(historyIds.add(message.id())));
        var page = first;
        while ((boolean) page.get("hasMore")) {
            page = service.feed("moto", (Long) page.get("nextBeforeId"), null, 52);
            for (var message : (List<AdminChatMessage>) page.get("messages")) {
                assertEquals("1", message.groupId());
                assertTrue(historyIds.add(message.id()), "No duplicate at a page boundary");
            }
        }
        assertEquals(new HashSet<>(original), historyIds);
        assertFalse(historyIds.contains(removed));

        var forward = service.feed("moto", null, newest, 52);
        assertEquals(true, forward.get("hasMore"));
        var caughtUp = new ArrayList<AdminChatMessage>((List<AdminChatMessage>) forward.get("messages"));
        forward = service.feed("moto", null, (Long) forward.get("nextAfterId"), 52);
        assertEquals(false, forward.get("hasMore"));
        caughtUp.addAll((List<AdminChatMessage>) forward.get("messages"));
        assertEquals(added, caughtUp.stream().map(AdminChatMessage::id).toList());
        var empty = service.feed("moto", original.get(0), null, 52);
        assertEquals(List.of(), empty.get("messages"));
        assertEquals(false, empty.get("hasMore"));
        assertNull(empty.get("nextBeforeId"));
    }

    @Test void cursorAndPageSizeAreValidated() {
        assertThrows(ResponseStatusException.class, () -> service.feed("moto", 1L, 2L, 52));
        assertThrows(ResponseStatusException.class, () -> service.feed("moto", 0L, null, 52));
        assertThrows(ResponseStatusException.class, () -> service.feed("moto", null, -1L, 52));
        assertThrows(ResponseStatusException.class, () -> service.feed("moto", null, null, 101));
        assertThrows(ResponseStatusException.class, () -> service.feed("moto", null, null, 0));
    }
}
