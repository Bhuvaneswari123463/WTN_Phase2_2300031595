package com.wtn.student;
import org.springframework.cloud.openfeign.FeignClient; import org.springframework.web.bind.annotation.GetMapping; import java.util.*;
@FeignClient(name="course-service",url="${course.service.url:}") public interface CourseClient { @GetMapping("/courses") List<Map<String,Object>> list(); }
