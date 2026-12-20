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

}
