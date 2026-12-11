package com.codesupreme.sifarisqrupu.social;
import com.codesupreme.sifarisqrupu.push.PushAuth;
import com.codesupreme.sifarisqrupu.model.user.User;
import com.codesupreme.sifarisqrupu.push.PushDevice;
import com.codesupreme.sifarisqrupu.push.PushDeliveryPolicy;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.*;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.simp.stomp.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;
class SocialSocketAuthTest {
    Message<byte[]> message(StompCommand command,String destination){var h=StompHeaderAccessor.create(command);if(destination!=null)h.setDestination(destination);h.setLeaveMutable(true);return MessageBuilder.createMessage(new byte[0],h.getMessageHeaders());}
    @Test void anonymousPrivateSubscriptionsAndForgedUserPathsAreDeniedButLegacyOrdersStillWork(){
        var guard=new SocialSocketAuth(mock(PushAuth.class));
        assertThrows(MessageDeliveryException.class,()->guard.preSend(message(StompCommand.SUBSCRIBE,"/user/queue/social"),null));
        assertThrows(MessageDeliveryException.class,()->guard.preSend(message(StompCommand.SUBSCRIBE,"/user/42/queue/social"),null));
        assertThrows(MessageDeliveryException.class,()->guard.preSend(message(StompCommand.SUBSCRIBE,"/queue/social-user42"),null));
        assertThrows(MessageDeliveryException.class,()->guard.preSend(message(StompCommand.SEND,"/topic/social-global"),null));
        assertNotNull(guard.preSend(message(StompCommand.SUBSCRIBE,"/topic/sifarisqrupu"),null));
    }
    @Test void authenticatedIdentityComesFromServerAndOwnQueueIsAllowed(){
        var auth=mock(PushAuth.class);var user=User.builder().id(17L).build();when(auth.requireUser("Basic checked")).thenReturn(user);
        var guard=new SocialSocketAuth(auth);var connect=message(StompCommand.CONNECT,null);var h=StompHeaderAccessor.getAccessor(connect,StompHeaderAccessor.class);h.setNativeHeader("Authorization","Basic checked");
        guard.preSend(connect,null);assertEquals("social:17",h.getUser().getName());
        var subscribe=message(StompCommand.SUBSCRIBE,"/user/queue/social");StompHeaderAccessor.getAccessor(subscribe,StompHeaderAccessor.class).setUser(h.getUser());assertNotNull(guard.preSend(subscribe,null));
    }
    @Test void globalAndDirectSocialPushNeverReachZakazRegardlessOfRole(){
        var device=new PushDevice();device.setAppCode("ZAKAZ");device.setActiveRole("courier");assertFalse(PushDeliveryPolicy.allowsDevice(Map.of("scope","social","event","global"),device));
        device.setActiveRole("customer");assertFalse(PushDeliveryPolicy.allowsDevice(Map.of("scope","social","event","direct"),device));
        device.setAppCode("ELEHBER");assertTrue(PushDeliveryPolicy.allowsDevice(Map.of("scope","social","event","direct"),device));
    }
}
