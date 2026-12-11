package com.codesupreme.sifarisqrupu.social;

import com.codesupreme.sifarisqrupu.push.PushAuth;
import org.springframework.stereotype.Component;
import org.springframework.messaging.*;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;

/** Only REST mutates social data. Private broker subscriptions require a server identity. */
@Component
public class SocialSocketAuth implements ChannelInterceptor {
    private final PushAuth auth;
    public SocialSocketAuth(PushAuth auth){this.auth=auth;}
    @Override public Message<?> preSend(Message<?> message,MessageChannel channel){
        var h=MessageHeaderAccessor.getAccessor(message,StompHeaderAccessor.class);if(h==null)return message;
        var command=h.getCommand();String destination=h.getDestination()==null?"":h.getDestination();
        if(command==StompCommand.CONNECT){String key=h.getFirstNativeHeader("Authorization");if(key!=null){var user=auth.requireUser(key);h.setUser(()->"social:"+user.getId());}}
        if(command==StompCommand.SUBSCRIBE&&(destination.startsWith("/user")||destination.startsWith("/queue"))){
            if(!destination.equals("/user/queue/social")||h.getUser()==null||!h.getUser().getName().matches("social:[1-9][0-9]*"))throw new MessageDeliveryException("Private subscription denied");
        }
        if(command==StompCommand.SEND&&(destination.startsWith("/user")||destination.startsWith("/queue")||destination.contains("social")))throw new MessageDeliveryException("Social writes require authenticated REST");
        return message;
    }
}
