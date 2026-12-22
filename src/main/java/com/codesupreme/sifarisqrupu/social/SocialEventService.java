package com.codesupreme.sifarisqrupu.social;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.EntityManager;
import java.util.*;
import java.time.*;
import static com.codesupreme.sifarisqrupu.social.SocialService.error;

@Service @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public class SocialEventService {
    public record Create(String title,String place,Long startsAt,Integer maxParticipants,Double latitude,Double longitude) {
        public Create(String title,String place,Long startsAt){this(title,place,startsAt,null,null,null);}
        public Create(String title,String place,Long startsAt,Integer maxParticipants){this(title,place,startsAt,maxParticipants,null,null);}
    }
    static final List<String> BUILTIN=List.of("Çay içirəm, gələn var?","Çay içirəm","Moto görüş","Birlikdə gəzintiyə çıxaq","Şəhər turu","Axşam moto gəzintisi","Səhər moto gəzintisi","Həftəsonu moto tur","Dənizkənarı görüş","Parkda görüş","Kofe fasiləsi","Nahar fasiləsi","Şam yeməyi","Kuryer dostlarla görüş","Yeni başlayanlar üçün görüş","Təhlükəsiz sürüş söhbəti","Moto baxım görüşü","Moto yuma görüşü","Avadanlıq və dəbilqə söhbəti","Moto təcrübə paylaşımı","Marşrut planlama görüşü","Birlikdə fotosessiya","Qısa istirahət fasiləsi","Səhər yeməyi görüşü","İdman görüşü","Könüllü yardım görüşü");
    private final SocialService social;
    private final SocialEventRepository events;
    private final SocialMemberRepository members;
    private final SocialTemplateRepository templates;
    private final SocialEventReadRepository reads;
    @PersistenceContext private EntityManager em;
    public SocialEventService(SocialService social,SocialEventRepository events,SocialMemberRepository members,SocialTemplateRepository templates,SocialEventReadRepository reads){this.social=social;this.events=events;this.members=members;this.templates=templates;this.reads=reads;}
    @EventListener(ApplicationReadyEvent.class) public void initialize(){
        var existing=new HashSet<String>();templates.findAll().forEach(t->existing.add(t.getTitle()));
        for(String title:BUILTIN)if(!existing.contains(title)){var t=new SocialTemplate();t.setTitle(title);templates.save(t);}
    }
    static boolean active(SocialEvent e){return "ACTIVE".equals(e.getStatus())&&e.getEndsAt()>System.currentTimeMillis();}
    static Map<String,Object> summary(SocialEvent e,long count){
        var out=new LinkedHashMap<String,Object>();out.put("id",e.getId());out.put("ownerId",e.getOwnerId());out.put("title",e.getTitle());out.put("place",Objects.toString(e.getPlace(),""));out.put("latitude",e.getLatitude());out.put("longitude",e.getLongitude());out.put("startsAt",Instant.ofEpochMilli(e.getStartsAt()).toString());out.put("endsAt",Instant.ofEpochMilli(e.getEndsAt()).toString());out.put("status",active(e)?"ACTIVE":"FINISHED");out.put("participantCount",count);out.put("maxParticipants",e.getMaxParticipants());out.put("full",e.getMaxParticipants()!=null&&count>=e.getMaxParticipants());return out;
    }
    static void validateLocation(Double latitude, Double longitude) {
        if(latitude==null && longitude==null)return;
        if(latitude==null || longitude==null || !Double.isFinite(latitude) ||
            !Double.isFinite(longitude) || latitude < -90 || latitude > 90 ||
            longitude < -180 || longitude > 180) {
            throw error(HttpStatus.BAD_REQUEST,"Görüş yerini xəritədən yenidən seçin.");
        }
    }
    SocialEvent event(Long id){return events.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Tədbir tapılmadı."));}
    private boolean allowedTitle(String title){var all=templates.findAll();var match=all.stream().filter(t->t.getTitle().equals(title)).findFirst();return match.map(SocialTemplate::isActive).orElse(BUILTIN.contains(title));}
    public Map<String,Object> create(Long actor,Create request,boolean admin){
        if(!admin){social.writable(actor);social.lockUser(actor);}
        String title=Objects.toString(request.title(),"").trim(),place=Objects.toString(request.place(),"").trim();
        validateLocation(request.latitude(),request.longitude());
        long now=System.currentTimeMillis(),start=request.startsAt()==null?now:request.startsAt();
        Integer max=request.maxParticipants();
        if(title.isEmpty()||title.length()>120||place.length()>240||start<now-86_400_000||start>now+180L*86_400_000||max!=null&&(max<2||max>100))throw error(HttpStatus.BAD_REQUEST,"Tədbirin məlumatlarını düzgün doldurun.");
        if(!admin&&!allowedTitle(title))throw error(HttpStatus.BAD_REQUEST,"Siyahıdan tədbir seçin.");
        var e=new SocialEvent();e.setTitle(title);e.setPlace(place);e.setLatitude(request.latitude());e.setLongitude(request.longitude());e.setOwnerId(admin?0L:actor);e.setStartsAt(start);e.setEndsAt(start+86_400_000);e.setStatus("ACTIVE");e.setMaxParticipants(max);events.saveAndFlush(e);
        if(!admin)addMember(actor,e);
        social.events().publishEvent(new SocialEventChange(e.getId(),actor,true,false));return detail(actor,e.getId());
    }
    private void visible(SocialEvent e,Long actor){if(e.getTestViewerId()!=null&&!Objects.equals(e.getTestViewerId(),actor)&&!Objects.equals(e.getOwnerId(),actor)&&!Objects.equals(actor,0L))throw error(HttpStatus.NOT_FOUND,"Tədbir tapılmadı.");}
    private void addMember(Long actor,SocialEvent e){String key=e.getId()+"-"+actor;if(members.existsById(key))return;var m=new SocialMember();m.setId(key);m.setEventId(e.getId());m.setUserId(actor);m.setJoinedAt(System.currentTimeMillis());members.saveAndFlush(m);}
    public Map<String,Object> list(Long actor,Long before,boolean admin){return list(actor,before,admin,false);}
    public Map<String,Object> list(Long actor,Long before,boolean admin,boolean mine){
        if(!admin)social.user(actor);
        var rows=admin?events.findByIdLessThanOrderByIdDesc(before==null?Long.MAX_VALUE:before,PageRequest.of(0,41)):events.page(actor,mine,before==null?Long.MAX_VALUE:before,System.currentTimeMillis(),PageRequest.of(0,41));
        boolean more=rows.size()>40;rows=new ArrayList<>(rows);if(more)rows.remove(40);
        var ids=rows.stream().map(SocialEvent::getId).toList();var counts=new HashMap<Long,Long>();var joined=new HashSet<Long>();var seen=new HashSet<Long>();
        if(!ids.isEmpty()){members.counts(ids).forEach(r->counts.put((Long)r[0],(Long)r[1]));members.findByUserIdAndEventIdIn(actor,ids).forEach(m->joined.add(m.getEventId()));reads.findByUserIdAndEventIdIn(actor,ids).forEach(r->seen.add(r.getEventId()));}
        var items=new ArrayList<Map<String,Object>>();for(var e:rows){var item=summary(e,counts.getOrDefault(e.getId(),0L));item.put("joined",joined.contains(e.getId())||e.getOwnerId().equals(actor));item.put("canManage",e.getOwnerId().equals(actor));item.put("unread",!e.getOwnerId().equals(actor)&&!seen.contains(e.getId()));items.add(item);}
        var out=new LinkedHashMap<String,Object>();out.put("items",items);out.put("hasMore",more);out.put("nextBeforeId",rows.isEmpty()?null:rows.get(rows.size()-1).getId());return out;
    }
    public Map<String,Object> detail(Long actor,Long id){
        var e=event(id);visible(e,actor);boolean manage=Objects.equals(actor,e.getOwnerId()),joined=manage||members.existsByEventIdAndUserId(id,actor);
        var out=summary(e,members.countByEventId(id));out.put("joined",joined);out.put("canManage",manage);out.put("viewerId",actor);out.put("unread",!manage&&!reads.existsByEventIdAndUserId(id,actor));
        var membership=members.findByEventIdOrderByJoinedAtAsc(id);var people=social.users().findAllById(membership.stream().map(SocialMember::getUserId).toList());var participants=new ArrayList<Map<String,Object>>();
        for(var u:people){var p=new LinkedHashMap<>(social.views().profile(u));if(joined&&!Objects.equals(u.getId(),actor))p.put("phone",Objects.toString(u.getPhoneNumber(),""));participants.add(p);}out.put("participants",participants);return out;
    }
    public Map<String,Object> unread(Long actor){social.user(actor);return Map.of("unread",events.unread(actor,System.currentTimeMillis()),"eventsMuted",social.preference(actor).isEventsMuted());}
    public Map<String,Object> mute(Long actor,boolean muted){social.user(actor);social.lockUser(actor);social.preference(actor).setEventsMuted(muted);return unread(actor);}
    public Map<String,Object> read(Long actor,Long id){social.user(actor);visible(event(id),actor);social.lockUser(actor);String key=id+"-"+actor;if(!reads.existsById(key)){var r=new SocialEventRead();r.setId(key);r.setEventId(id);r.setUserId(actor);reads.saveAndFlush(r);social.events().publishEvent(new SocialEventChange(id,actor,false,true));}return unread(actor);}
    public Map<String,Object> join(Long actor,Long id){
        social.writable(actor);var e=events.lock(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Tədbir tapılmadı."));
        visible(e,actor);if(!active(e))throw error(HttpStatus.CONFLICT,"Tədbir bitib.");
        if(members.existsByEventIdAndUserId(id,actor))return detail(actor,id);
        if(e.getMaxParticipants()!=null&&members.countByEventId(id)>=e.getMaxParticipants())throw error(HttpStatus.CONFLICT,"Tədbir doludur.");
        addMember(actor,e);changed(e,actor);social.events().publishEvent(new SocialEventJoined(id,actor,"social-event-joined-"+id+"-"+UUID.randomUUID()));return detail(actor,id);
    }
    public Map<String,Object> leave(Long actor,Long id){
        var user=social.user(actor);var e=events.lock(id).orElseThrow();visible(e,actor);
        if(Objects.equals(e.getOwnerId(),actor))throw error(HttpStatus.CONFLICT,"Təşkilatçı tədbiri bitirə bilər.");
        String key=id+"-"+actor;boolean wasMember=members.existsById(key);
        members.deleteById(key);changed(e,actor);
        if(wasMember)social.events().publishEvent(new SocialEventLeft(id,actor,Objects.toString(user.getName(),"İstifadəçi"),"social-event-left-"+id+"-"+UUID.randomUUID()));
        return detail(actor,id);
    }
    public Map<String,Object> removeParticipant(Long actor,Long id,Long participant){
        social.user(actor);var e=events.lock(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Tədbir tapılmadı."));visible(e,actor);
        if(!Objects.equals(actor,e.getOwnerId()))throw error(HttpStatus.FORBIDDEN,"İştirakçını yalnız təşkilatçı çıxara bilər.");
        if(!active(e))throw error(HttpStatus.CONFLICT,"Tədbir bitib.");
        if(Objects.equals(participant,e.getOwnerId()))throw error(HttpStatus.BAD_REQUEST,"Təşkilatçı tədbirdən çıxarıla bilməz.");
        String key=id+"-"+participant;
        if(members.existsById(key)){members.deleteById(key);members.flush();changed(e,actor);social.events().publishEvent(new SocialEventRemoved(id,participant,"social-event-removed-"+id+"-"+UUID.randomUUID()));}
        return detail(actor,id);
    }
    public Map<String,Object> finish(Long actor,Long id,boolean admin){if(!admin)social.user(actor);var e=events.lock(id).orElseThrow();if(!admin)visible(e,actor);if(!admin&&!Objects.equals(actor,e.getOwnerId()))throw error(HttpStatus.FORBIDDEN,"Tədbiri yalnız təşkilatçı bitirə bilər.");e.setStatus("FINISHED");changed(e,actor);return detail(actor,id);}
    public Map<String,Object> share(Long actor,Long id,boolean admin){
        if(!admin){social.writable(actor);social.lockUser(actor);}
        var e=events.lock(id).orElseThrow();if(!admin)visible(e,actor);if(!admin&&!Objects.equals(e.getOwnerId(),actor))throw error(HttpStatus.FORBIDDEN,"Tədbiri yalnız təşkilatçı paylaşa bilər.");visible(e,actor);if(!active(e))throw error(HttpStatus.CONFLICT,"Tədbir bitib.");
        if(e.getTestViewerId()!=null)throw error(HttpStatus.FORBIDDEN,"Sınaq tədbiri ümumi çata paylaşıla bilməz.");
        long start=LocalDate.now(ZoneId.of("Asia/Baku")).atStartOfDay(ZoneId.of("Asia/Baku")).toInstant().toEpochMilli();
        if(!admin&&em.createQuery("select count(m) from SocialMessage m where m.senderId=:actor and m.adminSender=false and m.eventId is not null and m.createdAt>=:start",Long.class).setParameter("actor",actor).setParameter("start",start).getSingleResult()>=5)throw error(HttpStatus.TOO_MANY_REQUESTS,"Bu gün üçün paylaşım həddi dolub.");
        var result=social.save(social.globalSpace(),admin?0L:actor,admin,new SocialService.Send("event-"+id+"-"+UUID.randomUUID(),"",null,null),id);e.setSharedMessageId((Long)result.get("id"));return result;
    }
    private void changed(SocialEvent e,Long actor){if(e.getTestViewerId()==null)social.events().publishEvent(new SocialChange(social.globalSpace().getId(),e.getSharedMessageId(),"EVENT",actor,null,null));social.events().publishEvent(new SocialEventChange(e.getId(),actor,false,false));}
    public Map<String,Object> templates(boolean admin){
        var all=templates.findAll();var list=admin?all:all.stream().filter(SocialTemplate::isActive).toList();var items=new ArrayList<Map<String,Object>>();var names=new HashSet<String>();all.forEach(t->names.add(t.getTitle()));
        for(var t:list){items.add(Map.of("id",t.getId(),"title",t.getTitle(),"active",t.isActive()));names.add(t.getTitle());}
        if(!admin)for(String title:BUILTIN)if(!names.contains(title))items.add(Map.of("id",0,"title",title,"active",true));return Map.of("items",items);
    }
    public Map<String,Object> template(Long id,String title,boolean active){String value=Objects.toString(title,"").trim();if(value.isEmpty()||value.length()>120)throw error(HttpStatus.BAD_REQUEST,"Başlıq 1–120 simvol olmalıdır.");var t=id==null?new SocialTemplate():templates.findById(id).orElseThrow();t.setTitle(value);t.setActive(active);templates.saveAndFlush(t);return Map.of("id",t.getId(),"title",t.getTitle(),"active",t.isActive());}
}
