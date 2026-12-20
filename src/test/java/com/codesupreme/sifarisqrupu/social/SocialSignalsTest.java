package com.codesupreme.sifarisqrupu.social;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
  var messages=mock(SocialMessageRepository.class);var message=message();when(messages.findById(7L)).thenReturn(Optional.of(message));
  var service=new SocialSignals(mock(SimpMessagingTemplate.class),push,users,tx,messages,mock(UserRepository.class));var caller=Executors.newSingleThreadExecutor();
  try{var response=caller.submit(()->service.changed(new SocialChange(1L,7L,"GLOBAL",1L,null,null,1L)));assertTrue(entered.await(2,TimeUnit.SECONDS));assertDoesNotThrow(()->response.get(200,TimeUnit.MILLISECONDS));}
  finally{release.countDown();caller.shutdownNow();service.close();}
 }
 static SocialMessage message(){var m=new SocialMessage();m.setId(7L);m.setSpaceId(1L);m.setSenderId(1L);m.setText("Salam,\nnecəsiz?");m.setSequence(1L);return m;}
 @ParameterizedTest @ValueSource(strings={"GLOBAL","DIRECT","ORDER"})
 void previewsContainSenderAndTextAndKeepSocialRouting(String kind)throws Exception{
  var tx=mock(PlatformTransactionManager.class);when(tx.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
  var preferences=mock(SocialPreferenceRepository.class);when(preferences.findGlobalRecipientIds()).thenReturn(List.of(1L,2L));
  when(preferences.findById(anyLong())).thenReturn(Optional.empty());
  var messages=mock(SocialMessageRepository.class);when(messages.findById(7L)).thenReturn(Optional.of(message()));when(messages.lockForOrderNotification(7L)).thenReturn(Optional.of(message()));
  var users=mock(UserRepository.class);when(users.findById(1L)).thenReturn(Optional.of(com.codesupreme.sifarisqrupu.model.user.User.builder().id(1L).name("Code Supreme").build()));
  var push=mock(FcmPushService.class);
  var queued=new CountDownLatch(1);
  when(push.enqueue(anyString(),anyCollection(),anyString(),anyString(),anyMap(),anyInt(),anyString())).thenAnswer(call->{queued.countDown();return 1;});
  var service=new SocialSignals(mock(SimpMessagingTemplate.class),push,preferences,tx,messages,users);
  try{
   service.changed(new SocialChange(1L,7L,kind,1L,"GLOBAL".equals(kind)?null:2L,"ORDER".equals(kind)?9L:null,1L));
   assertTrue(queued.await(2,TimeUnit.SECONDS),"Social push was not queued");
   var data=org.mockito.ArgumentCaptor.forClass(Map.class);
   verify(push).enqueue(eq("ELEHBER"),eq(List.of(2L)),eq("GLOBAL".equals(kind)?"Moto Taksi Çat":"ORDER".equals(kind)?"Sifariş #9 · Code Supreme":"Code Supreme"),eq("GLOBAL".equals(kind)?"Code Supreme: Salam, necəsiz?":"Salam, necəsiz?"),data.capture(),eq(3600),eq("ORDER".equals(kind)?"order-chat-7":"social-message-7"));
   assertEquals("social",data.getValue().get("scope"));assertEquals("social",data.getValue().get("channel"));
   assertEquals("Code Supreme",data.getValue().get("senderName"));assertEquals("Salam, necəsiz?",data.getValue().get("messageText"));
   assertEquals("GLOBAL".equals(kind)?"/moto-taksi-chat":"/social/conversations/1",data.getValue().get("route"));
  }finally{service.close();}
 }
 @Test void previewIsBoundedWithoutSplittingEmoji(){
  String value="😀".repeat(200);String clipped=SocialSignals.preview(value,180);
  assertEquals("😀".repeat(180)+"…",clipped);assertEquals("Salam necəsiz?",SocialSignals.preview(" Salam\n necəsiz? ",180));
 }
}
