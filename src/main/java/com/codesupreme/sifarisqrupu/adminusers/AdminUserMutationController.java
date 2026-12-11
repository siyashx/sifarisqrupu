package com.codesupreme.sifarisqrupu.adminusers;
import com.codesupreme.sifarisqrupu.dto.user.UserDto;
import com.codesupreme.sifarisqrupu.push.AdminPushAuth;
import com.codesupreme.sifarisqrupu.service.impl.user.UserServiceImpl;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
@RestController @RequestMapping("/api/v5/push/admin/users")
public class AdminUserMutationController {
 private final AdminPushAuth auth;private final UserServiceImpl users;
 public AdminUserMutationController(AdminPushAuth auth,UserServiceImpl users){this.auth=auth;this.users=users;}
 @GetMapping("/{id}") public UserDto get(@RequestHeader("Authorization")String key,@PathVariable Long id){auth.requireAdmin(key);var user=users.getUserById(id);if(user==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND);return user;}
 @PutMapping("/{id}") public UserDto update(@RequestHeader("Authorization")String key,@PathVariable Long id,@RequestBody UserDto body){auth.requireAdmin(key);var user=users.updateUser(id,body);if(user==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND);return user;}
 @DeleteMapping("/{id}") public Map<String,Object> delete(@RequestHeader("Authorization")String key,@PathVariable Long id){auth.requireAdmin(key);users.deleteUserById(id);return Map.of("ok",true);}
}
