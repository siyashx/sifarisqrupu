package com.codesupreme.sifarisqrupu.social;
import com.codesupreme.sifarisqrupu.push.PushAuth;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/v5/social")
public class SocialConversationController {
    private final PushAuth auth;private final SocialConversationService service;private final SocialAvatarService avatars;
    public SocialConversationController(PushAuth auth,SocialConversationService service,SocialAvatarService avatars){this.auth=auth;this.service=service;this.avatars=avatars;}
    @GetMapping("/people")public Map<String,Object> people(@RequestHeader("Authorization")String key,@RequestParam(defaultValue="")String q,@RequestParam(required=false)Long afterId,@RequestParam(required=false)String afterName,@RequestParam(defaultValue="40")int limit){return service.people(auth.requireUser(key).getId(),q,afterId,afterName,limit);}
    @GetMapping("/people/{userId}/avatar")public org.springframework.http.ResponseEntity<byte[]> avatar(@RequestHeader("Authorization")String key,@PathVariable Long userId){
        String url=service.avatarSource(auth.requireUser(key).getId(),userId);
        return org.springframework.http.ResponseEntity.ok().contentType(org.springframework.http.MediaType.IMAGE_JPEG).cacheControl(org.springframework.http.CacheControl.maxAge(java.time.Duration.ofDays(1)).cachePrivate()).body(avatars.jpeg(url));
    }
    @GetMapping("/conversations/unread")public Map<String,Object> unread(@RequestHeader("Authorization")String key){return service.unread(auth.requireUser(key).getId());}
    @GetMapping("/conversations")public Map<String,Object> list(@RequestHeader("Authorization")String key,@RequestParam(required=false)Long beforeUpdatedAt,@RequestParam(required=false)Long beforeId){return service.list(auth.requireUser(key).getId(),beforeUpdatedAt,beforeId);}
    @PostMapping("/conversations/direct/{userId}")public Map<String,Object> direct(@RequestHeader("Authorization")String key,@PathVariable Long userId){return service.direct(auth.requireUser(key).getId(),userId);}
    @GetMapping("/conversations/order/{orderId}/state")public Map<String,Object> orderState(@RequestHeader("Authorization")String key,@PathVariable Long orderId){return service.orderState(auth.requireUser(key).getId(),orderId);}
    @PostMapping("/conversations/order/{orderId}")public Map<String,Object> order(@RequestHeader("Authorization")String key,@PathVariable Long orderId){return service.order(auth.requireUser(key).getId(),orderId);}
    @GetMapping("/conversations/{id}/messages")public Map<String,Object> feed(@RequestHeader("Authorization")String key,@PathVariable Long id,@RequestParam(required=false)Long beforeId,@RequestParam(required=false)Long afterId,@RequestParam(defaultValue="40")int limit){return service.feed(auth.requireUser(key).getId(),id,beforeId,afterId,limit);}
    @PostMapping("/conversations/{id}/messages")public Map<String,Object> send(@RequestHeader("Authorization")String key,@PathVariable Long id,@RequestBody SocialService.Send body){return service.send(auth.requireUser(key).getId(),id,body);}
    @GetMapping("/conversations/{id}/messages/{messageId}")public Map<String,Object> detail(@RequestHeader("Authorization")String key,@PathVariable Long id,@PathVariable Long messageId){return service.message(auth.requireUser(key).getId(),id,messageId);}
    @PatchMapping("/conversations/{id}/messages/{messageId}")public Map<String,Object> edit(@RequestHeader("Authorization")String key,@PathVariable Long id,@PathVariable Long messageId,@RequestBody Map<String,String> body){return service.edit(auth.requireUser(key).getId(),id,messageId,body.get("text"));}
    @DeleteMapping("/conversations/{id}/messages/{messageId}")public Map<String,Object> delete(@RequestHeader("Authorization")String key,@PathVariable Long id,@PathVariable Long messageId){return service.delete(auth.requireUser(key).getId(),id,messageId);}
    @PostMapping("/conversations/{id}/read")public Map<String,Object> read(@RequestHeader("Authorization")String key,@PathVariable Long id,@RequestBody Map<String,Long> body){return service.read(auth.requireUser(key).getId(),id,body.getOrDefault("sequence",0L));}
    @PutMapping("/blocks/{userId}")public Map<String,Object> block(@RequestHeader("Authorization")String key,@PathVariable Long userId,@RequestBody Map<String,Boolean> body){return service.block(auth.requireUser(key).getId(),userId,Boolean.TRUE.equals(body.get("blocked")));}
}
