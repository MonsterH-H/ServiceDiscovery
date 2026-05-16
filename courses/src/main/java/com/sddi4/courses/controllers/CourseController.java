package com.sddi4.courses.controllers;

import com.sddi4.courses.entities.Course;
import com.sddi4.courses.services.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    // 1. Créer un nouveau cours
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Course createCourse(@RequestBody Course course) {
        return courseService.saveCourse(course);
    }

    // 2. Récupérer tous les cours
    @GetMapping
    public List<Course> getAllCourses() {
        return courseService.getAllCourses();
    }

    // 3. Récupérer un cours par son ID
    @GetMapping("/{id}")
    public Course getCourseById(@PathVariable Long id) {
        return courseService.getCourseById(id);
    }

    // 4. Rechercher des cours par mot-clé dans le titre
    @GetMapping("/search")
    public List<Course> searchCourses(@RequestParam String title) {
        return courseService.searchCoursesByTitle(title);
    }

    // 5. Récupérer la liste brute des étudiants inscrits à un cours (via OpenFeign)
    @GetMapping("/{id}/students")
    public List<Object> getStudentsByCourse(@PathVariable Long id) {
        return courseService.getStudentsByCourse(id);
    }

    // 6. Mettre à jour les informations d'un cours
    @PutMapping("/{id}")
    public Course updateCourse(@PathVariable Long id, @RequestBody Course course) {
        return courseService.updateCourse(id, course);
    }

    // 7. Supprimer un cours
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourse(@PathVariable Long id) {
        courseService.deleteCourse(id);
    }
}