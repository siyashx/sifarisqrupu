package com.codesupreme.sifarisqrupu.social;

import com.codesupreme.sifarisqrupu.push.FcmPushService;
import org.springframework.stereotype.Component;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.slf4j.*;
import java.util.*;

@Component
public class SocialSignals {
    private static final Logger log=LoggerFactory.getLogger(SocialSignals.class);
    private final java.util.concurrent.ExecutorService notifications=new java.util.concurrent.ThreadPoolExecutor(1,2,60,java.util.concurrent.TimeUnit.SECONDS,new java.util.concurrent.ArrayBlockingQueue<>(256),task->{var thread=new Thread(task,"social-notifications");thread.setDaemon(true);return thread;},new java.util.concurrent.ThreadPoolExecutor.AbortPolicy());
    @jakarta.annotation.PreDestroy public void close(){notifications.shutdownNow();}
    private final SimpMessagingTemplate socket;private final FcmPushService push;private final SocialPreferenceRepository preferences;private final TransactionTemplate transaction;
    public SocialSignals(SimpMessagingTemplate socket,FcmPushService push,SocialPreferenceRepository preferences,PlatformTransactionManager manager){this.socket=socket;this.push=push;this.preferences=preferences;transaction=new TransactionTemplate(manager);transaction.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);}
    @TransactionalEventListener
    public void changed(SocialChange event){
        var payload=new LinkedHashMap<String,Object>();payload.put("conversationId",event.spaceId());payload.put("messageId",event.messageId());payload.put("kind",event.kind());
        try{
            if(Set.of("GLOBAL","EVENT").contains(event.kind()))socket.convertAndSend("/topic/social-global",payload);
            else {socket.convertAndSendToUser("social:"+event.actor(),"/queue/social",payload);if(event.recipient()!=null)socket.convertAndSendToUser("social:"+event.recipient(),"/queue/social",payload);}
        }catch(RuntimeException e){log.warn("Social realtime invalidation failed for space {}",event.spaceId());}
        if(event.sequence()==null||event.messageId()==null||Set.of("READ","EVENT").contains(event.kind()))return;
        try{notifications.execute(()->queue(event));}catch(java.util.concurrent.RejectedExecutionException e){log.warn("Social notification queue busy for message {}",event.messageId());}
    }
    private void queue(SocialChange event){
        try{transaction.executeWithoutResult(status->{
            List<Long> recipients="GLOBAL".equals(event.kind())?preferences.findGlobalRecipientIds().stream().filter(id->!id.equals(event.actor())).toList():event.recipient()==null?List.of():List.of(event.recipient());
            var data=new LinkedHashMap<String,Object>();data.put("scope","social");data.put("channel","social");data.put("event",event.kind().toLowerCase(Locale.ROOT));data.put("conversationId",event.spaceId());data.put("messageSequence",event.sequence());if(event.orderId()!=null)data.put("orderId",event.orderId());
            data.put("route","GLOBAL".equals(event.kind())?"/moto-taksi-chat":"/social/conversations/"+event.spaceId());
            push.enqueue("ELEHBER",recipients,"GLOBAL".equals(event.kind())?"Moto Taksi çat":"Yeni mesaj","GLOBAL".equals(event.kind())?"Çatda yeni paylaşım var.":"Yeni şəxsi mesajınız var.",data,3600,"social-message-"+event.messageId());
        });}catch(RuntimeException e){log.warn("Social push could not be queued for message {}",event.messageId());}
    }
}
