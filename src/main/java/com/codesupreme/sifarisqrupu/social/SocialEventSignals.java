package com.codesupreme.sifarisqrupu.social;
import com.codesupreme.sifarisqrupu.push.FcmPushService;
import jakarta.persistence.*;
import org.springframework.stereotype.Component;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.slf4j.*;
import java.util.*;
import java.util.concurrent.*;

@Component public class SocialEventSignals {
 static final String RECIPIENT_QUERY="select distinct d.userId from PushDevice d where d.appCode='ELEHBER' and d.enabled=true and d.userId<>:actor and not exists(select p.userId from SocialPreference p where p.userId=d.userId and p.eventsMuted=true)";
 static final String JOIN_RECIPIENT_QUERY="select distinct m.userId from SocialMember m where m.eventId=:event and m.userId<>:actor and not exists(select p.userId from SocialPreference p where p.userId=m.userId and p.eventsMuted=true)";
 private static final Logger log=LoggerFactory.getLogger(SocialEventSignals.class);
 private final SimpMessagingTemplate socket;private final SocialEventRepository events;private final FcmPushService push;private final TransactionTemplate transaction;
 @PersistenceContext private EntityManager em;
 private final ExecutorService worker;
 @org.springframework.beans.factory.annotation.Autowired
 public SocialEventSignals(SimpMessagingTemplate socket,SocialEventRepository events,FcmPushService push,PlatformTransactionManager manager){
  this(socket,events,push,manager,new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(128),task->{var t=new Thread(task,"social-event-push");t.setDaemon(true);return t;},new ThreadPoolExecutor.AbortPolicy()));
 }
 SocialEventSignals(SimpMessagingTemplate socket,SocialEventRepository events,FcmPushService push,PlatformTransactionManager manager,ExecutorService worker){this.socket=socket;this.events=events;this.push=push;this.worker=worker;transaction=new TransactionTemplate(manager);transaction.setPropagationBehavior(org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW);}
 @jakarta.annotation.PreDestroy public void close(){worker.shutdownNow();}
 @TransactionalEventListener public void changed(SocialEventChange change){
  var data=Map.<String,Object>of("eventId",change.eventId(),"kind",change.read()?"EVENT_READ":change.created()?"EVENT_CREATED":"EVENT_CHANGED");
  try{if(change.read())socket.convertAndSendToUser("social:"+change.actor(),"/queue/social",data);else {var event=events.findById(change.eventId()).orElse(null);if(event!=null&&event.getTestViewerId()!=null)socket.convertAndSendToUser("social:"+event.getTestViewerId(),"/queue/social",data);else socket.convertAndSend("/topic/social-events",data);}}catch(RuntimeException e){log.warn("Event realtime invalidation failed for {}",change.eventId());}
  if(!change.created())return;
  try{worker.execute(()->{
   try{transaction.executeWithoutResult(status->{
    var e=events.findById(change.eventId()).orElse(null);if(e==null||!SocialEventService.active(e))return;
    var recipients=e.getTestViewerId()!=null?List.of(e.getTestViewerId()):em.createQuery(RECIPIENT_QUERY,Long.class).setParameter("actor",change.actor()).getResultList();
    push.enqueue("ELEHBER",recipients,"Yeni tədbir",e.getTitle(),Map.of("scope","social","channel","social_events","event","event_created","socialEventId",e.getId(),"route","/social/events/"+e.getId()),3600,"social-event-created-"+e.getId());
   });}catch(RuntimeException e){log.warn("Event push queue failed for {} ({})",change.eventId(),e.getClass().getSimpleName());}
  });}catch(RejectedExecutionException e){log.warn("Event push queue full for {}",change.eventId());}
 }
 @TransactionalEventListener public void joined(SocialEventJoined change){
  try{worker.execute(()->{
   try{transaction.executeWithoutResult(status->{
    var e=events.findById(change.eventId()).orElse(null);if(e==null||!SocialEventService.active(e))return;
    var membership=em.find(SocialMember.class,e.getId()+"-"+change.actor());if(membership==null)return;
    var actor=em.find(com.codesupreme.sifarisqrupu.model.user.User.class,change.actor());if(actor==null)return;
    var recipients=em.createQuery(JOIN_RECIPIENT_QUERY,Long.class).setParameter("event",e.getId()).setParameter("actor",change.actor()).getResultList();
    if(e.getTestViewerId()!=null)recipients=recipients.stream().filter(e.getTestViewerId()::equals).toList();
    String name=SocialSignals.preview(Objects.toString(actor.getName(),"İstifadəçi"),60);if(name.isBlank())name="İstifadəçi";
    // event_created is the installed clients' event-notification category;
    // activity distinguishes membership updates without changing native routing/sound.
    var data=Map.<String,Object>of("scope","social","channel","social_events","event","event_created","activity","participant_joined","socialEventId",e.getId(),"actorId",change.actor(),"route","/social/events/"+e.getId());
    push.enqueue("ELEHBER",recipients,"Tədbirə yeni iştirakçı",SocialSignals.preview(name+" · "+e.getTitle()+" tədbirinə qoşuldu.",180),data,3600,change.notificationId());
   });}catch(RuntimeException e){log.warn("Event join push queue failed for {} ({})",change.eventId(),e.getClass().getSimpleName());}
  });}catch(RejectedExecutionException e){log.warn("Event push queue full for {}",change.eventId());}
 }

 @TransactionalEventListener public void left(SocialEventLeft change){
  try{worker.execute(()->{
   try{transaction.executeWithoutResult(status->{
    var e=events.findById(change.eventId()).orElse(null);if(e==null||!SocialEventService.active(e)||Objects.equals(e.getOwnerId(),change.actor()))return;
    if(e.getTestViewerId()!=null&&!Objects.equals(e.getTestViewerId(),e.getOwnerId()))return;
    if(em.find(SocialMember.class,e.getId()+"-"+change.actor())!=null)return;
    var preference=em.find(SocialPreference.class,e.getOwnerId());if(preference!=null&&preference.isEventsMuted())return;
    String name=SocialSignals.preview(Objects.toString(change.actorName(),"İstifadəçi"),60);if(name.isBlank())name="İstifadəçi";
    var data=Map.<String,Object>of("scope","social","channel","social_events","event","event_created","activity","participant_left","socialEventId",e.getId(),"actorId",change.actor(),"route","/social/events/"+e.getId());
    push.enqueue("ELEHBER",List.of(e.getOwnerId()),"İştirakçı tədbirdən ayrıldı",SocialSignals.preview(name+" · "+e.getTitle()+" tədbirindən ayrıldı.",180),data,3600,change.notificationId());
   });}catch(RuntimeException e){log.warn("Event leave push queue failed for {} ({})",change.eventId(),e.getClass().getSimpleName());}
  });}catch(RejectedExecutionException e){log.warn("Event push queue full for {}",change.eventId());}
 }

 @TransactionalEventListener public void removed(SocialEventRemoved change){
  try{worker.execute(()->{
   try{transaction.executeWithoutResult(status->{
    var e=events.findById(change.eventId()).orElse(null);if(e==null||!SocialEventService.active(e)||Objects.equals(e.getOwnerId(),change.participant()))return;
    if(e.getTestViewerId()!=null&&!Objects.equals(e.getTestViewerId(),change.participant()))return;
    if(em.find(SocialMember.class,e.getId()+"-"+change.participant())!=null)return;
    var preference=em.find(SocialPreference.class,change.participant());if(preference!=null&&preference.isEventsMuted())return;
    var data=Map.<String,Object>of("scope","social","channel","social_events","event","event_created","activity","participant_removed","socialEventId",e.getId(),"participantId",change.participant(),"route","/social/events/"+e.getId());
    push.enqueue("ELEHBER",List.of(change.participant()),"Tədbirdən çıxarıldınız",SocialSignals.preview(e.getTitle()+" tədbirindən təşkilatçı tərəfindən çıxarıldınız.",180),data,3600,change.notificationId());
   });}catch(RuntimeException e){log.warn("Event removal push queue failed for {} ({})",change.eventId(),e.getClass().getSimpleName());}
  });}catch(RejectedExecutionException e){log.warn("Event push queue full for {}",change.eventId());}
 }

}
