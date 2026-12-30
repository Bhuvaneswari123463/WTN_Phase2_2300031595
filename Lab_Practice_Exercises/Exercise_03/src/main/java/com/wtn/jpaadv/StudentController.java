package com.wtn.jpaadv;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/students")
public class StudentController {

    private final StudentRepository studentRepository;

    public StudentController(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    /**
     * Pagination, sorting by studentName or marks, and optional department filter.
     */
    @GetMapping("/page")
    public Page<Student> getStudentsPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "studentName") String sortBy,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(required = false) String department) {
        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
        PageRequest pageable = PageRequest.of(page, size, sort);
        if (department != null && !department.isBlank()) {
            return studentRepository.findByDepartment(department, pageable);
        }
        return studentRepository.findAll(pageable);
    }

    @GetMapping("/achievers")
    public List<Student> getHighAchievers(@RequestParam String department, @RequestParam int minMarks) {
        return studentRepository.findHighAchievers(department, minMarks);
    }
}
