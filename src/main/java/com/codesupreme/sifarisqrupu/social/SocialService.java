package com.codesupreme.sifarisqrupu.social;

import com.codesupreme.sifarisqrupu.dao.user.UserRepository;
import com.codesupreme.sifarisqrupu.model.user.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.net.URI;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public class SocialService {
    public record Send(String clientId,String text,String imageUrl,Long replyToId) {}
    final SocialSpaceRepository spaces;
    final SocialMessageRepository messages;
    final SocialPreferenceRepository preferences;
    final UserRepository users;
    final SocialViews views;
    final EntityManager em;
    final ApplicationEventPublisher events;
    public SocialService(SocialSpaceRepository spaces,SocialMessageRepository messages,SocialPreferenceRepository preferences,UserRepository users,SocialViews views,EntityManager em,ApplicationEventPublisher events){this.spaces=spaces;this.messages=messages;this.preferences=preferences;this.users=users;this.views=views;this.em=em;this.events=events;}
    void refreshOrder(com.codesupreme.sifarisqrupu.model.order.Order order){em.refresh(order,LockModeType.PESSIMISTIC_WRITE);}
    SocialSpaceRepository spaces(){return spaces;}
    SocialMessageRepository messages(){return messages;}
    UserRepository users(){return users;}
    SocialViews views(){return views;}
    ApplicationEventPublisher events(){return events;}
    @EventListener(ApplicationReadyEvent.class) public void initialize(){globalSpace();}
    SocialSpace globalSpace(){return spaces.findBySpaceKey("GLOBAL").orElseGet(()->{var s=new SocialSpace();s.setSpaceKey("GLOBAL");s.setKind("GLOBAL");s.setUpdatedAt(System.currentTimeMillis());return spaces.saveAndFlush(s);});}
    static ResponseStatusException error(HttpStatus code,String text){return new ResponseStatusException(code,text);}
    User user(Long id){var u=users.findById(id).orElseThrow(()->error(HttpStatus.UNAUTHORIZED,"Hesabınıza daxil olun."));if(Boolean.TRUE.equals(u.getIsDisable()))throw error(HttpStatus.FORBIDDEN,"Hesab bağlıdır.");return u;}
    User writable(Long id){var u=user(id);if(Boolean.TRUE.equals(u.getIsWriteDisable())){
        boolean blocked=true;var expiry=u.getDisableWriteExpiryDate();
        if(expiry!=null&&!expiry.isBlank())try{blocked=LocalDateTime.parse(expiry.replace('T',' '),DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")).atZone(ZoneId.of("Asia/Baku")).toInstant().isAfter(Instant.now());}catch(Exception ignored){}
        if(blocked)throw error(HttpStatus.FORBIDDEN,"Mesaj yazmaq məhdudlaşdırılıb.");
    }return u;}
    User lockUser(Long id){var u=em.find(User.class,id,LockModeType.PESSIMISTIC_WRITE);if(u==null)throw error(HttpStatus.NOT_FOUND,"İstifadəçi tapılmadı.");em.refresh(u,LockModeType.PESSIMISTIC_WRITE);return u;}
    SocialPreference preference(Long id){return preferences.findById(id).orElseGet(()->{var p=new SocialPreference();p.setUserId(id);return preferences.save(p);});}
    public Map<String,Object> me(Long id){var u=user(id);var out=new LinkedHashMap<>(views.profile(u));var p=preferences.findById(id).orElse(null);out.put("phone",Objects.toString(u.getPhoneNumber(),""));out.put("userType",Objects.toString(u.getUserType(),"customer"));out.put("photoPromptHandled",p!=null&&p.isPhotoPromptHandled());out.put("globalMuted",p==null||p.isGlobalMuted());out.put("privateMuted",p!=null&&p.isPrivateMuted());return out;}
    public Map<String,Object> updatePhoto(Long id,String url){user(id);image(url,true);var u=lockUser(id);var old=u.getIdentifyPhoto();var photos=new ArrayList<String>();if(old!=null)photos.addAll(old);if(photos.isEmpty())photos.add(url);else photos.set(0,url);u.setIdentifyPhoto(photos);u.setProfileImageUrl(url);preference(id).setPhotoPromptHandled(true);return me(id);}
    public Map<String,Object> prompt(Long id){user(id);lockUser(id);preference(id).setPhotoPromptHandled(true);return me(id);}
    public Map<String,Object> mute(Long id,boolean muted){user(id);lockUser(id);preference(id).setGlobalMuted(muted);return me(id);}
    public Map<String,Object> mutePrivate(Long id,boolean muted){user(id);lockUser(id);preference(id).setPrivateMuted(muted);return me(id);}
    boolean privateMuted(Long id){return preferences.findById(id).map(SocialPreference::isPrivateMuted).orElse(false);}
    static String image(String value,boolean required){var url=Objects.toString(value,"").trim();if(url.isEmpty()&&!required)return "";try{var uri=URI.create(url);if(url.length()>2000||!"https".equals(uri.getScheme())||!"i.ibb.co".equals(uri.getHost())||uri.getUserInfo()!=null||uri.getPort()!=-1)throw new IllegalArgumentException();return url;}catch(Exception e){throw error(HttpStatus.BAD_REQUEST,"Şəkil keçidi düzgün deyil.");}}
    static String text(String value){var v=Objects.toString(value,"").trim();if(v.length()>2000)throw error(HttpStatus.BAD_REQUEST,"Mesaj maksimum 2000 simvol ola bilər.");return v;}
    public Map<String,Object> global(Long before,Long after,int limit){return feed(globalSpace(),before,after,limit);}
    public Map<String,Object> globalDetail(Long id){return views.messages(List.of(globalMessage(id))).get(0);}
    public Map<String,Object> globalUnread(Long actor){user(actor);long read=preferences.findById(actor).map(SocialPreference::getGlobalReadSequence).orElse(0L);return Map.of("unread",messages.countBySpaceIdAndSequenceGreaterThanAndSenderIdNotAndDeletedFalse(globalSpace().getId(),read,actor));}
    public Map<String,Object> readGlobal(Long actor,long sequence){user(actor);lockUser(actor);var p=preference(actor);p.setGlobalReadSequence(Math.max(p.getGlobalReadSequence(),Math.min(globalSpace().getSequence(),Math.max(0,sequence))));return Map.of("ok",true);}
    Map<String,Object> feed(SocialSpace s,Long before,Long after,int requested){
        if(before!=null&&after!=null||before!=null&&before<=0||after!=null&&after<0)throw error(HttpStatus.BAD_REQUEST,"Səhifə göstəricisi düzgün deyil.");
        int limit=Math.max(1,Math.min(80,requested));var page=PageRequest.of(0,limit+1);
        var rows=new ArrayList<>(after!=null?messages.findBySpaceIdAndIdGreaterThanOrderByIdAsc(s.getId(),after,page):messages.findBySpaceIdAndIdLessThanOrderByIdDesc(s.getId(),before==null?Long.MAX_VALUE:before,page));
        boolean more=rows.size()>limit;if(more)rows.remove(rows.size()-1);if(after==null)Collections.reverse(rows);
        var out=new LinkedHashMap<String,Object>();out.put("items",views.messages(rows));out.put("hasMore",more);out.put("nextBeforeId",rows.isEmpty()?null:rows.get(0).getId());out.put("nextAfterId",rows.isEmpty()?null:rows.get(rows.size()-1).getId());out.put("conversationId",s.getId());out.put("kind",s.getKind());return out;
    }
    public Map<String,Object> sendGlobal(Long userId,Send request){writable(userId);return save(globalSpace(),userId,false,request,null);}
    public Map<String,Object> sendAdmin(Send request){return save(globalSpace(),0L,true,request,null);}
    Map<String,Object> save(SocialSpace input,Long sender,boolean admin,Send request,Long eventId){
        if(request==null||request.clientId()==null||!request.clientId().matches("[A-Za-z0-9_-]{1,64}"))throw error(HttpStatus.BAD_REQUEST,"Göndərmə açarı düzgün deyil.");
        var s=spaces.lock(input.getId()).orElseThrow();em.refresh(s,LockModeType.PESSIMISTIC_WRITE);var retry=messages.findBySpaceIdAndSenderIdAndClientId(s.getId(),sender,request.clientId());if(retry.isPresent())return views.messages(List.of(retry.get())).get(0);
        var body=text(request.text());var image=image(request.imageUrl(),false);if(body.isEmpty()&&image.isEmpty()&&eventId==null)throw error(HttpStatus.BAD_REQUEST,"Mesaj yazın və ya şəkil seçin.");
        if(!Set.of("GLOBAL","DIRECT").contains(s.getKind())&&!image.isEmpty())throw error(HttpStatus.BAD_REQUEST,"Şəkillər qlobal çatda göndərilir.");
        if(!admin&&messages.countBySenderIdAndCreatedAtGreaterThan(sender,System.currentTimeMillis()-60_000)>=30)throw error(HttpStatus.TOO_MANY_REQUESTS,"Bir az gözləyib yenidən göndərin.");
        if(request.replyToId()!=null){var parent=messages.findById(request.replyToId()).orElseThrow(()->error(HttpStatus.BAD_REQUEST,"Cavab verilən mesaj tapılmadı."));if(!parent.getSpaceId().equals(s.getId())||parent.isDeleted())throw error(HttpStatus.BAD_REQUEST,"Bu mesaja cavab verilə bilməz.");}
        var m=new SocialMessage();m.setSpaceId(s.getId());m.setSenderId(sender);m.setAdminSender(admin);m.setClientId(request.clientId());m.setSequence(s.getSequence()+1);m.setText(body);m.setImageUrl(image);m.setReplyToId(request.replyToId());m.setEventId(eventId);m.setCreatedAt(System.currentTimeMillis());s.setSequence(m.getSequence());s.setUpdatedAt(m.getCreatedAt());messages.saveAndFlush(m);
        Long recipient="GLOBAL".equals(s.getKind())?null:Objects.equals(s.getUserA(),sender)?s.getUserB():s.getUserA();
        events.publishEvent(new SocialChange(s.getId(),m.getId(),s.getKind(),sender,recipient,s.getOrderId(),m.getSequence()));return views.messages(List.of(m)).get(0);
    }
    public Map<String,Object> editGlobal(Long actor,Long id,String value,boolean admin){if(!admin)writable(actor);var m=globalMessage(id);if(!admin&&(m.isAdminSender()||!m.getSenderId().equals(actor)))throw error(HttpStatus.FORBIDDEN,"Yalnız öz mesajınızı dəyişə bilərsiniz.");if(m.isDeleted()||m.getEventId()!=null)throw error(HttpStatus.BAD_REQUEST,"Mesaj dəyişdirilə bilməz.");var text=text(value);if(text.isEmpty()&&Objects.toString(m.getImageUrl(),"").isEmpty())throw error(HttpStatus.BAD_REQUEST,"Mesaj boş ola bilməz.");m.setText(text);m.setEditedAt(System.currentTimeMillis());events.publishEvent(new SocialChange(m.getSpaceId(),m.getId(),"GLOBAL",actor,null,null));return views.messages(List.of(m)).get(0);}
    public void deleteGlobal(Long actor,Long id,boolean admin){if(!admin)user(actor);var m=globalMessage(id);if(!admin&&(m.isAdminSender()||!m.getSenderId().equals(actor)))throw error(HttpStatus.FORBIDDEN,"Bu mesajı silə bilməzsiniz.");m.setDeleted(true);m.setText("");m.setImageUrl("");events.publishEvent(new SocialChange(m.getSpaceId(),m.getId(),"GLOBAL",actor,null,null));}
    SocialMessage globalMessage(Long id){var m=messages.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Mesaj tapılmadı."));if(!m.getSpaceId().equals(globalSpace().getId()))throw error(HttpStatus.NOT_FOUND,"Mesaj tapılmadı.");return m;}
}
