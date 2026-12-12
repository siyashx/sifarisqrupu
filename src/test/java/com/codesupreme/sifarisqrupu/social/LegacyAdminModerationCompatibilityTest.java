package com.codesupreme.sifarisqrupu.social;

import com.codesupreme.sifarisqrupu.api.user.controller.UserController;
import com.codesupreme.sifarisqrupu.dao.user.UserRepository;
import com.codesupreme.sifarisqrupu.model.user.User;
import com.codesupreme.sifarisqrupu.push.*;
import com.codesupreme.sifarisqrupu.service.impl.user.UserServiceImpl;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LegacyAdminModerationCompatibilityTest {
 @Test void oldAdminCanUnblockAndReblockAccountAndWritingWithoutNewHeaders()throws Exception{
  var repo=mock(UserRepository.class);
  var user=User.builder().id(7L).name("Fixture").password("fixture").isDisable(true).disableExpiryDate("2099-01-01 00:00:00").isWriteDisable(true).disableWriteExpiryDate("2099-01-01 00:00:00").build();
  when(repo.findById(7L)).thenReturn(Optional.of(user));when(repo.save(any(User.class))).thenAnswer(i->i.getArgument(0));
  var userAuth=mock(PushAuth.class);var adminAuth=mock(AdminPushAuth.class);
  when(adminAuth.requireAdmin(any())).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED));
  var service=new UserServiceImpl(repo,new ModelMapper(),mock(AdminVerificationPushService.class));
  var mvc=MockMvcBuilders.standaloneSetup(new UserController(repo,service)).build();
  mvc.perform(put("/api/v5/user/7").contentType(MediaType.APPLICATION_JSON).content("{\"isDisable\":false,\"disableExpiryDate\":\"\"}")).andExpect(status().isOk());
  assertEquals(false,user.getIsDisable());assertEquals("",user.getDisableExpiryDate());
  mvc.perform(put("/api/v5/user/7").contentType(MediaType.APPLICATION_JSON).content("{\"isWriteDisable\":false,\"disableWriteExpiryDate\":\"\"}")).andExpect(status().isOk());
  assertEquals(false,user.getIsWriteDisable());assertEquals("",user.getDisableWriteExpiryDate());
  mvc.perform(put("/api/v5/user/7").contentType(MediaType.APPLICATION_JSON).content("{\"isDisable\":true,\"disableExpiryDate\":\"2099-01-01 00:00:00\",\"isWriteDisable\":true,\"disableWriteExpiryDate\":\"2099-01-01 00:00:00\"}")).andExpect(status().isOk());
  assertEquals(true,user.getIsDisable());assertEquals(true,user.getIsWriteDisable());
 }
 private record Fixture(User user,UserRepository repo,org.springframework.test.web.servlet.MockMvc mvc){}
 private Fixture fixture(){
  var repo=mock(UserRepository.class);var user=User.builder().id(7L).name("Fixture").phoneNumber("0501234567").password("fixture").userType("customer").courierStatus("accept").identifyPhoto(java.util.List.of("https://i.ibb.co/profile.jpg","https://i.ibb.co/doc1.jpg","https://i.ibb.co/doc2.jpg")).build();
  when(repo.findById(7L)).thenReturn(Optional.of(user));when(repo.save(any(User.class))).thenAnswer(i->i.getArgument(0));
  var ua=mock(PushAuth.class);var aa=mock(AdminPushAuth.class);when(ua.requireUser(any())).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED));when(aa.requireAdmin(any())).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED));
  var service=new UserServiceImpl(repo,new ModelMapper(),mock(AdminVerificationPushService.class));
  return new Fixture(user,repo,MockMvcBuilders.standaloneSetup(new UserController(repo,service)).build());
 }
 @Test void legacyAdminCanResetVerificationDocumentsAndStatusWithoutAuthorization()throws Exception{
  var f=fixture();f.mvc.perform(put("/api/v5/user/7").contentType(MediaType.APPLICATION_JSON).content("{\"identifyPhoto\":[],\"courierStatus\":\"\"}")).andExpect(status().isOk());
  assertTrue(f.user.getIdentifyPhoto().isEmpty());assertEquals("",f.user.getCourierStatus());assertEquals("fixture",f.user.getPassword());
 }
 @Test void legacyAdminCanEditProfileCredentialsRoleAndReviewStatus()throws Exception{
  var f=fixture();f.mvc.perform(put("/api/v5/user/7").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Updated fixture\",\"phoneNumber\":\"0551234567\",\"password\":\"changed\",\"userType\":\"moto_courier\",\"identifyPhoto\":[\"https://i.ibb.co/new.jpg\"]}")).andExpect(status().isOk());
  assertEquals("Updated fixture",f.user.getName());assertEquals("0551234567",f.user.getPhoneNumber());assertEquals("changed",f.user.getPassword());assertEquals("moto_courier",f.user.getUserType());
  for(String value:java.util.List.of("accept","decline")){f.mvc.perform(put("/api/v5/user/7").contentType(MediaType.APPLICATION_JSON).content("{\"courierStatus\":\""+value+"\"}")).andExpect(status().isOk());assertEquals(value,f.user.getCourierStatus());}
 }
 @Test void legacyAdminCanDeleteUserWithoutAuthorization()throws Exception{
  var f=fixture();f.mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/v5/user/7")).andExpect(status().isOk());verify(f.repo).deleteById(7L);
 }
 @Test void legacyUserCreationKeepsExistingIdHandling()throws Exception{
  var f=fixture();f.mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v5/user").contentType(MediaType.APPLICATION_JSON).content("{\"id\":99,\"name\":\"Created fixture\",\"phoneNumber\":\"0550000000\",\"password\":\"fixture\"}")).andExpect(status().isOk());
 }
 @Test void legacyAdminAccountCreateAndEditDoNotRequireNewHeaders()throws Exception{
  var repo=mock(com.codesupreme.sifarisqrupu.dao.admin.AdminRepository.class);var account=com.codesupreme.sifarisqrupu.model.admin.Admin.builder().id(9L).name("Fixture admin").password("fixture").build();when(repo.findById(9L)).thenReturn(Optional.of(account));when(repo.save(any(com.codesupreme.sifarisqrupu.model.admin.Admin.class))).thenAnswer(i->i.getArgument(0));
  var auth=mock(AdminPushAuth.class);when(auth.requireAdmin(any())).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.UNAUTHORIZED));
  var svc=new com.codesupreme.sifarisqrupu.service.impl.admin.AdminServiceImpl(repo,new ModelMapper());var mvc=MockMvcBuilders.standaloneSetup(new com.codesupreme.sifarisqrupu.api.admin.controller.AdminController(svc)).build();
  mvc.perform(put("/api/v5/admin/9").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Updated admin\"}")).andExpect(status().isOk());assertEquals("Updated admin",account.getName());
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v5/admin").contentType(MediaType.APPLICATION_JSON).content("{\"id\":10,\"name\":\"Created admin\",\"password\":\"fixture\"}")).andExpect(status().isOk());
 }

}
