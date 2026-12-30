package com.wtn.courses;
import org.springframework.web.bind.annotation.*; import jakarta.validation.Valid; import org.springframework.http.HttpStatus; import java.util.*;
@RestController @RequestMapping("/courses") @CrossOrigin(origins={"http://localhost:5173","http://localhost:4200"}) public class CourseController {
 private final CourseService service; public CourseController(CourseService s){service=s;}
 @GetMapping List<Course> list(){return service.all();}
 @GetMapping("/{id}") Course get(@PathVariable Long id){return service.get(id);}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) Course create(@Valid @RequestBody Course e){return service.create(e);}
 @PutMapping("/{id}") Course update(@PathVariable Long id,@Valid @RequestBody Course e){return service.update(id,e);}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void delete(@PathVariable Long id){service.delete(id);}
}