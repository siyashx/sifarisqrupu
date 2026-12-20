package com.codesupreme.sifarisqrupu.social;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import com.codesupreme.sifarisqrupu.push.FcmPushService;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
class SocialEventTestSignalsTest {
 static class DirectWorker extends java.util.concurrent.AbstractExecutorService {
  boolean stopped;
  public void shutdown(){stopped=true;}
  public List<Runnable> shutdownNow(){stopped=true;return List.of();}
  public boolean isShutdown(){return stopped;}
  public boolean isTerminated(){return stopped;}
  public boolean awaitTermination(long timeout,java.util.concurrent.TimeUnit unit){return stopped;}
  public void execute(Runnable task){if(stopped)throw new java.util.concurrent.RejectedExecutionException();task.run();}
 }

 @Test void scopedCreationUsesOnlyViewerSocketAndPushRecipient(){
  var socket=mock(SimpMessagingTemplate.class);var repo=mock(SocialEventRepository.class);var push=mock(FcmPushService.class);var tx=mock(PlatformTransactionManager.class);
  when(tx.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
  var event=new SocialEvent();event.setId(9L);event.setOwnerId(77L);event.setTestViewerId(1L);event.setStatus("ACTIVE");event.setEndsAt(System.currentTimeMillis()+60000);event.setTitle("[SINAQ] Moto görüş");when(repo.findById(9L)).thenReturn(Optional.of(event));
  org.junit.jupiter.api.Assertions.assertTrue(SocialEventService.active(event));
  var signals=new SocialEventSignals(socket,repo,push,tx,new DirectWorker());
  try {
   signals.changed(new SocialEventChange(9L,77L,true,false));
   verify(socket).convertAndSendToUser(eq("social:1"),eq("/queue/social"),anyMap());verify(socket,never()).convertAndSend(eq("/topic/social-events"),anyMap());
   verify(push).enqueue(eq("ELEHBER"),eq(List.of(1L)),eq("Yeni tədbir"),eq(event.getTitle()),anyMap(),eq(3600),eq("social-event-created-9"));
  } finally { signals.close(); }
 }
 @Test void joinsQueueNamedNotificationOnExistingEventChannel() throws Exception {
  var socket=mock(SimpMessagingTemplate.class);var repo=mock(SocialEventRepository.class);var push=mock(FcmPushService.class);var tx=mock(PlatformTransactionManager.class);when(tx.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
  var event=new SocialEvent();event.setId(9L);event.setOwnerId(1L);event.setStatus("ACTIVE");event.setEndsAt(System.currentTimeMillis()+60000);event.setTitle("Moto görüş");org.junit.jupiter.api.Assertions.assertTrue(SocialEventService.active(event));when(repo.findById(9L)).thenReturn(Optional.of(event));
  var em=mock(jakarta.persistence.EntityManager.class);var query=mock(jakarta.persistence.TypedQuery.class);
  when(em.find(SocialMember.class,"9-3")).thenReturn(new SocialMember());when(em.find(com.codesupreme.sifarisqrupu.model.user.User.class,3L)).thenReturn(com.codesupreme.sifarisqrupu.model.user.User.builder().id(3L).name("Code Supreme").build());
  when(em.createQuery(SocialEventSignals.JOIN_RECIPIENT_QUERY,Long.class)).thenReturn(query);when(query.setParameter(anyString(),any())).thenReturn(query);when(query.getResultList()).thenReturn(List.of(1L,2L));
  var signals=new SocialEventSignals(socket,repo,push,tx,new DirectWorker());org.springframework.test.util.ReflectionTestUtils.setField(signals,"em",em);
  try {
   signals.joined(new SocialEventJoined(9L,3L,"join-test"));
   var data=org.mockito.ArgumentCaptor.forClass(Map.class);
   verify(push).enqueue(eq("ELEHBER"),eq(List.of(1L,2L)),eq("Tədbirə yeni iştirakçı"),eq("Code Supreme · Moto görüş tədbirinə qoşuldu."),data.capture(),eq(3600),eq("join-test"));
   org.junit.jupiter.api.Assertions.assertEquals("participant_joined",data.getValue().get("activity"));org.junit.jupiter.api.Assertions.assertEquals("/social/events/9",data.getValue().get("route"));org.junit.jupiter.api.Assertions.assertEquals("event_created",data.getValue().get("event"));
   event.setTestViewerId(1L);signals.joined(new SocialEventJoined(9L,3L,"join-scoped-test"));
   verify(push).enqueue(eq("ELEHBER"),eq(List.of(1L)),anyString(),anyString(),anyMap(),eq(3600),eq("join-scoped-test"));
  }finally{signals.close();}
 }

 @Test void voluntaryLeaveQueuesOnlyOwnerWithNameAndEventRoute(){
  var repo=mock(SocialEventRepository.class);var push=mock(FcmPushService.class);var tx=mock(PlatformTransactionManager.class);when(tx.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
  var event=new SocialEvent();event.setId(9L);event.setOwnerId(1L);event.setStatus("ACTIVE");event.setEndsAt(System.currentTimeMillis()+60000);event.setTitle("Moto görüş");when(repo.findById(9L)).thenReturn(Optional.of(event));
  var em=mock(jakarta.persistence.EntityManager.class);var signals=new SocialEventSignals(mock(SimpMessagingTemplate.class),repo,push,tx,new DirectWorker());org.springframework.test.util.ReflectionTestUtils.setField(signals,"em",em);
  try{
   signals.left(new SocialEventLeft(9L,2L,"Code Supreme","leave-test"));var data=org.mockito.ArgumentCaptor.forClass(Map.class);
   verify(push).enqueue(eq("ELEHBER"),eq(List.of(1L)),eq("İştirakçı tədbirdən ayrıldı"),eq("Code Supreme · Moto görüş tədbirindən ayrıldı."),data.capture(),eq(3600),eq("leave-test"));
   org.junit.jupiter.api.Assertions.assertEquals("participant_left",data.getValue().get("activity"));org.junit.jupiter.api.Assertions.assertEquals("/social/events/9",data.getValue().get("route"));
   var pref=new SocialPreference();pref.setEventsMuted(true);when(em.find(SocialPreference.class,1L)).thenReturn(pref);signals.left(new SocialEventLeft(9L,2L,"Code Supreme","muted"));
   when(em.find(SocialPreference.class,1L)).thenReturn(null);when(em.find(SocialMember.class,"9-2")).thenReturn(new SocialMember());signals.left(new SocialEventLeft(9L,2L,"Code Supreme","rejoined"));
   verifyNoMoreInteractions(push);
  }finally{signals.close();}
 }
 @Test void repeatedLeaveAndCreatorRemovalDoNotEmitExtraVoluntaryLeaveEvents(){
  var social=mock(SocialService.class);var repo=mock(SocialEventRepository.class);var members=mock(SocialMemberRepository.class);var publisher=mock(org.springframework.context.ApplicationEventPublisher.class);
  when(social.events()).thenReturn(publisher);var space=new SocialSpace();space.setId(99L);when(social.globalSpace()).thenReturn(space);
  when(social.user(2L)).thenReturn(com.codesupreme.sifarisqrupu.model.user.User.builder().id(2L).name("Code Supreme").build());when(social.user(1L)).thenReturn(com.codesupreme.sifarisqrupu.model.user.User.builder().id(1L).build());
  var event=new SocialEvent();event.setId(9L);event.setOwnerId(1L);event.setStatus("ACTIVE");event.setEndsAt(System.currentTimeMillis()+60000);when(repo.lock(9L)).thenReturn(Optional.of(event));when(members.existsById("9-2")).thenReturn(true,false);
  var service=spy(new SocialEventService(social,repo,members,mock(SocialTemplateRepository.class),mock(SocialEventReadRepository.class)));doReturn(Map.of()).when(service).detail(anyLong(),anyLong());
  service.leave(2L,9L);service.leave(2L,9L);
  when(members.existsById("9-2")).thenReturn(true);service.removeParticipant(1L,9L,2L);
  var data=org.mockito.ArgumentCaptor.forClass(SocialEventLeft.class);verify(publisher,times(1)).publishEvent(data.capture());org.junit.jupiter.api.Assertions.assertEquals("Code Supreme",data.getValue().actorName());
  when(members.existsById("9-2")).thenReturn(false);service.removeParticipant(1L,9L,2L);
  var removed=org.mockito.ArgumentCaptor.forClass(SocialEventRemoved.class);verify(publisher,times(1)).publishEvent(removed.capture());org.junit.jupiter.api.Assertions.assertEquals(2L,removed.getValue().participant());
 }

 @Test void removalNotificationContainsEventNameAndOnlyRemovedRecipient(){
  var repo=mock(SocialEventRepository.class);var push=mock(FcmPushService.class);var tx=mock(PlatformTransactionManager.class);when(tx.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
  var event=new SocialEvent();event.setId(9L);event.setOwnerId(1L);event.setStatus("ACTIVE");event.setEndsAt(System.currentTimeMillis()+60000);event.setTitle("Moto görüş");when(repo.findById(9L)).thenReturn(Optional.of(event));
  var em=mock(jakarta.persistence.EntityManager.class);var signals=new SocialEventSignals(mock(SimpMessagingTemplate.class),repo,push,tx,new DirectWorker());org.springframework.test.util.ReflectionTestUtils.setField(signals,"em",em);
  try {
   signals.removed(new SocialEventRemoved(9L,2L,"removed-test"));var data=org.mockito.ArgumentCaptor.forClass(Map.class);
   verify(push).enqueue(eq("ELEHBER"),eq(List.of(2L)),eq("Tədbirdən çıxarıldınız"),eq("Moto görüş tədbirindən təşkilatçı tərəfindən çıxarıldınız."),data.capture(),eq(3600),eq("removed-test"));org.junit.jupiter.api.Assertions.assertEquals("participant_removed",data.getValue().get("activity"));org.junit.jupiter.api.Assertions.assertEquals("/social/events/9",data.getValue().get("route"));
   var pref=new SocialPreference();pref.setEventsMuted(true);when(em.find(SocialPreference.class,2L)).thenReturn(pref);signals.removed(new SocialEventRemoved(9L,2L,"muted"));
   when(em.find(SocialPreference.class,2L)).thenReturn(null);when(em.find(SocialMember.class,"9-2")).thenReturn(new SocialMember());signals.removed(new SocialEventRemoved(9L,2L,"rejoined"));verifyNoMoreInteractions(push);
  }finally{signals.close();}
 }

}
