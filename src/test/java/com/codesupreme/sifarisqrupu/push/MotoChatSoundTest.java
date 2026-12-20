package com.codesupreme.sifarisqrupu.push;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
class MotoChatSoundTest {
 String sound(String app,Map<String,String> data) throws Exception {
  var method=FcmPushService.class.getDeclaredMethod("iosSound",String.class,Map.class);
  method.setAccessible(true);return (String)method.invoke(null,app,data);
 }
 @Test void orderMessagesHaveTheirOwnSoundSeparateFromPersonalChatsAndRideAlerts() throws Exception {
  assertEquals("social_event.caf",sound("ELEHBER",Map.of("scope","social","event","event_created","channel","social_events")));
  assertEquals("moto_chat.caf",sound("ELEHBER",Map.of("scope","social","event","global")));
  assertEquals("moto_chat.caf",sound("ELEHBER",Map.of("scope","mototaxi_chat")));
  assertEquals("moto_chat.caf",sound("ELEHBER",Map.of("scope","social","event","direct")));
  assertEquals("order_chat.caf",sound("ELEHBER",Map.of("scope","social","event","order")));
  assertEquals("notifysound.caf",sound("ELEHBER",Map.of("scope","mototaxi","channel","moto_chat","event","new_order")));
  assertEquals("notifysound.caf",sound("ZAKAZ",Map.of("scope","mototaxi_chat")));
 }
}
