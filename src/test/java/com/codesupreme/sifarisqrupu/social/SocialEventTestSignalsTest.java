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
 @Test void scopedCreationUsesOnlyViewerSocketAndPushRecipient(){
  var socket=mock(SimpMessagingTemplate.class);var repo=mock(SocialEventRepository.class);var push=mock(FcmPushService.class);var tx=mock(PlatformTransactionManager.class);
  when(tx.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
  var event=new SocialEvent();event.setId(9L);event.setOwnerId(77L);event.setTestViewerId(1L);event.setStatus("ACTIVE");event.setEndsAt(System.currentTimeMillis()+60000);event.setTitle("[SINAQ] Moto görüş");when(repo.findById(9L)).thenReturn(Optional.of(event));
  org.junit.jupiter.api.Assertions.assertTrue(SocialEventService.active(event));
  var signals=new SocialEventSignals(socket,repo,push,tx);
  try {
   signals.changed(new SocialEventChange(9L,77L,true,false));
   verify(socket).convertAndSendToUser(eq("social:1"),eq("/queue/social"),anyMap());verify(socket,never()).convertAndSend(eq("/topic/social-events"),anyMap());
   verify(push,timeout(10000)).enqueue(eq("ELEHBER"),eq(List.of(1L)),eq("Yeni tədbir"),eq(event.getTitle()),anyMap(),eq(3600),eq("social-event-created-9"));
  } finally { signals.close(); }
 }
}
