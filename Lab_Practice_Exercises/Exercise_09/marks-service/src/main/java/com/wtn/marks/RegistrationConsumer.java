package com.wtn.marks;
import org.springframework.kafka.annotation.KafkaListener; import org.springframework.stereotype.Component; import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty; import java.util.*; import java.util.concurrent.ConcurrentHashMap; import org.springframework.web.bind.annotation.*; import com.fasterxml.jackson.databind.*;
@Component @ConditionalOnProperty(name="app.kafka.enabled",havingValue="true")
public class RegistrationConsumer {
 private final Map<Long,String> notifications=new ConcurrentHashMap<>();private final ObjectMapper json;
 public RegistrationConsumer(ObjectMapper j){json=j;}
 @KafkaListener(topics="student-events",groupId="marks-service") public void receive(String event) throws Exception{JsonNode n=json.readTree(event);if("STUDENT_REGISTERED".equals(n.path("event").asText())){long id=n.path("studentId").asLong();String msg="New student "+n.path("studentName").asText()+" ("+id+") registered; ready for marks.";notifications.put(id,msg);System.out.println(msg);}}
 public List<String> notifications(){return List.copyOf(notifications.values());}
}