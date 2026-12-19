package com.codesupreme.sifarisqrupu.social;

import com.codesupreme.sifarisqrupu.dao.user.UserRepository;
import com.codesupreme.sifarisqrupu.model.user.User;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.*;

@Component
public class SocialViews {
    private final UserRepository users;
    private final SocialEventRepository events;
    private final SocialMemberRepository members;
    public SocialViews(UserRepository users,SocialEventRepository events,SocialMemberRepository members){this.users=users;this.events=events;this.members=members;}
    public Map<String,Object> profile(User user){
        String photo=Objects.toString(user.getProfilePhoto(),"").trim();var photos=user.getIdentifyPhoto();
        if(photo.isEmpty()&&photos!=null&&!photos.isEmpty())photo=Objects.toString(photos.get(0),"");
        return Map.of("id",user.getId(),"name",Objects.toString(user.getName(),"İstifadəçi"),"photo",photo);
    }
    public Map<String,Object> directoryProfile(User user){
        var out=new LinkedHashMap<>(avatarProfile(user));
        out.put("phoneMasked",maskedPhone(user.getPhoneNumber()));
        return out;
    }
    public Map<String,Object> avatarProfile(User user){
        var out=new LinkedHashMap<>(profile(user));
        out.put("avatarPath",SocialAvatarService.path(user.getId(),Objects.toString(out.get("photo"),"")));return out;
    }
    static String maskedPhone(String value){
        String digits=Objects.toString(value,"").replaceAll("[^0-9]","");
        if(digits.startsWith("00"))digits=digits.substring(2);
        if(digits.length()==12&&digits.startsWith("994"))digits="0"+digits.substring(3);
        else if(digits.length()==9)digits="0"+digits;
        if(digits.length()!=10||!digits.startsWith("0"))return "";
        return digits.substring(0,4)+"*****"+digits.substring(digits.length()-2);
    }
    public Map<String,Object> message(SocialMessage m,Map<Long,User> people){
        var out=new LinkedHashMap<String,Object>();
        out.put("id",m.getId());out.put("sequence",m.getSequence());out.put("conversationId",m.getSpaceId());
        var sender=m.isAdminSender()?Map.<String,Object>of("id",0L,"name","Admin","photo","","admin",true):people.containsKey(m.getSenderId())?profile(people.get(m.getSenderId())):Map.<String,Object>of("id",m.getSenderId(),"name","İstifadəçi","photo","");
        out.put("sender",sender);out.put("clientId",m.getClientId());out.put("text",m.isDeleted()?"":Objects.toString(m.getText(),""));
        out.put("imageUrl",m.isDeleted()?"":Objects.toString(m.getImageUrl(),""));out.put("replyToId",m.getReplyToId());out.put("eventId",m.isDeleted()?null:m.getEventId());
        out.put("createdAt",Instant.ofEpochMilli(m.getCreatedAt()).toString());out.put("edited",m.getEditedAt()!=null);out.put("deleted",m.isDeleted());return out;
    }
    public List<Map<String,Object>> messages(List<SocialMessage> messages){
        var ids=messages.stream().filter(m->!m.isAdminSender()).map(SocialMessage::getSenderId).distinct().toList();
        var people=new HashMap<Long,User>();users.findAllById(ids).forEach(u->people.put(u.getId(),u));
        var eventIds=messages.stream().filter(m->!m.isDeleted()&&m.getEventId()!=null).map(SocialMessage::getEventId).distinct().toList();
        var counts=new HashMap<Long,Long>();var summaries=new HashMap<Long,Map<String,Object>>();
        if(!eventIds.isEmpty()){members.counts(eventIds).forEach(row->counts.put((Long)row[0],(Long)row[1]));events.findAllById(eventIds).forEach(e->summaries.put(e.getId(),SocialEventService.summary(e,counts.getOrDefault(e.getId(),0L))));}
        return messages.stream().map(m->{var out=message(m,people);if(!m.isDeleted()&&m.getEventId()!=null)out.put("event",summaries.get(m.getEventId()));return out;}).toList();
    }
}
