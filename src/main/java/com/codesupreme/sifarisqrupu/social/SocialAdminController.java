package com.codesupreme.sifarisqrupu.social;
import com.codesupreme.sifarisqrupu.push.AdminPushAuth;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/v5/push/admin/social")
public class SocialAdminController {
    private final AdminPushAuth auth;private final SocialService chat;private final SocialEventService events;
    public SocialAdminController(AdminPushAuth auth,SocialService chat,SocialEventService events){this.auth=auth;this.chat=chat;this.events=events;}
    @GetMapping("/global/messages")public Map<String,Object> feed(@RequestHeader("Authorization")String key,@RequestParam(required=false)Long beforeId,@RequestParam(required=false)Long afterId,@RequestParam(defaultValue="40")int limit){auth.requireAdmin(key);return chat.global(beforeId,afterId,limit);}
    @GetMapping("/global/messages/{id}")public Map<String,Object> message(@RequestHeader("Authorization")String key,@PathVariable Long id){auth.requireAdmin(key);return chat.globalDetail(id);}
    @PostMapping("/global/messages")public Map<String,Object> send(@RequestHeader("Authorization")String key,@RequestBody SocialService.Send body){auth.requireAdmin(key);return chat.sendAdmin(body);}
    @PutMapping("/global/messages/{id}")public Map<String,Object> edit(@RequestHeader("Authorization")String key,@PathVariable Long id,@RequestBody Map<String,String> body){auth.requireAdmin(key);return chat.editGlobal(0L,id,body.get("text"),true);}
    @DeleteMapping("/global/messages/{id}")public Map<String,Object> delete(@RequestHeader("Authorization")String key,@PathVariable Long id){auth.requireAdmin(key);chat.deleteGlobal(0L,id,true);return Map.of("ok",true);}
    @GetMapping("/events")public Map<String,Object> events(@RequestHeader("Authorization")String key,@RequestParam(required=false)Long beforeId){auth.requireAdmin(key);return events.list(0L,beforeId,true);}
    @PostMapping("/events")public Map<String,Object> create(@RequestHeader("Authorization")String key,@RequestBody SocialEventService.Create body){auth.requireAdmin(key);return events.create(0L,body,true);}
    @GetMapping("/events/{id}")public Map<String,Object> detail(@RequestHeader("Authorization")String key,@PathVariable Long id){auth.requireAdmin(key);return events.detail(0L,id);}
    @PostMapping("/events/{id}/finish")public Map<String,Object> finish(@RequestHeader("Authorization")String key,@PathVariable Long id){auth.requireAdmin(key);return events.finish(0L,id,true);}
    @PostMapping("/events/{id}/share")public Map<String,Object> share(@RequestHeader("Authorization")String key,@PathVariable Long id){auth.requireAdmin(key);return events.share(0L,id,true);}
    @PostMapping("/events/test-create") public Map<String,Object> testCreate(@RequestHeader("Authorization")String key,@RequestBody Map<String,Object> body){auth.requireAdmin(key);return events.createTest(((Number)body.get("ownerId")).longValue(),Objects.toString(body.get("title"),""),body.get("maxParticipants")==null?null:((Number)body.get("maxParticipants")).intValue());}
    @GetMapping("/templates")public Map<String,Object> templates(@RequestHeader("Authorization")String key){auth.requireAdmin(key);return events.templates(true);}
    @PostMapping("/templates")public Map<String,Object> template(@RequestHeader("Authorization")String key,@RequestBody Map<String,Object> body){auth.requireAdmin(key);return events.template(null,Objects.toString(body.get("title"),""),!Boolean.FALSE.equals(body.get("active")));}
    @PutMapping("/templates/{id}")public Map<String,Object> template(@RequestHeader("Authorization")String key,@PathVariable Long id,@RequestBody Map<String,Object> body){auth.requireAdmin(key);return events.template(id,Objects.toString(body.get("title"),""),!Boolean.FALSE.equals(body.get("active")));}
}
