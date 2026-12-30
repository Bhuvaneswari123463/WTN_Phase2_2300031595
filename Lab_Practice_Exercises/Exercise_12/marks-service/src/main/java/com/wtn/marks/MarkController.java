package com.wtn.marks;
import org.springframework.web.bind.annotation.*; import jakarta.validation.Valid; import org.springframework.http.HttpStatus; import java.util.*;
@RestController @RequestMapping("/marks") @CrossOrigin(origins={"http://localhost:5173","http://localhost:4200"}) public class MarkController {
 private final MarkService service; public MarkController(MarkService s){service=s;}
 @GetMapping List<Mark> list(){return service.all();}
 @GetMapping("/{id}") Mark get(@PathVariable Long id){return service.get(id);}
 @PostMapping @ResponseStatus(HttpStatus.CREATED) Mark create(@Valid @RequestBody Mark e){return service.create(e);}
 @PutMapping("/{id}") Mark update(@PathVariable Long id,@Valid @RequestBody Mark e){return service.update(id,e);}
 @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void delete(@PathVariable Long id){service.delete(id);}
}