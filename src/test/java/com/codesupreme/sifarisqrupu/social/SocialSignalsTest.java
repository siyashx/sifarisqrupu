package com.codesupreme.sifarisqrupu.social;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import com.codesupreme.sifarisqrupu.push.FcmPushService;
import com.codesupreme.sifarisqrupu.dao.user.UserRepository;
import java.util.*;import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;
class SocialSignalsTest {
 @Test void slowPushQueueCannotDelayTheSavedMessageResponse()throws Exception{
  var tx=mock(PlatformTransactionManager.class);when(tx.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
  var users=mock(SocialPreferenceRepository.class);when(users.findGlobalRecipientIds()).thenReturn(List.of(2L));
  var push=mock(FcmPushService.class);var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
  when(push.enqueue(anyString(),anyCollection(),anyString(),anyString(),anyMap(),anyInt(),anyString())).thenAnswer(call->{entered.countDown();release.await(5,TimeUnit.SECONDS);return 1;});
  var service=new SocialSignals(mock(SimpMessagingTemplate.class),push,users,tx);var caller=Executors.newSingleThreadExecutor();
  try{var response=caller.submit(()->service.changed(new SocialChange(1L,7L,"GLOBAL",1L,null,null,1L)));assertTrue(entered.await(2,TimeUnit.SECONDS));assertDoesNotThrow(()->response.get(200,TimeUnit.MILLISECONDS));}
  finally{release.countDown();caller.shutdownNow();service.close();}
 }
}
