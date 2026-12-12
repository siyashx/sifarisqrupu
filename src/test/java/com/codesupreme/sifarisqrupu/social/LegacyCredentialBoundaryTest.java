package com.codesupreme.sifarisqrupu.social;
import com.codesupreme.sifarisqrupu.dto.user.UserDto;
import com.codesupreme.sifarisqrupu.dto.admin.AdminDto;
import com.codesupreme.sifarisqrupu.model.user.User;
import com.codesupreme.sifarisqrupu.model.admin.Admin;
import com.codesupreme.sifarisqrupu.dao.user.UserRepository;
import com.codesupreme.sifarisqrupu.push.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;
class LegacyCredentialBoundaryTest {
 @Test void legacyUserAndAdminPasswordFieldsRemainReadableAndWritable()throws Exception{
  var json=new ObjectMapper();var u=new UserDto();u.setPassword("secret");var a=new AdminDto();a.setPassword("secret");var entity=User.builder().password("secret").build();var admin=Admin.builder().password("secret").build();
  for(Object value:List.of(u,a,entity,admin))assertEquals("secret",json.readTree(json.writeValueAsString(value)).get("password").asText());
  assertEquals("new",json.readValue("{\"password\":\"new\"}",UserDto.class).getPassword());
 }
 @Test void strangerCannotResetAUsersPasswordOrPhoneWhileLegacyNonCredentialPatchesRemainCompatible(){
  var repo=mock(UserRepository.class);when(repo.findById(7L)).thenReturn(Optional.of(User.builder().id(7L).password("old").phoneNumber("0501234567").build()));
  var userAuth=mock(PushAuth.class);var adminAuth=mock(AdminPushAuth.class);
  when(userAuth.requireUser(any())).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED));
  when(adminAuth.requireAdmin(any())).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED));
  var guard=new UserCredentialGuard(repo,userAuth,adminAuth);var patch=new UserDto();patch.setCurrentLocation(List.of("40.4","49.8"));assertDoesNotThrow(()->guard.update(null,7L,patch));
  patch.setPassword("stolen");assertThrows(org.springframework.web.server.ResponseStatusException.class,()->guard.update(null,7L,patch));patch.setPassword(null);patch.setPhoneNumber("0551111111");assertThrows(org.springframework.web.server.ResponseStatusException.class,()->guard.update(null,7L,patch));
  doReturn(User.builder().id(7L).build()).when(userAuth).requireUser("Basic self");assertDoesNotThrow(()->guard.update("Basic self",7L,patch));
  doReturn(User.builder().id(8L).build()).when(userAuth).requireUser("Basic stranger");assertThrows(org.springframework.web.server.ResponseStatusException.class,()->guard.update("Basic stranger",7L,patch));
 }
 @Test void legacyPatchesCannotLiftModerationWithoutAdminCredentials(){
  var repo=mock(UserRepository.class);when(repo.findById(7L)).thenReturn(Optional.of(User.builder().id(7L).isDisable(true).isWriteDisable(true).build()));
  var userAuth=mock(PushAuth.class);var adminAuth=mock(AdminPushAuth.class);
  when(adminAuth.requireAdmin(any())).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED));
  when(userAuth.requireUser(any())).thenReturn(User.builder().id(7L).build());
  var guard=new UserCredentialGuard(repo,userAuth,adminAuth);
  for(var json:List.of("{\"isDisable\":false}","{\"isWriteDisable\":false}","{\"disableExpiryDate\":\"2020-01-01 00:00:00\"}","{\"disableWriteExpiryDate\":\"2020-01-01 00:00:00\"}")){
   try{var patch=new ObjectMapper().readValue(json,UserDto.class);assertThrows(org.springframework.web.server.ResponseStatusException.class,()->guard.update("Basic self",7L,patch));}catch(java.io.IOException e){throw new RuntimeException(e);}
  }
  var location=new UserDto();location.setCurrentLocation(List.of("40.4","49.8"));assertDoesNotThrow(()->guard.update(null,7L,location));
 }

 @Test void onlyServerVerifiedExpiredBlocksCanBeClearedByLegacyClients(){
  var repo=mock(UserRepository.class);var user=User.builder().id(7L).isDisable(true).disableExpiryDate("2020-01-01 00:00:00").build();when(repo.findById(7L)).thenReturn(Optional.of(user));
  var adminAuth=mock(AdminPushAuth.class);when(adminAuth.requireAdmin(any())).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED));
  var guard=new UserCredentialGuard(repo,mock(PushAuth.class),adminAuth);var patch=new UserDto();patch.setIsDisable(false);patch.setDisableExpiryDate("");
  assertDoesNotThrow(()->guard.update(null,7L,patch));user.setDisableExpiryDate("2099-01-01 00:00:00");assertThrows(org.springframework.web.server.ResponseStatusException.class,()->guard.update(null,7L,patch));
 }

 @Test void strangersCannotImpersonateGlobalChatProfilesThroughLegacyUpdates(){
  var repo=mock(UserRepository.class);when(repo.findById(7L)).thenReturn(Optional.of(User.builder().id(7L).name("Real person").build()));
  var userAuth=mock(PushAuth.class);var adminAuth=mock(AdminPushAuth.class);when(userAuth.requireUser(any())).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED));when(adminAuth.requireAdmin(any())).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED));
  var guard=new UserCredentialGuard(repo,userAuth,adminAuth);
  for(var json:List.of("{\"name\":\"Impersonator\"}","{\"identifyPhoto\":[\"https://i.ibb.co/fake.jpg\"]}","{\"userType\":\"courier\"}")){
   try{var patch=new ObjectMapper().readValue(json,UserDto.class);assertThrows(org.springframework.web.server.ResponseStatusException.class,()->guard.update(null,7L,patch));}catch(java.io.IOException e){throw new RuntimeException(e);}
  }
 }

 @Test void authenticatedOwnerCanCloseOwnAccountButCannotReopenIt(){
  var repo=mock(UserRepository.class);var user=User.builder().id(7L).isDisable(false).build();when(repo.findById(7L)).thenReturn(Optional.of(user));
  var userAuth=mock(PushAuth.class);when(userAuth.requireUser("Basic self")).thenReturn(user);var adminAuth=mock(AdminPushAuth.class);when(adminAuth.requireAdmin(any())).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED));
  var guard=new UserCredentialGuard(repo,userAuth,adminAuth);var patch=new UserDto();patch.setIsDisable(true);assertDoesNotThrow(()->guard.update("Basic self",7L,patch));
  user.setIsDisable(true);patch.setIsDisable(false);assertThrows(org.springframework.web.server.ResponseStatusException.class,()->guard.update("Basic self",7L,patch));
 }

}
