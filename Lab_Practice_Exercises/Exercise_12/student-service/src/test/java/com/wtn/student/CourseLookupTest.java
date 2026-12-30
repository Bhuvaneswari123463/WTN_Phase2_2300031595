package com.wtn.student;
import io.github.resilience4j.circuitbreaker.*;import org.junit.jupiter.api.Test;import java.util.*;import java.time.Duration;import static org.junit.jupiter.api.Assertions.*;
class CourseLookupTest {
 @Test void circuitOpensThenRecovers() throws Exception {
  var config=CircuitBreakerConfig.custom().slidingWindowSize(2).minimumNumberOfCalls(2).failureRateThreshold(50).waitDurationInOpenState(Duration.ofMillis(50)).permittedNumberOfCallsInHalfOpenState(2).build();
  var registry=CircuitBreakerRegistry.of(config);
  boolean[] fail={true};CourseClient client=()->{if(fail[0])throw new IllegalStateException("Unavailable");return List.of(Map.of("name","Java"));};
  var lookup=new CourseLookup(client,registry);
  assertEquals("CLOSED",lookup.state());assertEquals(false,lookup.courses().get("available"));assertEquals(false,lookup.courses().get("available"));assertEquals("OPEN",lookup.state());
  Thread.sleep(100);fail[0]=false;assertEquals(true,lookup.courses().get("available"));assertEquals("HALF_OPEN",lookup.state());assertEquals(true,lookup.courses().get("available"));assertEquals("CLOSED",lookup.state());
 }
}
