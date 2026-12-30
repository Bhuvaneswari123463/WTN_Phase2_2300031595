package com.wtn.student;
import org.springframework.beans.factory.annotation.Value; import org.springframework.kafka.core.KafkaTemplate; import org.springframework.stereotype.Service; import com.fasterxml.jackson.databind.ObjectMapper; import java.util.Map;
@Service public class RegistrationEvents {
 private final KafkaTemplate<String,String> kafka; private final ObjectMapper json; private final boolean enabled;
 public RegistrationEvents(KafkaTemplate<String,String> k,ObjectMapper j,@Value("${app.kafka.enabled:false}") boolean e){kafka=k;json=j;enabled=e;}
 public void publish(Student s){if(!enabled)return;try{String event=json.writeValueAsString(Map.of("event","STUDENT_REGISTERED","studentId",s.getStudentId(),"studentName",s.getStudentName()));kafka.send("student-events",s.getStudentId().toString(),event).whenComplete((r,e)->{if(e!=null)System.err.println("Failed to publish registration: "+e.getMessage());});}catch(Exception e){throw new IllegalStateException("Could not encode event",e);}}
}