package com.codesupreme.sifarisqrupu.social;
import com.codesupreme.sifarisqrupu.push.PushAuth;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v5/social")
public class SocialController {
    private final PushAuth auth;private final SocialService service;
    public SocialController(PushAuth auth,SocialService service){this.auth=auth;this.service=service;}
    @GetMapping("/me") public Map<String,Object> me(@RequestHeader("Authorization")String key){return service.me(auth.requireUser(key).getId());}
    @GetMapping("/global/unread") public Map<String,Object> unread(@RequestHeader("Authorization")String key){return service.globalUnread(auth.requireUser(key).getId());}
    @PostMapping("/global/read") public Map<String,Object> read(@RequestHeader("Authorization")String key,@RequestBody Map<String,Long> body){return service.readGlobal(auth.requireUser(key).getId(),body.getOrDefault("sequence",0L));}
    @PutMapping("/profile-photo") public Map<String,Object> photo(@RequestHeader("Authorization")String key,@RequestBody Map<String,String> body){return service.updatePhoto(auth.requireUser(key).getId(),body.get("imageUrl"));}
    @PostMapping("/photo-prompt") public Map<String,Object> prompt(@RequestHeader("Authorization")String key){return service.prompt(auth.requireUser(key).getId());}
    @PutMapping("/global/mute") public Map<String,Object> mute(@RequestHeader("Authorization")String key,@RequestBody Map<String,Boolean> body){return service.mute(auth.requireUser(key).getId(),Boolean.TRUE.equals(body.get("muted")));}
    @PutMapping("/private/mute") public Map<String,Object> mutePrivate(@RequestHeader("Authorization")String key,@RequestBody Map<String,Boolean> body){return service.mutePrivate(auth.requireUser(key).getId(),Boolean.TRUE.equals(body.get("muted")));}
    @GetMapping("/global/messages") public Map<String,Object> feed(@RequestHeader("Authorization")String key,@RequestParam(required=false)Long beforeId,@RequestParam(required=false)Long afterId,@RequestParam(defaultValue="40")int limit){auth.requireUser(key);return service.global(beforeId,afterId,limit);}
    @PostMapping("/global/messages") public Map<String,Object> send(@RequestHeader("Authorization")String key,@RequestBody SocialService.Send body){return service.sendGlobal(auth.requireUser(key).getId(),body);}
    @GetMapping("/global/messages/{id}") public Map<String,Object> detail(@RequestHeader("Authorization")String key,@PathVariable Long id){auth.requireUser(key);return service.globalDetail(id);}
    @PatchMapping("/global/messages/{id}") public Map<String,Object> edit(@RequestHeader("Authorization")String key,@PathVariable Long id,@RequestBody Map<String,String> body){return service.editGlobal(auth.requireUser(key).getId(),id,body.get("text"),false);}
    @DeleteMapping("/global/messages/{id}") public Map<String,Object> delete(@RequestHeader("Authorization")String key,@PathVariable Long id){service.deleteGlobal(auth.requireUser(key).getId(),id,false);return Map.of("ok",true);}
}
