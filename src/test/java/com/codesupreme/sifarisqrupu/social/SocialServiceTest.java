package com.codesupreme.sifarisqrupu.social;

import com.codesupreme.sifarisqrupu.model.user.User;
import com.codesupreme.sifarisqrupu.dao.user.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties={"spring.jpa.hibernate.ddl-auto=create-drop","spring.jpa.show-sql=false","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.database-platform=org.hibernate.dialect.H2Dialect","spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect","spring.datasource.url=jdbc:h2:mem:social;MODE=MySQL;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER"})
@org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase(replace=org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes=SocialServiceTest.Config.class)
class SocialServiceTest {
    @Configuration @EntityScan(basePackageClasses={SocialSpace.class,User.class})
    @EnableJpaRepositories(basePackageClasses={SocialSpaceRepository.class,UserRepository.class})
    @Import({SocialService.class,SocialViews.class}) static class Config {}
    @Autowired SocialService service;
    @Autowired EntityManager em;
    User user;
    @BeforeEach void setup(){user=User.builder().name("Aysel").userType("customer").password("not-public").identifyPhoto(new ArrayList<>(List.of("https://i.ibb.co/old.jpg","https://i.ibb.co/document.jpg"))).build();em.persist(user);}
    SocialService.Send send(String text){return new SocialService.Send(UUID.randomUUID().toString(),text,null,null);}
    @Test void globalRetryIsOneMessageAndDoesNotUseLegacyChat(){
        var request=send("Salam");
        var first=service.sendGlobal(user.getId(),request);
        var retry=service.sendGlobal(user.getId(),request);
        assertEquals(first.get("id"),retry.get("id"));assertEquals(1L,first.get("sequence"));
        var page=service.global(null,null,40);
        assertEquals(1,((List<?>)page.get("items")).size());
        assertFalse(first.toString().contains("not-public"));assertFalse(first.toString().contains("document.jpg"));
    }
    @Test void photoMutationPreservesIdentityDocumentsAndPromptOnlyDismissedExplicitly(){
        assertEquals(false,service.me(user.getId()).get("photoPromptHandled"));
        service.updatePhoto(user.getId(),"https://i.ibb.co/new.jpg");
        assertEquals(List.of("https://i.ibb.co/new.jpg","https://i.ibb.co/document.jpg"),user.getIdentifyPhoto());
        assertEquals(true,service.me(user.getId()).get("photoPromptHandled"));
    }
    @Test void cursorAndAdSequenceRemainStableAcrossDeletesAndNewMessages(){
        var ids=new ArrayList<Long>();for(int i=0;i<12;i++)ids.add((Long)service.sendGlobal(user.getId(),send("m"+i)).get("id"));
        var first=service.global(null,null,5);var items=(List<Map<String,Object>>)first.get("items");
        assertEquals(8L,items.get(0).get("sequence"));assertEquals(12L,items.get(4).get("sequence"));assertEquals(true,first.get("hasMore"));
        service.deleteGlobal(user.getId(),ids.get(4),false);
        var older=(List<Map<String,Object>>)service.global((Long)first.get("nextBeforeId"),null,5).get("items");
        assertEquals(3L,older.get(0).get("sequence"));assertEquals(5L,older.get(2).get("sequence"));assertEquals(true,older.get(2).get("deleted"));
    }
    @Test void disabledBlockedAndMalformedMessagesAreRejected(){
        user.setIsWriteDisable(true);assertThrows(ResponseStatusException.class,()->service.sendGlobal(user.getId(),send("Salam")));
        user.setIsWriteDisable(false);
        assertThrows(ResponseStatusException.class,()->service.sendGlobal(user.getId(),new SocialService.Send("a","", "javascript:alert(1)",null)));
        assertThrows(ResponseStatusException.class,()->service.updatePhoto(user.getId(),"http://example.com/photo"));
        user.setIsDisable(true);assertThrows(ResponseStatusException.class,()->service.sendGlobal(user.getId(),send("Salam")));
    }
}
