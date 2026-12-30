package com.wtn.marks;
import org.springframework.web.bind.annotation.*; import org.springframework.beans.factory.ObjectProvider; import java.util.*;
@RestController public class NotificationController {
 private final ObjectProvider<RegistrationConsumer> consumer; public NotificationController(ObjectProvider<RegistrationConsumer> c){consumer=c;}
 @GetMapping("/marks/notifications") List<String> notifications(){RegistrationConsumer c=consumer.getIfAvailable();return c==null?List.of():c.notifications();}
}