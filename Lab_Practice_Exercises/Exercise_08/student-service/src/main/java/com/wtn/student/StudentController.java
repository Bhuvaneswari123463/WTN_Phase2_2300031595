package com.wtn.student;
import org.springframework.web.bind.annotation.*; import org.springframework.http.*; import jakarta.validation.Valid; import org.springframework.data.domain.Page; import java.util.*;
import io.swagger.v3.oas.annotations.Operation; import io.swagger.v3.oas.annotations.responses.ApiResponse;
@RestController @RequestMapping("/students") @CrossOrigin(origins={"http://localhost:5173","http://localhost:4200"})
public class StudentController {
 private final StudentService service; private final StudentRepository repo; private final RegistrationEvents events;
 public StudentController(StudentService s,StudentRepository r,RegistrationEvents e){service=s;repo=r;events=e;}
 @GetMapping @Operation(summary="List students") public List<Student> list(){return service.all();}
 @GetMapping("/{id}") @Operation(summary="Retrieve a student",responses={@ApiResponse(responseCode="200",description="Found"),@ApiResponse(responseCode="404",description="Missing")}) public Student get(@PathVariable Long id){return service.get(id);}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) @Operation(summary="Register a student",responses={@ApiResponse(responseCode="201",description="Created"),@ApiResponse(responseCode="400",description="Invalid"),@ApiResponse(responseCode="409",description="Duplicate")}) public Student create(@Valid @RequestBody Student s){Student registered=service.create(s);events.publish(registered);return registered;}
 @PutMapping("/{id}") @Operation(summary="Update a student") public Student update(@PathVariable Long id,@Valid @RequestBody Student s){return service.update(id,s);}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) @Operation(summary="Delete a student") public void delete(@PathVariable Long id){service.delete(id);}
 @GetMapping("/page") public Page<Student> page(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="5") int size,@RequestParam(defaultValue="studentName") String sort,@RequestParam(defaultValue="asc") String direction,@RequestParam(required=false) String department){return service.page(page,size,sort,direction,department);}
 @GetMapping("/search") public List<Student> search(@RequestParam String name){return repo.findByStudentNameContainingIgnoreCase(name);}
 @GetMapping("/department/{department}") public List<Student> byDepartment(@PathVariable String department){return repo.findByDepartment(department);}
 @GetMapping("/name/{name}") public List<Student> byName(@PathVariable String name){return repo.findByStudentName(name);}
 @GetMapping("/marks/{minimum}") public List<Student> byMarks(@PathVariable Integer minimum){return repo.findByMarksGreaterThan(minimum);}
 @GetMapping("/achievers") public List<Student> achievers(@RequestParam String department,@RequestParam int minimum){return repo.highAchievers(department,minimum);}
}
