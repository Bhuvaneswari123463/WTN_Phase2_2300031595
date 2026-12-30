package com.wtn.student;
import org.springframework.web.bind.annotation.*; import org.springframework.http.*; import org.springframework.web.bind.MethodArgumentNotValidException; import org.springframework.dao.DataIntegrityViolationException; import java.util.*;
@RestControllerAdvice public class Errors {
 @ExceptionHandler(StudentNotFoundException.class) ResponseEntity<Map<String,String>> missing(Exception e){return response(404,e.getMessage());}
 @ExceptionHandler({DuplicateStudentException.class,DataIntegrityViolationException.class}) ResponseEntity<Map<String,String>> duplicate(Exception e){return response(409,"Duplicate or conflicting record");}
 @ExceptionHandler({InvalidMarksException.class,IllegalArgumentException.class}) ResponseEntity<Map<String,String>> invalid(Exception e){return response(400,e.getMessage());}
 @ExceptionHandler(MethodArgumentNotValidException.class) ResponseEntity<Map<String,String>> fields(MethodArgumentNotValidException e){Map<String,String> body=new LinkedHashMap<>();e.getBindingResult().getFieldErrors().forEach(f->body.put(f.getField(),f.getDefaultMessage()));return ResponseEntity.badRequest().body(body);}
 private ResponseEntity<Map<String,String>> response(int code,String msg){return ResponseEntity.status(code).body(Map.of("error",msg==null?"Invalid request":msg));}
}
