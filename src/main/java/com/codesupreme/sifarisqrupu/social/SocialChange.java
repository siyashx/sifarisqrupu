package com.codesupreme.sifarisqrupu.social;
public record SocialChange(Long spaceId,Long messageId,String kind,Long actor,Long recipient,Long orderId,Long sequence) {
 public SocialChange(Long spaceId,Long messageId,String kind,Long actor,Long recipient,Long orderId){this(spaceId,messageId,kind,actor,recipient,orderId,null);}
}
