package com.wtn.marks;
import org.springframework.stereotype.Service; import org.springframework.web.server.ResponseStatusException; import org.springframework.http.HttpStatus; import java.util.*;
@Service public class MarkService {
 private final MarkRepository repo; public MarkService(MarkRepository r){repo=r;}
 public List<Mark> all(){return repo.findAll();}
 public Mark get(Long id){return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Not found"));}
 public Mark create(Mark e){e.setId(null);return repo.save(e);}
 public Mark update(Long id,Mark e){get(id);e.setId(id);return repo.save(e);}
 public void delete(Long id){repo.delete(get(id));}
}