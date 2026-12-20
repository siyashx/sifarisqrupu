package com.codesupreme.sifarisqrupu.social;

import com.codesupreme.sifarisqrupu.dao.order.OrderRepository;
import com.codesupreme.sifarisqrupu.model.order.Order;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static com.codesupreme.sifarisqrupu.social.SocialService.error;

@Service @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public class SocialConversationService {
    @PersistenceContext private EntityManager em;
    private final SocialService social;private final OrderRepository orders;private final SocialReadRepository reads;private final SocialBlockRepository blocks;
    public SocialConversationService(SocialService social,OrderRepository orders,SocialReadRepository reads,SocialBlockRepository blocks){this.social=social;this.orders=orders;this.reads=reads;this.blocks=blocks;}
    @Transactional(readOnly=true)
    public Map<String,Object> people(Long actor,String query,Long after,int requested){
        return people(actor,query,after,null,requested);
    }
    @Transactional(readOnly=true)
    public Map<String,Object> people(Long actor,String query,Long after,String afterName,int requested){
        social.user(actor);String q=Objects.toString(query,"").trim();
        if(q.length()>80||after!=null&&after<0||afterName!=null&&afterName.length()>255)throw error(HttpStatus.BAD_REQUEST,"Axtarış düzgün deyil.");
        int limit=Math.max(1,Math.min(60,requested));
        String pattern=q.replace("!","!!").replace("%","!%").replace("_","!_")+"%";
        // Older app versions send only afterId; resolve their alphabetical cursor too.
        String cursorName=afterName==null&&after!=null&&after>0?social.users().findById(after).map(u->Objects.toString(u.getName(),"")).orElse(""):Objects.toString(afterName,"");
        var rows=social.spaces().socialPeople(actor,after==null?0L:after,cursorName,pattern,PageRequest.of(0,limit+1));
        boolean more=rows.size()>limit;var page=rows.subList(0,Math.min(limit,rows.size()));
        var out=new LinkedHashMap<String,Object>();out.put("items",page.stream().map(social.views()::directoryProfile).toList());
        out.put("hasMore",more);out.put("nextAfterId",page.isEmpty()?null:page.get(page.size()-1).getId());
        out.put("nextAfterName",page.isEmpty()?null:Objects.toString(page.get(page.size()-1).getName(),""));return out;
    }
    @Transactional(readOnly=true)
    public String avatarSource(Long actor,Long target){
        social.user(actor);var user=social.user(target);
        if(blocks.existsByOwnerIdAndTargetId(actor,target)||blocks.existsByOwnerIdAndTargetId(target,actor))throw error(HttpStatus.NOT_FOUND,"İstifadəçi tapılmadı.");
        return Objects.toString(social.views().profile(user).get("photo"),"");
    }
    @Transactional(readOnly=true)
    public Map<String,Object> unread(Long actor){
        social.user(actor);
        return Map.of("privateMuted",social.privateMuted(actor),"unread",em.createQuery("select count(m) from SocialMessage m where m.deleted=false and m.senderId<>:actor and m.sequence>coalesce((select r.sequence from SocialRead r where r.spaceId=m.spaceId and r.userId=:actor),0) and m.spaceId in (select s.id from SocialSpace s where (s.userA=:actor or s.userB=:actor) and s.kind='DIRECT')",Long.class).setParameter("actor",actor).getSingleResult());
    }
    public Map<String,Object> direct(Long actor,Long other){social.user(actor);social.user(other);if(actor.equals(other))throw error(HttpStatus.BAD_REQUEST,"Özünüzə mesaj yaza bilməzsiniz.");social.lockUser(Math.min(actor,other));String key="D-"+Math.min(actor,other)+"-"+Math.max(actor,other);var s=social.spaces().findBySpaceKey(key).orElseGet(()->create(key,"DIRECT",actor,other,null));return describe(actor,s);}
    public Map<String,Object> order(Long actor,Long orderId){social.user(actor);var o=orders.findByIdForUpdate(orderId).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Sifariş tapılmadı."));if(o.getCourierId()==null||o.getCustomerId()==null||!Objects.equals(actor,o.getCustomerId())&&!Objects.equals(actor,o.getCourierId()))throw error(HttpStatus.FORBIDDEN,"Sifarişin iştirakçısı deyilsiniz.");if(!active(o))throw error(HttpStatus.GONE,"Sifariş çatı bağlanıb.");
        String key="O-"+orderId+"-"+o.getCourierId();var s=social.spaces().findBySpaceKey(key).orElseGet(()->create(key,"ORDER",o.getCustomerId(),o.getCourierId(),o));return describe(actor,s);}
    @Transactional(readOnly=true)
    public Map<String,Object> orderState(Long actor,Long orderId) {
        social.user(actor);
        var o=orders.findById(orderId).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Sifariş tapılmadı."));
        if(!Objects.equals(actor,o.getCustomerId())&&!Objects.equals(actor,o.getCourierId()))
            throw error(HttpStatus.FORBIDDEN,"Sifarişin iştirakçısı deyilsiniz.");
        if(!active(o)||o.getCourierId()==null)return Map.of("unread",0,"closed",true);
        var room=social.spaces().findBySpaceKey("O-"+orderId+"-"+o.getCourierId()).orElse(null);
        if(room==null)return Map.of("unread",0,"closed",false);
        var sequence=reads.findBySpaceIdAndUserId(room.getId(),actor).map(SocialRead::getSequence).orElse(0L);
        return Map.of("unread",social.messages().countBySpaceIdAndSequenceGreaterThanAndSenderIdNot(room.getId(),sequence,actor),
                "conversationId",room.getId(),"closed",false);
    }
    private SocialSpace create(String key,String kind,Long a,Long b,Order order){var s=new SocialSpace();s.setSpaceKey(key);s.setKind(kind);s.setUserA(a);s.setUserB(b);s.setUpdatedAt(System.currentTimeMillis());if(order!=null){s.setOrderId(order.getId());s.setCourierId(order.getCourierId());}return social.spaces().saveAndFlush(s);}
    SocialSpace require(Long actor,Long id,boolean writing){social.user(actor);var s=social.spaces().findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Söhbət tapılmadı."));if("GLOBAL".equals(s.getKind())||!Objects.equals(s.getUserA(),actor)&&!Objects.equals(s.getUserB(),actor))throw error(HttpStatus.FORBIDDEN,"Bu söhbətə girişiniz yoxdur.");if("ORDER".equals(s.getKind())){
        var o=orders.findById(s.getOrderId()).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Sifariş tapılmadı."));
        if(!active(o)||!Objects.equals(o.getCustomerId(),s.getUserA())||!Objects.equals(o.getCourierId(),s.getUserB()))throw error(HttpStatus.FORBIDDEN,"Bu sifarişə girişiniz yoxdur.");
    }if(writing){social.writable(actor);if(readOnly(s))throw error(HttpStatus.CONFLICT,"Bu söhbət yalnız oxumaq üçündür.");}return s;}
    boolean blocked(SocialSpace s){return "DIRECT".equals(s.getKind())&&(blocks.existsByOwnerIdAndTargetId(s.getUserA(),s.getUserB())||blocks.existsByOwnerIdAndTargetId(s.getUserB(),s.getUserA()));}
    static boolean active(Order order) {
        return order!=null && !Boolean.TRUE.equals(order.getIsDisable())
                && Set.of("to_customer","on_the_way","arrived").contains(Objects.toString(order.getStatus(),""));
    }
    boolean readOnly(SocialSpace s){if("DIRECT".equals(s.getKind()))return blocked(s);var o=orders.findById(s.getOrderId()).orElse(null);return !active(o)||!Objects.equals(s.getCourierId(),o.getCourierId());}
    Map<String,Object> describe(Long actor,SocialSpace s){var out=new LinkedHashMap<String,Object>();Long other=Objects.equals(actor,s.getUserA())?s.getUserB():s.getUserA();var u=social.users().findById(other).orElse(null);out.put("id",s.getId());out.put("kind",s.getKind());out.put("orderId",s.getOrderId());out.put("peer",u==null?Map.of("id",other,"name","İstifadəçi","photo",""):social.views().avatarProfile(u));if("ORDER".equals(s.getKind()))out.put("peerPhone",u==null?"":Objects.toString(u.getPhoneNumber(),""));
        out.put("readOnly",readOnly(s));out.put("blockedByMe",blocks.existsByOwnerIdAndTargetId(actor,other));out.put("peerReadSequence",reads.findBySpaceIdAndUserId(s.getId(),other).map(SocialRead::getSequence).orElse(0L));return out;}
    public Map<String,Object> feed(Long actor,Long id,Long before,Long after,int limit){var s=require(actor,id,false);var out=new LinkedHashMap<>(social.feed(s,before,after,limit));out.putAll(describe(actor,s));return out;}
    public Map<String,Object> send(Long actor,Long id,SocialService.Send request){var s=require(actor,id,true);if("ORDER".equals(s.getKind())){var locked=orders.findByIdForUpdate(s.getOrderId()).orElseThrow();social.refreshOrder(locked);s=require(actor,id,true);}else social.lockUser(Math.min(s.getUserA(),s.getUserB()));s=require(actor,id,true);return social.save(s,actor,false,request,null);}
    public Map<String,Object> list(Long actor){return list(actor,null,null);}
    public Map<String,Object> list(Long actor,Long beforeUpdatedAt,Long beforeId){
        social.user(actor);
        var page=social.spaces().inbox(actor,beforeUpdatedAt==null?Long.MAX_VALUE:beforeUpdatedAt,beforeId==null?Long.MAX_VALUE:beforeId,PageRequest.of(0,61));
        boolean more=page.size()>60;var spaces=page.subList(0,Math.min(60,page.size()));
        var out=new ArrayList<Map<String,Object>>();var result=new LinkedHashMap<String,Object>();
        result.put("items",out);result.put("hasMore",more);
        if(spaces.isEmpty())return result;
        var ids=spaces.stream().map(SocialSpace::getId).toList();
        var peers=spaces.stream().map(s->Objects.equals(actor,s.getUserA())?s.getUserB():s.getUserA()).distinct().toList();
        var people=new HashMap<Long,com.codesupreme.sifarisqrupu.model.user.User>();social.users().findAllById(peers).forEach(u->people.put(u.getId(),u));
        var related=blocks.related(actor,peers);var byMe=new HashSet<Long>();var blocked=new HashSet<Long>();
        for(var b:related){Long peer=Objects.equals(b.getOwnerId(),actor)?b.getTargetId():b.getOwnerId();blocked.add(peer);if(Objects.equals(b.getOwnerId(),actor))byMe.add(peer);}
        var peerRead=new HashMap<Long,Long>();for(var r:reads.findBySpaceIdIn(ids))if(!Objects.equals(r.getUserId(),actor))peerRead.put(r.getSpaceId(),r.getSequence());
        var latest=new HashMap<Long,SocialMessage>();social.messages().latest(ids).forEach(m->latest.put(m.getSpaceId(),m));
        var unread=new HashMap<Long,Long>();social.messages().unreadCounts(ids,actor).forEach(r->unread.put((Long)r[0],(Long)r[1]));
        // Actor can be the last sender; reuse its already-loaded profile for the batched view.
        people.put(actor,social.user(actor));
        for(var s:spaces){
            Long peer=Objects.equals(actor,s.getUserA())?s.getUserB():s.getUserA();
            boolean readOnly=blocked.contains(peer);
            var row=new LinkedHashMap<String,Object>();row.put("id",s.getId());row.put("kind",s.getKind());row.put("orderId",s.getOrderId());row.put("updatedAt",s.getUpdatedAt());
            row.put("peer",people.containsKey(peer)?social.views().avatarProfile(people.get(peer)):Map.of("id",peer,"name","İstifadəçi","photo",""));
            row.put("readOnly",readOnly);row.put("blockedByMe",byMe.contains(peer));row.put("peerReadSequence",peerRead.getOrDefault(s.getId(),0L));
            row.put("lastMessage",latest.containsKey(s.getId())?social.views().message(latest.get(s.getId()),people):null);row.put("unread",unread.getOrDefault(s.getId(),0L));out.add(row);
        }
        var last=spaces.get(spaces.size()-1);result.put("nextBeforeUpdatedAt",last.getUpdatedAt());result.put("nextBeforeId",last.getId());return result;
    }
    public Map<String,Object> read(Long actor,Long id,long sequence){var s=require(actor,id,false);social.spaces().lock(s.getId()).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Söhbət tapılmadı."));String key=id+"-"+actor;var read=reads.findById(key).orElseGet(()->{var r=new SocialRead();r.setId(key);r.setSpaceId(id);r.setUserId(actor);return r;});long previous=read.getSequence();read.setSequence(Math.max(previous,Math.min(s.getSequence(),Math.max(0,sequence))));reads.save(read);if(read.getSequence()>previous)social.events().publishEvent(new SocialChange(id,null,"READ",actor,Objects.equals(s.getUserA(),actor)?s.getUserB():s.getUserA(),s.getOrderId()));return Map.of("ok",true);}
    private SocialMessage messageIn(Long id,Long messageId){
        var m=social.messages().findById(messageId).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Mesaj tapılmadı."));
        if(!Objects.equals(m.getSpaceId(),id))throw error(HttpStatus.NOT_FOUND,"Mesaj tapılmadı.");return m;
    }
    @Transactional(readOnly=true)
    public Map<String,Object> message(Long actor,Long id,Long messageId){require(actor,id,false);return social.views().messages(List.of(messageIn(id,messageId))).get(0);}
    private SocialSpace modifiable(Long actor,Long id){
        var s=require(actor,id,true);
        if(!"DIRECT".equals(s.getKind()))throw error(HttpStatus.BAD_REQUEST,"Bu söhbətdə mesaj dəyişdirilə bilməz.");
        social.spaces().lock(id).orElseThrow();return s;
    }
    private SocialMessage ownMessage(Long actor,Long id,Long messageId){
        var m=messageIn(id,messageId);
        if(m.isAdminSender()||!Objects.equals(m.getSenderId(),actor))throw error(HttpStatus.FORBIDDEN,"Yalnız öz mesajınızı dəyişə bilərsiniz.");return m;
    }
    private void messageChanged(Long actor,SocialSpace s,SocialMessage m){
        social.events().publishEvent(new SocialChange(s.getId(),m.getId(),"DIRECT",actor,Objects.equals(actor,s.getUserA())?s.getUserB():s.getUserA(),null));
    }
    static boolean withinMessageWindow(long createdAt,long now,long hours){
        return createdAt>0&&createdAt<=now&&now-createdAt<hours*3_600_000L;
    }
    private void requireMessageWindow(SocialMessage m,long hours){
        if(!withinMessageWindow(m.getCreatedAt(),System.currentTimeMillis(),hours))throw error(HttpStatus.CONFLICT,"Əməliyyat mümkün deyil.");
    }
    public Map<String,Object> edit(Long actor,Long id,Long messageId,String value){
        var s=modifiable(actor,id);var m=ownMessage(actor,id,messageId);
        if(m.isDeleted()||m.getEventId()!=null)throw error(HttpStatus.BAD_REQUEST,"Mesaj dəyişdirilə bilməz.");
        requireMessageWindow(m,3);
        String text=SocialService.text(value);
        if(text.isEmpty()&&Objects.toString(m.getImageUrl(),"").isEmpty())throw error(HttpStatus.BAD_REQUEST,"Mesaj boş ola bilməz.");
        m.setText(text);m.setEditedAt(System.currentTimeMillis());messageChanged(actor,s,m);
        return social.views().messages(List.of(m)).get(0);
    }
    public Map<String,Object> delete(Long actor,Long id,Long messageId){
        var s=modifiable(actor,id);var m=ownMessage(actor,id,messageId);
        if(!m.isDeleted()){requireMessageWindow(m,5);m.setDeleted(true);m.setText("");m.setImageUrl("");messageChanged(actor,s,m);}
        return Map.of("ok",true);
    }
    public Map<String,Object> block(Long actor,Long target,boolean value){social.user(actor);social.user(target);social.lockUser(Math.min(actor,target));if(actor.equals(target))throw error(HttpStatus.BAD_REQUEST,"Özünüzü bloklaya bilməzsiniz.");String key=actor+"-"+target;if(value){var b=new SocialBlock();b.setId(key);b.setOwnerId(actor);b.setTargetId(target);blocks.save(b);}else blocks.deleteById(key);return Map.of("blocked",value);}
}
