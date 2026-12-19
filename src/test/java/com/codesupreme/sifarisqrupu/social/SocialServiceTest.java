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
    @BeforeEach void setup(){if(!org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive())return;user=User.builder().name("Aysel").userType("customer").password("not-public").identifyPhoto(new ArrayList<>(List.of("https://i.ibb.co/old.jpg","https://i.ibb.co/document.jpg"))).build();em.persist(user);}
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
        assertEquals(List.of("https://i.ibb.co/old.jpg","https://i.ibb.co/document.jpg"),user.getIdentifyPhoto());
        assertEquals("https://i.ibb.co/new.jpg",user.getProfilePhoto());
        assertNull(user.getProfileImageUrl());
        assertEquals("https://i.ibb.co/new.jpg",service.me(user.getId()).get("photo"));
        assertEquals(true,service.me(user.getId()).get("photoPromptHandled"));
    }
    @Test void profilePhotoFallbackNeverMutatesIdentityPhotosForAnyAccountRole(){
        for(String role:List.of("courier","customer","shop")){
            user.setUserType(role);user.setProfilePhoto(null);em.flush();
            assertEquals("https://i.ibb.co/old.jpg",service.me(user.getId()).get("photo"));
            service.updatePhoto(user.getId(),"https://i.ibb.co/role-profile.jpg");
            em.flush();em.clear();user=em.find(User.class,user.getId());
            assertEquals(List.of("https://i.ibb.co/old.jpg","https://i.ibb.co/document.jpg"),user.getIdentifyPhoto());
            assertEquals("https://i.ibb.co/role-profile.jpg",user.getProfilePhoto());
            assertEquals("https://i.ibb.co/role-profile.jpg",service.me(user.getId()).get("photo"));
        }
        user.setIdentifyPhoto(null);user.setProfilePhoto(null);em.flush();
        service.updatePhoto(user.getId(),"https://i.ibb.co/empty-profile.jpg");em.flush();em.clear();
        user=em.find(User.class,user.getId());assertNull(user.getIdentifyPhoto());
        assertEquals("https://i.ibb.co/empty-profile.jpg",user.getProfilePhoto());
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
    @Test void globalUnreadCountsOnlyNewOtherUsersAndReadCursorNeverGoesBack(){
        var other=User.builder().name("Other").build();em.persist(other);
        service.sendGlobal(other.getId(),send("one"));service.sendGlobal(user.getId(),send("own"));service.sendGlobal(other.getId(),send("two"));
        assertEquals(2L,service.globalUnread(user.getId()).get("unread"));
        service.readGlobal(user.getId(),2);assertEquals(1L,service.globalUnread(user.getId()).get("unread"));
        service.readGlobal(user.getId(),1);assertEquals(1L,service.globalUnread(user.getId()).get("unread"));
        service.readGlobal(user.getId(),Long.MAX_VALUE);assertEquals(0L,service.globalUnread(user.getId()).get("unread"));
    }
    @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;
    @Test @org.springframework.transaction.annotation.Transactional(propagation=org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void concurrentMessagesGetDistinctSequencesAndRetryKeepsOneRow()throws Exception{
        var tx=new org.springframework.transaction.support.TransactionTemplate(transactionManager);
        Long actor=tx.execute(status->{var u=User.builder().name("Concurrent").build();em.persist(u);service.initialize();return u.getId();});
        var pool=java.util.concurrent.Executors.newFixedThreadPool(2);var start=new java.util.concurrent.CountDownLatch(2);
        try{
            var futures=new ArrayList<java.util.concurrent.Future<Map<String,Object>>>();
            for(int i=0;i<2;i++){final String client="parallel-"+i;futures.add(pool.submit(()->tx.execute(status->{service.globalSpace();start.countDown();try{if(!start.await(10,java.util.concurrent.TimeUnit.SECONDS))throw new IllegalStateException("No second worker");}catch(InterruptedException e){throw new RuntimeException(e);}return service.sendGlobal(actor,new SocialService.Send(client,"message",null,null));})));}
            var a=futures.get(0).get(15,java.util.concurrent.TimeUnit.SECONDS);var b=futures.get(1).get(15,java.util.concurrent.TimeUnit.SECONDS);assertNotEquals(a.get("sequence"),b.get("sequence"));
            assertEquals(a.get("id"),service.sendGlobal(actor,new SocialService.Send("parallel-0","message",null,null)).get("id"));
        }finally{pool.shutdownNow();tx.executeWithoutResult(status->{em.createQuery("delete from SocialMessage where senderId=:actor").setParameter("actor",actor).executeUpdate();em.remove(em.find(User.class,actor));em.createQuery("update SocialSpace set sequence=0 where spaceKey='GLOBAL'").executeUpdate();});}
    }
}
