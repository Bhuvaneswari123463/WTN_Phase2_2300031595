package com.wtn.student;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import org.springframework.data.domain.*; import java.util.*;
@Service public class StudentService {
 private final StudentRepository repo;
 public StudentService(StudentRepository repo){this.repo=repo;}
 public List<Student> all(){return repo.findAll();}
 public Student get(Long id){return repo.findById(id).orElseThrow(()->new StudentNotFoundException("Student "+id+" not found"));}
 private void validate(Student s,Long id){if(s.getMarks()==null||s.getMarks()<0||s.getMarks()>100)throw new InvalidMarksException("Marks must be 0–100");
  repo.findByEmail(s.getEmail()).ifPresent(other->{if(!Objects.equals(other.getStudentId(),id))throw new DuplicateStudentException("Email already exists");});
 }
 @Transactional public synchronized Student create(Student s){if(s.getStudentId()==null) s.setStudentId(repo.maxId()+1);if(repo.existsById(s.getStudentId()))throw new DuplicateStudentException("Student ID already exists"); validate(s,null);return repo.save(s);}
 @Transactional public Student update(Long id,Student next){Student s=get(id); validate(next,id); s.setStudentName(next.getStudentName());s.setEmail(next.getEmail());s.setDepartment(next.getDepartment());s.setMarks(next.getMarks()); return repo.save(s);}
 @Transactional public void delete(Long id){repo.delete(get(id));}
 public Page<Student> page(int page,int size,String field,String direction,String dept){if(!Set.of("studentId","studentName","marks","department").contains(field))throw new IllegalArgumentException("Unsupported sort field");Pageable p=PageRequest.of(page,size,Sort.by(Sort.Direction.fromString(direction),field));return dept==null?repo.findAll(p):repo.findByDepartment(dept,p);}
}
