package com.codesupreme.sifarisqrupu.social;
import com.codesupreme.sifarisqrupu.push.PushAuth;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/v5/social")
public class SocialEventController {
    private final PushAuth auth;private final SocialEventService service;
    public SocialEventController(PushAuth auth,SocialEventService service){this.auth=auth;this.service=service;}
    @GetMapping("/events")public Map<String,Object> list(@RequestHeader("Authorization")String key,@RequestParam(required=false)Long beforeId){return service.list(auth.requireUser(key).getId(),beforeId,false);}
    @GetMapping("/events/{id}")public Map<String,Object> detail(@RequestHeader("Authorization")String key,@PathVariable Long id){return service.detail(auth.requireUser(key).getId(),id);}
    @PostMapping("/events")public Map<String,Object> create(@RequestHeader("Authorization")String key,@RequestBody SocialEventService.Create body){return service.create(auth.requireUser(key).getId(),body,false);}
    @PostMapping("/events/{id}/join")public Map<String,Object> join(@RequestHeader("Authorization")String key,@PathVariable Long id){return service.join(auth.requireUser(key).getId(),id);}
    @PostMapping("/events/{id}/leave")public Map<String,Object> leave(@RequestHeader("Authorization")String key,@PathVariable Long id){return service.leave(auth.requireUser(key).getId(),id);}
    @PostMapping("/events/{id}/share")public Map<String,Object> share(@RequestHeader("Authorization")String key,@PathVariable Long id){return service.share(auth.requireUser(key).getId(),id,false);}
    @PostMapping("/events/{id}/finish")public Map<String,Object> finish(@RequestHeader("Authorization")String key,@PathVariable Long id){return service.finish(auth.requireUser(key).getId(),id,false);}
    @GetMapping("/templates")public Map<String,Object> templates(@RequestHeader("Authorization")String key){auth.requireUser(key);return service.templates(false);}
}
