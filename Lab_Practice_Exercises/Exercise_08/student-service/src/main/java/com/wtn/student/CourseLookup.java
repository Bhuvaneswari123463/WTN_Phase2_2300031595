package com.wtn.student;
import org.springframework.stereotype.Service; import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry; import java.util.*;
@Service public class CourseLookup {
 private final CourseClient client;private final CircuitBreakerRegistry registry;
 public CourseLookup(CourseClient c,CircuitBreakerRegistry r){client=c;registry=r;}
 public Map<String,Object> courses(){try{return Map.of("available",true,"courses",registry.circuitBreaker("courses").executeSupplier(client::list));}catch(Exception ex){return Map.of("available",false,"courses",List.of(),"message","Course service temporarily unavailable");}}
 public String state(){return registry.circuitBreaker("courses").getState().name();}
}