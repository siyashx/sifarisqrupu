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
  var guard=new UserCredentialGuard(repo,userAuth,adminAuth);
  var service=new UserServiceImpl(repo,new ModelMapper(),mock(AdminVerificationPushService.class));
  var mvc=MockMvcBuilders.standaloneSetup(new UserController(repo,service,guard)).build();
  mvc.perform(put("/api/v5/user/7").contentType(MediaType.APPLICATION_JSON).content("{\"isDisable\":false,\"disableExpiryDate\":\"\"}")).andExpect(status().isOk());
  assertEquals(false,user.getIsDisable());assertEquals("",user.getDisableExpiryDate());
  mvc.perform(put("/api/v5/user/7").contentType(MediaType.APPLICATION_JSON).content("{\"isWriteDisable\":false,\"disableWriteExpiryDate\":\"\"}")).andExpect(status().isOk());
  assertEquals(false,user.getIsWriteDisable());assertEquals("",user.getDisableWriteExpiryDate());
  mvc.perform(put("/api/v5/user/7").contentType(MediaType.APPLICATION_JSON).content("{\"isDisable\":true,\"disableExpiryDate\":\"2099-01-01 00:00:00\",\"isWriteDisable\":true,\"disableWriteExpiryDate\":\"2099-01-01 00:00:00\"}")).andExpect(status().isOk());
  assertEquals(true,user.getIsDisable());assertEquals(true,user.getIsWriteDisable());
 }
}
