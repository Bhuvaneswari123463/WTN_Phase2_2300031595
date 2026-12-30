package com.wtn.student;
import org.springframework.web.bind.annotation.*; import java.util.*;
@RestController @RequestMapping("/students") public class CourseLookupController {
 private final CourseLookup lookup; public CourseLookupController(CourseLookup l){lookup=l;}
 @GetMapping("/courses") Map<String,Object> courses(){return lookup.courses();}
 @GetMapping("/circuit-state") Map<String,String> state(){return Map.of("state",lookup.state());}
}