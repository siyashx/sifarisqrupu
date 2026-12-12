package com.codesupreme.sifarisqrupu.social;
import com.codesupreme.sifarisqrupu.dto.user.UserDto;
import com.codesupreme.sifarisqrupu.dto.admin.AdminDto;
import com.codesupreme.sifarisqrupu.model.user.User;
import com.codesupreme.sifarisqrupu.model.admin.Admin;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class LegacyCredentialBoundaryTest {
 @Test void legacyUserAndAdminPasswordFieldsRemainReadableAndWritable()throws Exception{
  var json=new ObjectMapper();var u=new UserDto();u.setPassword("secret");var a=new AdminDto();a.setPassword("secret");var entity=User.builder().password("secret").build();var admin=Admin.builder().password("secret").build();
  for(Object value:List.of(u,a,entity,admin))assertEquals("secret",json.readTree(json.writeValueAsString(value)).get("password").asText());
  assertEquals("new",json.readValue("{\"password\":\"new\"}",UserDto.class).getPassword());
 }
}
