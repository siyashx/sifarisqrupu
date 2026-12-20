package com.codesupreme.sifarisqrupu.social;
import com.codesupreme.sifarisqrupu.model.user.User;
import com.codesupreme.sifarisqrupu.model.order.Order;
import com.codesupreme.sifarisqrupu.dao.order.OrderRepository;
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

@DataJpaTest(properties={"spring.jpa.hibernate.ddl-auto=create-drop","spring.jpa.show-sql=false","spring.datasource.driver-class-name=org.h2.Driver","spring.jpa.database-platform=org.hibernate.dialect.H2Dialect","spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect","spring.datasource.url=jdbc:h2:mem:socialconv;MODE=MySQL;DB_CLOSE_DELAY=-1;NON_KEYWORDS=USER"})
@org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase(replace=org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(classes=SocialConversationTest.Config.class)
class SocialConversationTest {
    @Configuration @EntityScan(basePackageClasses={SocialSpace.class,User.class,Order.class,com.codesupreme.sifarisqrupu.push.PushDevice.class})
    @EnableJpaRepositories(basePackageClasses={SocialSpaceRepository.class,com.codesupreme.sifarisqrupu.dao.user.UserRepository.class,OrderRepository.class})
    @Import({OrderChatCleanup.class,SocialService.class,SocialViews.class,SocialConversationService.class,SocialEventService.class,SocialDeliveryGuard.class}) static class Config {}
    @Autowired SocialConversationService conversations;@Autowired SocialService messages;@Autowired SocialEventService events;@Autowired EntityManager em;
    @Autowired SocialDeliveryGuard delivery;
    @Autowired OrderChatCleanup cleanup;
    @Autowired OrderRepository orders;
    User a,b,c;Order order;
    User add(String name){var u=User.builder().name(name).phoneNumber("0501234567").password("private").build();em.persist(u);return u;}
    @BeforeEach void setup(){a=add("A");b=add("B");c=add("C");order=Order.builder().customerId(a.getId()).courierId(b.getId()).status("to_customer").isDisable(false).build();em.persist(order);}
    SocialService.Send send(String text){return new SocialService.Send(UUID.randomUUID().toString(),text,null,null);}
    @Test void directIsUniqueAndStrangerCannotReadOrSend(){
        long id=(Long)conversations.direct(a.getId(),b.getId()).get("id");assertEquals(id,conversations.direct(b.getId(),a.getId()).get("id"));
        conversations.send(a.getId(),id,send("Private"));
        assertThrows(ResponseStatusException.class,()->conversations.feed(c.getId(),id,null,null,40));
        assertThrows(ResponseStatusException.class,()->conversations.send(c.getId(),id,send("Intruder")));
        assertEquals(1,((List<?>)conversations.feed(b.getId(),id,null,null,40).get("items")).size());
    }
    private com.codesupreme.sifarisqrupu.service.impl.order.OrderServiceImpl orderService() {
        return new com.codesupreme.sifarisqrupu.service.impl.order.OrderServiceImpl(cleanup, orders,
                new org.modelmapper.ModelMapper(),
                org.mockito.Mockito.mock(com.codesupreme.sifarisqrupu.service.impl.mototaxi.MotoTaxiPricingService.class));
    }

    @Test void reassignmentRevokesOldCourierAndNewCourierGetsCleanConversation(){
        long oldId=(Long)conversations.order(a.getId(),order.getId()).get("id");
        conversations.send(b.getId(),oldId,send("old"));
        conversations.send(a.getId(),oldId,send("customer"));
        assertEquals(0L,conversations.unread(b.getId()).get("unread"));
        assertTrue(((List<?>)conversations.list(a.getId()).get("items")).isEmpty());
        orderService().updateOrder(order.getId(), com.codesupreme.sifarisqrupu.dto.order.OrderDto.builder().courierId(c.getId()).build());
        em.flush();
        assertThrows(ResponseStatusException.class,()->conversations.feed(b.getId(),oldId,null,null,40));
        long newId=(Long)conversations.order(c.getId(),order.getId()).get("id");assertNotEquals(oldId,newId);
        assertTrue(((List<?>)conversations.feed(c.getId(),newId,null,null,40).get("items")).isEmpty());
        assertThrows(ResponseStatusException.class,()->conversations.feed(a.getId(),oldId,null,null,40));
        assertTrue(((List<?>)conversations.list(b.getId()).get("items")).isEmpty());
    }

    @Test void personalBlockDoesNotPreventActiveOrderContactAndTerminalOrderCannotReopen(){
        long direct=(Long)conversations.direct(a.getId(),b.getId()).get("id");conversations.block(a.getId(),b.getId(),true);
        assertThrows(ResponseStatusException.class,()->conversations.send(b.getId(),direct,send("blocked")));
        long active=(Long)conversations.order(a.getId(),order.getId()).get("id");assertNotNull(conversations.send(b.getId(),active,send("Yoldayam")).get("id"));
        order.setStatus("completed");
        assertThrows(ResponseStatusException.class,()->conversations.order(a.getId(),order.getId()));
        assertThrows(ResponseStatusException.class,()->conversations.feed(a.getId(),active,null,null,40));
        assertThrows(ResponseStatusException.class,()->conversations.send(b.getId(),active,send("closed")));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings={"completed","cancelled","disabled"})
    void onlyThisOrderIsErased(String status) {
        Long buyer=a.getId(), courier=b.getId(), id=order.getId();
        Long direct=(Long)conversations.direct(buyer,courier).get("id");
        conversations.send(buyer,direct,send("Personal"));
        Long room=(Long)conversations.order(buyer,id).get("id");
        assertNotEquals(direct,room);
        String image="https://i.ibb.co/example/test.jpg";
        var photo=conversations.send(buyer,room,new SocialService.Send("image-1","",image,null));
        assertEquals(image,conversations.message(courier,room,(Long)photo.get("id")).get("imageUrl"));
        var preview=new com.codesupreme.sifarisqrupu.push.PushDelivery();
        preview.setEventId("order-chat-"+photo.get("id"));preview.setDeviceId(77L);
        preview.setAppCode("ELEHBER");preview.setState("SENT");preview.setPayload("preview");
        em.persist(preview);
        conversations.send(courier,room,send("Yoldayam"));
        conversations.read(courier,room,1L);
        assertEquals(1L,conversations.unread(courier).get("unread"));
        assertEquals(0L,conversations.unread(buyer).get("unread"));
        assertEquals(1,((List<?>)conversations.list(buyer).get("items")).size());
        var service=orderService();
        service.updateOrder(id,com.codesupreme.sifarisqrupu.dto.order.OrderDto.builder().status("on_the_way").build());
        assertEquals(2,((List<?>)conversations.feed(buyer,room,null,null,40).get("items")).size());
        var update=new com.codesupreme.sifarisqrupu.dto.order.OrderDto();
        if(status.equals("disabled"))update.setIsDisable(true);else update.setStatus(status);
        service.updateOrder(id,update);
        em.flush();em.clear();
        assertNull(em.find(SocialSpace.class,room));
        assertNull(em.find(com.codesupreme.sifarisqrupu.push.PushDelivery.class,preview.getId()));
        assertNull(em.find(SocialRead.class,room+"-"+courier));
        assertTrue(messages.messages().findBySpaceIdAndIdGreaterThanOrderByIdAsc(room,0L,org.springframework.data.domain.PageRequest.of(0,10)).isEmpty());
        assertEquals(1,((List<?>)conversations.feed(courier,direct,null,null,40).get("items")).size());
        var next=Order.builder().customerId(buyer).courierId(courier).status("to_customer").isDisable(false).build();
        em.persist(next);
        Long fresh=(Long)conversations.order(buyer,next.getId()).get("id");
        assertNotEquals(room,fresh);
        assertTrue(((List<?>)conversations.feed(courier,fresh,null,null,40).get("items")).isEmpty());
    }

    @Test void orderUnreadIsPrivateCountsOnlyPeerMessagesAndClearsAfterRead() {
        long id=order.getId();
        assertEquals(0,conversations.orderState(a.getId(),id).get("unread"));
        assertTrue(messages.spaces().findBySpaceKey("O-"+id+"-"+b.getId()).isEmpty());
        assertThrows(ResponseStatusException.class,()->conversations.orderState(c.getId(),id));
        long room=(Long)conversations.order(a.getId(),id).get("id");
        conversations.send(a.getId(),room,send("Customer"));
        conversations.send(b.getId(),room,send("Courier"));
        assertEquals(1L,conversations.orderState(a.getId(),id).get("unread"));
        assertEquals(1L,conversations.orderState(b.getId(),id).get("unread"));
        conversations.read(a.getId(),room,2L);
        assertEquals(0L,conversations.orderState(a.getId(),id).get("unread"));
        assertEquals(1L,conversations.orderState(b.getId(),id).get("unread"));
        assertEquals(b.getPhoneNumber(),conversations.feed(a.getId(),room,null,null,40).get("peerPhone"));
        long direct=(Long)conversations.direct(a.getId(),b.getId()).get("id");
        assertFalse(conversations.feed(a.getId(),direct,null,null,40).containsKey("peerPhone"));
        order.setStatus("completed");
        assertEquals(true,conversations.orderState(a.getId(),id).get("closed"));
        assertEquals(0,conversations.orderState(a.getId(),id).get("unread"));
    }

    @Test void noReplyEditOrDeleteInOrderChat() {
        Long room=(Long)conversations.order(a.getId(),order.getId()).get("id");
        Long id=(Long)conversations.send(a.getId(),room,send("Salam")).get("id");
        assertThrows(ResponseStatusException.class,()->conversations.send(b.getId(),room,new SocialService.Send("reply","hey",null,id)));
        assertThrows(ResponseStatusException.class,()->conversations.edit(a.getId(),room,id,"changed"));
        assertThrows(ResponseStatusException.class,()->conversations.delete(a.getId(),room,id));
    }

    @Test void scopedTestEventsNeverLeakToOtherAccounts(){
        b.setPhoneNumber("qa-eqa0123456789abcdef-1");em.flush();
        var created=events.create(b.getId(),new SocialEventService.Create("Moto görüş","",null,2),false);long id=(Long)created.get("id");
        var e=em.find(SocialEvent.class,id);e.setTestViewerId(a.getId());em.flush();
        assertEquals(1L,events.unread(a.getId()).get("unread"));assertEquals(0L,events.unread(c.getId()).get("unread"));
        assertTrue(((List<?>)events.list(c.getId(),null,false,false).get("items")).isEmpty());
        assertThrows(ResponseStatusException.class,()->events.detail(c.getId(),id));assertThrows(ResponseStatusException.class,()->events.join(c.getId(),id));assertThrows(ResponseStatusException.class,()->events.read(c.getId(),id));
        var data=Map.of("event","event_created","socialEventId",""+id);assertFalse(delivery.allows(data,c.getId()));assertTrue(delivery.allows(data,a.getId()));
        events.join(a.getId(),id);assertEquals(2L,events.detail(a.getId(),id).get("participantCount"));events.read(a.getId(),id);assertEquals(0L,events.unread(a.getId()).get("unread"));
        assertThrows(ResponseStatusException.class,()->events.share(b.getId(),id,false));
    }
    @Test void removalNotificationOnlyTargetsRemovedParticipantAndRespectsMuteReadAndRejoin(){
        long id=(Long)events.create(a.getId(),new SocialEventService.Create("Moto görüş","",null),false).get("id");events.join(b.getId(),id);events.join(c.getId(),id);events.read(b.getId(),id);
        var data=Map.of("event","event_created","activity","participant_removed","socialEventId",""+id,"participantId",""+b.getId());
        assertFalse(delivery.allows(data,b.getId()));events.removeParticipant(a.getId(),id,b.getId());assertTrue(delivery.allows(data,b.getId()));assertFalse(delivery.allows(data,a.getId()));assertFalse(delivery.allows(data,c.getId()));
        events.mute(b.getId(),true);assertFalse(delivery.allows(data,b.getId()));events.mute(b.getId(),false);events.join(b.getId(),id);assertFalse(delivery.allows(data,b.getId()));
        events.removeParticipant(a.getId(),id,b.getId());events.finish(a.getId(),id,false);assertFalse(delivery.allows(data,b.getId()));
    }
    @Test void voluntaryLeaveNotifiesOnlyOwnerEvenAfterReadAndRespectsMuteAndRejoin(){
        long id=(Long)events.create(a.getId(),new SocialEventService.Create("Moto görüş","",null),false).get("id");events.join(b.getId(),id);events.join(c.getId(),id);events.read(a.getId(),id);
        var data=Map.of("event","event_created","activity","participant_left","socialEventId",""+id,"actorId",""+b.getId());
        assertFalse(delivery.allows(data,a.getId()));events.leave(b.getId(),id);assertTrue(delivery.allows(data,a.getId()));assertFalse(delivery.allows(data,b.getId()));assertFalse(delivery.allows(data,c.getId()));
        events.mute(a.getId(),true);assertFalse(delivery.allows(data,a.getId()));events.mute(a.getId(),false);
        events.join(b.getId(),id);assertFalse(delivery.allows(data,a.getId()));events.leave(b.getId(),id);events.finish(a.getId(),id,false);assertFalse(delivery.allows(data,a.getId()));
    }
    @Test void joinNotificationsTargetCreatorAndExistingMembersAndIgnoreReadButRespectMuteAndRemoval(){
        var outsider=add("Outsider");long id=(Long)events.create(a.getId(),new SocialEventService.Create("Moto görüş","",null),false).get("id");events.join(b.getId(),id);events.join(c.getId(),id);em.flush();
        var recipients=em.createQuery(SocialEventSignals.JOIN_RECIPIENT_QUERY,Long.class).setParameter("event",id).setParameter("actor",c.getId()).getResultList();assertEquals(Set.of(a.getId(),b.getId()),new HashSet<>(recipients));
        var data=Map.of("event","event_created","activity","participant_joined","socialEventId",""+id,"actorId",""+c.getId());
        events.read(a.getId(),id);events.read(b.getId(),id);assertTrue(delivery.allows(data,a.getId()));assertTrue(delivery.allows(data,b.getId()));assertFalse(delivery.allows(data,c.getId()));assertFalse(delivery.allows(data,outsider.getId()));
        events.mute(b.getId(),true);assertFalse(delivery.allows(data,b.getId()));em.flush();assertEquals(List.of(a.getId()),em.createQuery(SocialEventSignals.JOIN_RECIPIENT_QUERY,Long.class).setParameter("event",id).setParameter("actor",c.getId()).getResultList());
        events.mute(b.getId(),false);events.removeParticipant(a.getId(),id,b.getId());assertFalse(delivery.allows(data,b.getId()));
        events.leave(c.getId(),id);assertFalse(delivery.allows(data,a.getId()));
    }
    @Test void onlyEventCreatorCanRemoveOthersAndCapacityIsReleased(){
        long id=(Long)events.create(a.getId(),new SocialEventService.Create("Moto görüş","",null,2),false).get("id");events.join(b.getId(),id);
        assertThrows(ResponseStatusException.class,()->events.removeParticipant(b.getId(),id,a.getId()));
        assertThrows(ResponseStatusException.class,()->events.removeParticipant(c.getId(),id,b.getId()));
        assertThrows(ResponseStatusException.class,()->events.removeParticipant(a.getId(),id,a.getId()));
        assertEquals(2L,events.detail(a.getId(),id).get("participantCount"));
        var result=events.removeParticipant(a.getId(),id,b.getId());assertEquals(1L,result.get("participantCount"));assertEquals(false,result.get("full"));
        var removed=events.detail(b.getId(),id);assertEquals(false,removed.get("joined"));assertFalse(removed.toString().contains("0501234567"));
        assertEquals(1L,events.removeParticipant(a.getId(),id,b.getId()).get("participantCount"));
        events.join(c.getId(),id);assertEquals(2L,events.detail(a.getId(),id).get("participantCount"));
        events.finish(a.getId(),id,false);assertThrows(ResponseStatusException.class,()->events.removeParticipant(a.getId(),id,c.getId()));
    }
    @Test void eventJoinAndShareAreIdempotentAndPhonesRequireMembership(){
        var created=events.create(a.getId(),new SocialEventService.Create("Çay içirəm", "Bakı",System.currentTimeMillis()),false);long id=(Long)created.get("id");
        var outsider=events.detail(c.getId(),id);assertFalse(outsider.toString().contains("0501234567"));
        events.join(b.getId(),id);events.join(b.getId(),id);
        assertEquals(2L,events.detail(a.getId(),id).get("participantCount"));assertTrue(events.detail(b.getId(),id).toString().contains("0501234567"));
        assertNotEquals(events.share(a.getId(),id,false).get("id"),events.share(a.getId(),id,false).get("id"));
        events.finish(a.getId(),id,false);assertThrows(ResponseStatusException.class,()->events.join(c.getId(),id));
    }
    @Test void globalNotificationsRequireOptInAndAlreadyReadMessagesDoNotNotify(){
        var message=messages.sendGlobal(a.getId(),send("one"));
        var data=Map.of("scope","social","conversationId",message.get("conversationId").toString(),"messageSequence",message.get("sequence").toString());
        assertFalse(delivery.allows(data,b.getId()));messages.mute(b.getId(),false);assertTrue(delivery.allows(data,b.getId()));messages.readGlobal(b.getId(),1);assertFalse(delivery.allows(data,b.getId()));
    }
    @Test void inboxPagesAllConversationsWithBoundedBatchQueries(){
        for(int i=0;i<65;i++){var peer=add("Peer "+i);long id=(Long)conversations.direct(a.getId(),peer.getId()).get("id");conversations.send(peer.getId(),id,send("Salam"));}
        em.flush();em.clear();var stats=em.getEntityManagerFactory().unwrap(org.hibernate.SessionFactory.class).getStatistics();stats.setStatisticsEnabled(true);stats.clear();
        var first=conversations.list(a.getId(),null,null);assertEquals(60,((List<?>)first.get("items")).size());assertEquals(true,first.get("hasMore"));assertTrue(stats.getQueryExecutionCount()<=9,"Inbox must batch profiles, reads, last messages and counts");
        var next=conversations.list(a.getId(),(Long)first.get("nextBeforeUpdatedAt"),(Long)first.get("nextBeforeId"));assertEquals(5,((List<?>)next.get("items")).size());assertEquals(false,next.get("hasMore"));
    }
    @Test void directoryIsBoundedAndOmitsSelfDisabledBlockedAndSensitiveFields(){
        var hidden=add("Hidden");hidden.setIsDisable(true);em.flush();
        conversations.block(a.getId(),b.getId(),true);
        var result=conversations.people(a.getId(),"",null,1);
        var first=(List<Map<String,Object>>)result.get("items");assertEquals(1,first.size());
        assertEquals(c.getId(),first.get(0).get("id"));
        assertEquals(Set.of("id","name","photo","avatarPath","phoneMasked"),first.get(0).keySet());
        assertEquals("0501*****67",first.get(0).get("phoneMasked"));
        assertFalse(result.toString().contains("0501234567"));
        assertTrue(((List<?>)conversations.people(a.getId(),"Hidden",null,40).get("items")).isEmpty());
    }
    @Test void privateImagesStayPrivateAndUnreadTotalClearsOnlyOnRead(){
        long id=(Long)conversations.direct(a.getId(),b.getId()).get("id");
        var request=new SocialService.Send("private-image","","https://i.ibb.co/private.jpg",null);
        var saved=conversations.send(a.getId(),id,request);
        assertEquals("https://i.ibb.co/private.jpg",saved.get("imageUrl"));
        assertEquals(1L,conversations.unread(b.getId()).get("unread"));
        assertEquals(0L,conversations.unread(a.getId()).get("unread"));
        assertThrows(ResponseStatusException.class,()->conversations.feed(c.getId(),id,null,null,40));
        conversations.read(b.getId(),id,((Number)saved.get("sequence")).longValue());
        assertEquals(0L,conversations.unread(b.getId()).get("unread"));
    }
    @Test void directoryPagesAndTreatsSearchWildcardsLiterally(){
        var first=conversations.people(a.getId(),"",null,1);
        assertEquals(true,first.get("hasMore"));assertEquals(b.getId(),first.get("nextAfterId"));
        var second=conversations.people(a.getId(),"",(Long)first.get("nextAfterId"),1);
        assertEquals(c.getId(),((List<Map<String,Object>>)second.get("items")).get(0).get("id"));
        var literal=add("%Literal");em.flush();
        var escaped=(List<Map<String,Object>>)conversations.people(a.getId(),"%",null,40).get("items");
        assertEquals(1,escaped.size());assertEquals(literal.getId(),escaped.get(0).get("id"));
        assertThrows(ResponseStatusException.class,()->conversations.people(a.getId(),"",-1L,40));
    }
    @Test void directorySortsAllPagesByNameAndKeepsDuplicateNames(){
        var z=add("Sort Zoe");var alex=add("Sort alex");var same=add("Sort Alex");var bob=add("Sort bob");em.flush();
        Long after=null;String afterName=null;var seen=new ArrayList<Long>();
        for(int i=0;i<4;i++){
            var page=conversations.people(a.getId(),"Sort ",after,afterName,1);
            var rows=(List<Map<String,Object>>)page.get("items");assertEquals(1,rows.size());
            seen.add((Long)rows.get(0).get("id"));assertEquals(i<3,page.get("hasMore"));
            after=(Long)page.get("nextAfterId");afterName=(String)page.get("nextAfterName");
        }
        assertEquals(List.of(alex.getId(),same.getId(),bob.getId(),z.getId()),seen);
        var legacy=conversations.people(a.getId(),"Sort ",same.getId(),1);
        assertEquals(bob.getId(),((List<Map<String,Object>>)legacy.get("items")).get(0).get("id"));
    }
    @Test void privateMutePersistsAndDoesNotAffectGlobalNotificationsOrUnread(){
        long id=(Long)conversations.direct(a.getId(),b.getId()).get("id");
        var message=conversations.send(a.getId(),id,send("Private"));
        var data=Map.of("scope","social","conversationId",""+id,"messageSequence",message.get("sequence").toString(),"messageId",message.get("id").toString());
        assertEquals(false,messages.me(b.getId()).get("privateMuted"));assertTrue(delivery.allows(data,b.getId()));
        messages.mute(b.getId(),false);var global=messages.sendGlobal(a.getId(),send("Global"));
        var globalData=Map.of("scope","social","conversationId",global.get("conversationId").toString(),"messageSequence",global.get("sequence").toString());
        messages.mutePrivate(b.getId(),true);em.flush();em.clear();
        assertEquals(true,messages.me(b.getId()).get("privateMuted"));assertFalse(delivery.allows(data,b.getId()));
        assertTrue(delivery.allows(globalData,b.getId()));assertEquals(1L,conversations.unread(b.getId()).get("unread"));
        assertEquals(true,conversations.unread(b.getId()).get("privateMuted"));
        var orderRoom=conversations.order(a.getId(),order.getId());
        var orderMessage=conversations.send(a.getId(),(Long)orderRoom.get("id"),send("Order chat"));
        var orderData=Map.of("scope","social","conversationId",orderRoom.get("id").toString(),"messageSequence",orderMessage.get("sequence").toString());
        assertTrue(delivery.allows(orderData,b.getId()));
        messages.mutePrivate(b.getId(),false);assertTrue(delivery.allows(data,b.getId()));assertTrue(delivery.allows(orderData,b.getId()));
        messages.mute(b.getId(),true);assertFalse(delivery.allows(globalData,b.getId()));assertTrue(delivery.allows(data,b.getId()));
    }
    @Test void deletedMessagesAreRejectedEvenIfPreviewWasAlreadyQueued(){
        var message=messages.sendGlobal(a.getId(),send("Delete before delivery"));messages.mute(b.getId(),false);
        var data=Map.of("scope","social","conversationId",message.get("conversationId").toString(),"messageSequence",message.get("sequence").toString(),"messageId",message.get("id").toString());
        assertTrue(delivery.allows(data,b.getId()));messages.deleteGlobal(a.getId(),(Long)message.get("id"),false);
        assertFalse(delivery.allows(data,b.getId()));
    }
    @Test void openingDirectConversationDoesNotAddItToEitherInboxUntilFirstMessage(){
        long id=(Long)conversations.direct(a.getId(),b.getId()).get("id");
        assertTrue(((List<?>)conversations.list(a.getId()).get("items")).isEmpty());
        assertTrue(((List<?>)conversations.list(b.getId()).get("items")).isEmpty());
        conversations.send(b.getId(),id,send("İlk mesaj"));
        assertEquals(1,((List<?>)conversations.list(a.getId()).get("items")).size());
        assertEquals(1,((List<?>)conversations.list(b.getId()).get("items")).size());
    }
    @Test void phoneIsMaskedForDirectoryAndIsNeverUsedAsSearchField(){
        b.setPhoneNumber("+994 (55) 616-55-35");em.flush();
        var rows=(List<Map<String,Object>>)conversations.people(a.getId(),"B",null,40).get("items");
        assertEquals(1,rows.size());assertEquals("0556*****35",rows.get(0).get("phoneMasked"));
        assertFalse(rows.toString().contains("616-55"));assertFalse(rows.get(0).containsKey("phone"));assertFalse(rows.get(0).containsKey("phoneNumber"));
        for(String phone:List.of("+994556165535","0556165535","556165535","0556","35"))
            assertTrue(((List<?>)conversations.people(a.getId(),phone,null,40).get("items")).isEmpty());
        assertEquals("0556*****35",SocialViews.maskedPhone("0556165535"));
        assertEquals("0556*****35",SocialViews.maskedPhone("00994556165535"));
        assertEquals("0556*****35",SocialViews.maskedPhone("556165535"));
        assertEquals("",SocialViews.maskedPhone(null));assertEquals("",SocialViews.maskedPhone("123"));
    }
    @Test void avatarSourceChecksAccountAndBlocksBeforeImageAccess(){
        b.setIdentifyPhoto(List.of("https://i.ibb.co/example/profile.jpg"));em.flush();
        assertEquals("https://i.ibb.co/example/profile.jpg",conversations.avatarSource(a.getId(),b.getId()));
        conversations.block(a.getId(),b.getId(),true);
        assertThrows(ResponseStatusException.class,()->conversations.avatarSource(a.getId(),b.getId()));
        b.setIsDisable(true);
        assertThrows(ResponseStatusException.class,()->conversations.avatarSource(c.getId(),b.getId()));
    }
    @Test void privateEditDeleteRequireOwnershipAndUpdateBothParticipantsWithoutNewSequence(){
        long id=(Long)conversations.direct(a.getId(),b.getId()).get("id");
        long mid=(Long)conversations.send(a.getId(),id,send("Original")).get("id");
        assertThrows(ResponseStatusException.class,()->conversations.edit(b.getId(),id,mid,"Other"));
        assertThrows(ResponseStatusException.class,()->conversations.delete(b.getId(),id,mid));
        assertThrows(ResponseStatusException.class,()->conversations.message(c.getId(),id,mid));
        assertThrows(ResponseStatusException.class,()->conversations.edit(a.getId(),id,mid," "));
        var changed=conversations.edit(a.getId(),id,mid,"Edited");
        assertEquals("Edited",changed.get("text"));assertEquals(true,changed.get("edited"));assertEquals(1L,changed.get("sequence"));
        assertEquals("Edited",conversations.message(b.getId(),id,mid).get("text"));
        assertEquals(1L,conversations.unread(b.getId()).get("unread"));
        conversations.delete(a.getId(),id,mid);conversations.delete(a.getId(),id,mid);
        var deleted=conversations.message(b.getId(),id,mid);
        assertEquals(true,deleted.get("deleted"));assertEquals("",deleted.get("text"));assertEquals("",deleted.get("imageUrl"));
        assertEquals(1L,deleted.get("sequence"));assertEquals(0L,conversations.unread(b.getId()).get("unread"));
        assertThrows(ResponseStatusException.class,()->conversations.edit(a.getId(),id,mid,"Restore"));
    }
    @Test void privateMutationDoesNotAcceptAnotherRoomOrOrderAndPreservesImageCaption(){
        long id=(Long)conversations.direct(a.getId(),b.getId()).get("id");
        long mid=(Long)conversations.send(a.getId(),id,new SocialService.Send("caption","Original","https://i.ibb.co/photo.jpg",null)).get("id");
        var changed=conversations.edit(a.getId(),id,mid,"");assertEquals("https://i.ibb.co/photo.jpg",changed.get("imageUrl"));
        long other=(Long)conversations.direct(a.getId(),c.getId()).get("id");
        assertThrows(ResponseStatusException.class,()->conversations.edit(a.getId(),other,mid,"Wrong room"));
        assertThrows(ResponseStatusException.class,()->conversations.delete(a.getId(),other,mid));
        long orderRoom=(Long)conversations.order(a.getId(),order.getId()).get("id");
        long orderMessage=(Long)conversations.send(a.getId(),orderRoom,send("Order")).get("id");
        assertThrows(ResponseStatusException.class,()->conversations.delete(a.getId(),orderRoom,orderMessage));
        conversations.block(a.getId(),b.getId(),true);
        assertThrows(ResponseStatusException.class,()->conversations.edit(a.getId(),id,mid,"Blocked"));
    }
    @Test void privateMessageTimeWindowsAreStrictAtTheirOriginalCreationTime(){
        long now=System.currentTimeMillis();
        assertTrue(SocialConversationService.withinMessageWindow(now-3*3_600_000L+1,now,3));
        assertFalse(SocialConversationService.withinMessageWindow(now-3*3_600_000L,now,3));
        assertTrue(SocialConversationService.withinMessageWindow(now-5*3_600_000L+1,now,5));
        assertFalse(SocialConversationService.withinMessageWindow(now-5*3_600_000L,now,5));
        assertFalse(SocialConversationService.withinMessageWindow(now+1,now,3));
        assertFalse(SocialConversationService.withinMessageWindow(0,now,5));
        long id=(Long)conversations.direct(a.getId(),b.getId()).get("id");
        long mid=(Long)conversations.send(a.getId(),id,send("Original")).get("id");
        var m=em.find(SocialMessage.class,mid);m.setCreatedAt(now-4*3_600_000L);em.flush();
        var failure=assertThrows(ResponseStatusException.class,()->conversations.edit(a.getId(),id,mid,"Not allowed"));
        assertFalse(Objects.toString(failure.getReason(),"").contains("saat"));
        assertEquals("Original",conversations.message(b.getId(),id,mid).get("text"));
        conversations.delete(a.getId(),id,mid);assertEquals(true,conversations.message(b.getId(),id,mid).get("deleted"));
        long old=(Long)conversations.send(a.getId(),id,send("Too old")).get("id");
        em.find(SocialMessage.class,old).setCreatedAt(now-6*3_600_000L);em.flush();
        assertThrows(ResponseStatusException.class,()->conversations.edit(a.getId(),id,old,"Not allowed"));
        assertThrows(ResponseStatusException.class,()->conversations.delete(a.getId(),id,old));
        assertEquals(false,conversations.message(b.getId(),id,old).get("deleted"));
    }
    @Test void eventsUseTemplatesAndEnforceCapacityIncludingOwner(){
        assertThrows(ResponseStatusException.class,()->events.create(a.getId(),new SocialEventService.Create("Arbitrary text","",null,2),false));
        for(int cap:List.of(1,101))assertThrows(ResponseStatusException.class,()->events.create(a.getId(),new SocialEventService.Create("Moto görüş","",null,cap),false));
        var created=events.create(a.getId(),new SocialEventService.Create("Moto görüş","Bakı",null,2),false);long id=(Long)created.get("id");
        assertEquals(true,created.get("joined"));assertEquals(true,created.get("canManage"));assertEquals(1L,created.get("participantCount"));
        events.join(b.getId(),id);events.join(b.getId(),id);assertEquals(true,events.detail(a.getId(),id).get("full"));
        assertThrows(ResponseStatusException.class,()->events.join(c.getId(),id));
        events.leave(b.getId(),id);events.join(c.getId(),id);assertEquals(2L,events.detail(a.getId(),id).get("participantCount"));
        var unlimited=events.create(a.getId(),new SocialEventService.Create("Moto görüş","",null,null),false);
        long un=(Long)unlimited.get("id");events.join(b.getId(),un);events.join(c.getId(),un);
        assertNull(unlimited.get("maxParticipants"));assertEquals(3L,events.detail(a.getId(),un).get("participantCount"));
    }
    @Test void eventUnreadMuteOwnershipAndContactAccessAreIndependentOfChat(){
        long id=(Long)events.create(a.getId(),new SocialEventService.Create("Moto görüş","",null),false).get("id");
        assertEquals(0L,events.unread(a.getId()).get("unread"));assertEquals(1L,events.unread(b.getId()).get("unread"));
        assertTrue(((List<?>)events.list(a.getId(),null,false,false).get("items")).isEmpty());
        assertEquals(1,((List<?>)events.list(a.getId(),null,false,true).get("items")).size());
        assertFalse(events.detail(b.getId(),id).toString().contains("0501234567"));
        var data=Map.of("scope","social","event","event_created","socialEventId",""+id);
        assertTrue(delivery.allows(data,b.getId()));events.mute(b.getId(),true);assertFalse(delivery.allows(data,b.getId()));
        assertEquals(1L,events.unread(b.getId()).get("unread"));assertEquals(true,messages.me(b.getId()).get("globalMuted"));
        events.mute(b.getId(),false);events.read(b.getId(),id);assertEquals(0L,events.unread(b.getId()).get("unread"));assertFalse(delivery.allows(data,b.getId()));
        events.join(b.getId(),id);var detail=events.detail(b.getId(),id);
        var participants=(List<Map<String,Object>>)detail.get("participants");
        assertTrue(participants.stream().filter(p->p.get("id").equals(a.getId())).allMatch(p->p.containsKey("phone")));
        assertTrue(participants.stream().filter(p->p.get("id").equals(b.getId())).noneMatch(p->p.containsKey("phone")));
        events.finish(a.getId(),id,false);assertEquals(0L,events.unread(c.getId()).get("unread"));
    }
    @Test void eventShareLimitIsFiveAcrossAllOwnedEventsPerBakuDay(){
        long first=(Long)events.create(a.getId(),new SocialEventService.Create("Moto görüş","",null),false).get("id");
        long second=(Long)events.create(a.getId(),new SocialEventService.Create("Çay içirəm","",null),false).get("id");
        var ids=new HashSet<Long>();for(int i=0;i<5;i++)ids.add((Long)events.share(a.getId(),i%2==0?first:second,false).get("id"));
        assertEquals(5,ids.size());messages.deleteGlobal(a.getId(),ids.iterator().next(),false);
        assertThrows(ResponseStatusException.class,()->events.share(a.getId(),first,false));
        assertThrows(ResponseStatusException.class,()->events.share(b.getId(),first,false));
        for(Long id:ids)em.find(SocialMessage.class,id).setCreatedAt(System.currentTimeMillis()-2*86_400_000L);em.flush();
        assertNotNull(events.share(a.getId(),first,false).get("id"));
    }
    @Test void eventPushRecipientsAreDeduplicatedAndRespectMuteAndApplication(){
        for(var u:List.of(a,b,c)){
            var device=new com.codesupreme.sifarisqrupu.push.PushDevice();device.setUserId(u.getId());device.setAppCode("ELEHBER");device.setInstallationId("test-"+u.getId());device.setToken("test-token-"+u.getId());device.setPlatform("android");device.setEnabled(true);em.persist(device);
        }
        var duplicate=new com.codesupreme.sifarisqrupu.push.PushDevice();duplicate.setUserId(b.getId());duplicate.setAppCode("ELEHBER");duplicate.setInstallationId("another");duplicate.setToken("another");duplicate.setPlatform("ios");duplicate.setEnabled(true);em.persist(duplicate);em.flush();
        var recipients=em.createQuery(SocialEventSignals.RECIPIENT_QUERY,Long.class).setParameter("actor",a.getId()).getResultList();
        assertEquals(Set.of(b.getId(),c.getId()),new HashSet<>(recipients));assertEquals(2,recipients.size());
        events.mute(c.getId(),true);em.flush();
        assertEquals(List.of(b.getId()),em.createQuery(SocialEventSignals.RECIPIENT_QUERY,Long.class).setParameter("actor",a.getId()).getResultList());
    }
}
