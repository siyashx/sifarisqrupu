package com.codesupreme.sifarisqrupu.social;

import com.codesupreme.sifarisqrupu.dao.order.OrderRepository;
import com.codesupreme.sifarisqrupu.dao.user.UserRepository;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class SocialDeliveryGuard {
    private final SocialSpaceRepository spaces;private final SocialPreferenceRepository preferences;private final SocialBlockRepository blocks;private final OrderRepository orders;private final UserRepository users;private final SocialReadRepository reads;
    private final SocialMessageRepository messages;
    private final SocialEventRepository events;private final SocialEventReadRepository eventReads;
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager em;
    public SocialDeliveryGuard(SocialSpaceRepository spaces,SocialPreferenceRepository preferences,SocialBlockRepository blocks,OrderRepository orders,UserRepository users,SocialReadRepository reads,SocialMessageRepository messages,SocialEventRepository events,SocialEventReadRepository eventReads){this.spaces=spaces;this.preferences=preferences;this.blocks=blocks;this.orders=orders;this.users=users;this.reads=reads;this.messages=messages;this.events=events;this.eventReads=eventReads;}
    @Transactional(readOnly=true) public boolean allows(Map<String,String> data,Long userId){
        if(!users.findById(userId).map(u->!Boolean.TRUE.equals(u.getIsDisable())).orElse(false))return false;
        try{
            if("event_created".equals(data.get("event"))){
                var e=events.findById(Long.valueOf(data.get("socialEventId"))).orElse(null);
                if(e==null||(e.getTestViewerId()!=null&&!Objects.equals(e.getTestViewerId(),userId))||!SocialEventService.active(e)||preferences.findById(userId).map(SocialPreference::isEventsMuted).orElse(false))return false;
                if("participant_removed".equals(data.get("activity"))){
                    Long participant=Long.valueOf(data.get("participantId"));
                    return Objects.equals(participant,userId)&&!Objects.equals(e.getOwnerId(),userId)&&em.find(SocialMember.class,e.getId()+"-"+userId)==null;
                }
                if("participant_left".equals(data.get("activity"))){
                    Long actor=Long.valueOf(data.get("actorId"));
                    return Objects.equals(e.getOwnerId(),userId)&&!Objects.equals(actor,userId)&&em.find(SocialMember.class,e.getId()+"-"+actor)==null;
                }
                if("participant_joined".equals(data.get("activity"))){
                    Long actor=Long.valueOf(data.get("actorId"));
                    return !Objects.equals(actor,userId)&&em.find(SocialMember.class,e.getId()+"-"+actor)!=null&&(Objects.equals(e.getOwnerId(),userId)||em.find(SocialMember.class,e.getId()+"-"+userId)!=null);
                }
                return !Objects.equals(e.getOwnerId(),userId)&&!eventReads.existsByEventIdAndUserId(e.getId(),userId);
            }
            var s=spaces.findById(Long.valueOf(data.get("conversationId"))).orElse(null);if(s==null)return false;
            long sequence=Long.parseLong(data.getOrDefault("messageSequence","0"));if(sequence<=0)return false;
            if(data.containsKey("messageId")){
                var message=messages.findById(Long.valueOf(data.get("messageId"))).orElse(null);
                if(message==null||message.isDeleted()||!Objects.equals(message.getSpaceId(),s.getId())||message.getSequence()!=sequence)return false;
            }
            if("GLOBAL".equals(s.getKind()))return preferences.findById(userId).map(p->!p.isGlobalMuted()&&p.getGlobalReadSequence()<sequence).orElse(false);
            if("DIRECT".equals(s.getKind())&&preferences.findById(userId).map(SocialPreference::isPrivateMuted).orElse(false))return false;
            if(reads.findBySpaceIdAndUserId(s.getId(),userId).map(SocialRead::getSequence).orElse(0L)>=sequence)return false;
            if(!Objects.equals(userId,s.getUserA())&&!Objects.equals(userId,s.getUserB()))return false;
            if("DIRECT".equals(s.getKind()))return !blocks.existsByOwnerIdAndTargetId(s.getUserA(),s.getUserB())&&!blocks.existsByOwnerIdAndTargetId(s.getUserB(),s.getUserA());
            var o=orders.findById(s.getOrderId()).orElse(null);return o!=null&&!Boolean.TRUE.equals(o.getIsDisable())&&Objects.equals(o.getCustomerId(),s.getUserA())&&Objects.equals(o.getCourierId(),s.getUserB())&&Set.of("to_customer","on_the_way","arrived").contains(Objects.toString(o.getStatus(),""));
        }catch(RuntimeException e){return false;}
    }
}
