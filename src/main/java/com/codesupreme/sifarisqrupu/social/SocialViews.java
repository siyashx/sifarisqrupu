package com.codesupreme.sifarisqrupu.social;

import com.codesupreme.sifarisqrupu.dao.user.UserRepository;
import com.codesupreme.sifarisqrupu.model.user.User;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.*;

@Component
public class SocialViews {
    private final UserRepository users;
    public SocialViews(UserRepository users){this.users=users;}
    public Map<String,Object> profile(User user){
        String photo="";var photos=user.getIdentifyPhoto();
        if(photos!=null&&!photos.isEmpty())photo=Objects.toString(photos.get(0),"");
        return Map.of("id",user.getId(),"name",Objects.toString(user.getName(),"İstifadəçi"),"photo",photo);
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
        return messages.stream().map(m->message(m,people)).toList();
    }
}
