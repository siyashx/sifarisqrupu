package com.codesupreme.sifarisqrupu.social;
import com.codesupreme.sifarisqrupu.dao.user.UserRepository;
import com.codesupreme.sifarisqrupu.dto.user.UserDto;
import com.codesupreme.sifarisqrupu.push.*;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Objects;

/** Close legacy credential takeover paths before enabling private conversations. */
@Service
public class UserCredentialGuard {
 private final UserRepository users;private final PushAuth userAuth;private final AdminPushAuth adminAuth;
 public UserCredentialGuard(UserRepository users,PushAuth userAuth,AdminPushAuth adminAuth){this.users=users;this.userAuth=userAuth;this.adminAuth=adminAuth;}
 public void update(String key,Long id,UserDto patch){
  var current=users.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
  boolean password=patch.getPassword()!=null&&!Objects.equals(patch.getPassword(),current.getPassword());
  boolean phone=patch.getPhoneNumber()!=null&&!Objects.equals(patch.getPhoneNumber(),current.getPhoneNumber());
  boolean disableChange=changed(patch.getIsDisable(),current.getIsDisable())||changed(patch.getDisableExpiryDate(),current.getDisableExpiryDate());
  boolean writeChange=changed(patch.getIsWriteDisable(),current.getIsWriteDisable())||changed(patch.getDisableWriteExpiryDate(),current.getDisableWriteExpiryDate());
  boolean moderation=(disableChange&&!expiredClear(current.getDisableExpiryDate(),patch.getIsDisable(),patch.getDisableExpiryDate()))||(writeChange&&!expiredClear(current.getDisableWriteExpiryDate(),patch.getIsWriteDisable(),patch.getDisableWriteExpiryDate()));
  if(moderation){
   boolean selfClosure=disableChange&&!writeChange&&Boolean.TRUE.equals(patch.getIsDisable())&&!Boolean.TRUE.equals(current.getIsDisable())&&!changed(patch.getDisableExpiryDate(),current.getDisableExpiryDate());
   if(selfClosure)ownerOrAdmin(key,id);else adminAuth.requireAdmin(key);
   return;
  }
  boolean identity=changed(patch.getName(),current.getName())||changed(patch.getIdentifyPhoto(),current.getIdentifyPhoto())||changed(patch.getUserType(),current.getUserType());
  if(password||phone||identity)ownerOrAdmin(key,id);
 }
 private boolean expiredClear(String currentExpiry,Boolean nextFlag,String nextExpiry){
  if(!Boolean.FALSE.equals(nextFlag)||(nextExpiry!=null&&!nextExpiry.isBlank())||currentExpiry==null||currentExpiry.isBlank())return false;
  try{return java.time.LocalDateTime.parse(currentExpiry.replace('T',' '),java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")).atZone(java.time.ZoneId.of("Asia/Baku")).toInstant().isBefore(java.time.Instant.now());}catch(RuntimeException e){return false;}
 }
 private boolean changed(Object patch,Object current){return patch!=null&&!Objects.equals(patch,current);}
 public void ownerOrAdmin(String key,Long id){
  try{adminAuth.requireAdmin(key);return;}catch(ResponseStatusException ignored){}
  if(!Objects.equals(userAuth.requireUser(key).getId(),id))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only the account owner or an admin can change credentials");
 }
}
