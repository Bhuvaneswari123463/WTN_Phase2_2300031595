package com.wtn.courses;
import org.springframework.stereotype.Service; import org.springframework.web.server.ResponseStatusException; import org.springframework.http.HttpStatus; import java.util.*;
@Service public class CourseService {
 private final CourseRepository repo; public CourseService(CourseRepository r){repo=r;}
 public List<Course> all(){return repo.findAll();}
 public Course get(Long id){return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Not found"));}
 public Course create(Course e){e.setId(null);return repo.save(e);}
 public Course update(Long id,Course e){get(id);e.setId(id);return repo.save(e);}
 public void delete(Long id){repo.delete(get(id));}
}