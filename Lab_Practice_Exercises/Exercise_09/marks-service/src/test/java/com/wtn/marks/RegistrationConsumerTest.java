package com.wtn.marks;
import org.junit.jupiter.api.Test;import com.fasterxml.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
class RegistrationConsumerTest {
 @Test void consumesRegistrationEvent() throws Exception {
  RegistrationConsumer consumer=new RegistrationConsumer(new ObjectMapper());
  consumer.receive("{\"event\":\"STUDENT_REGISTERED\",\"studentId\":42,\"studentName\":\"Asha\"}");
  assertEquals(1,consumer.notifications().size());assertTrue(consumer.notifications().getFirst().contains("Asha (42)"));
  consumer.receive("{\"event\":\"STUDENT_REGISTERED\",\"studentId\":42,\"studentName\":\"Asha\"}");
  assertEquals(1,consumer.notifications().size());
 }
}
