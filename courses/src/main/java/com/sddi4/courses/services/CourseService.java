package com.sddi4.courses.services;

import com.sddi4.courses.client.StudentFeignClient;
import com.sddi4.courses.entities.Course;
import com.sddi4.courses.repositories.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseService {

    private final CourseRepository courseRepository;
    private final StudentFeignClient studentFeignClient;

    public Course saveCourse(Course course) {
        return courseRepository.save(course);
    }

    public List<Course> getAllCourses() {
        return courseRepository.findAll();
    }

    // AJOUTÉ : Cette méthode fait maintenant le pont entre le Controller et le Repository
    public List<Course> searchCoursesByTitle(String title) {
        return courseRepository.findByTitleContainingIgnoreCase(title);
    }

    public List<Object> getStudentsByCourse(Long id) {
        return getStudentsEnrolledInCourse(id);
    }

    public Course getCourseById(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cours introuvable avec l'ID : " + id));
    }

    public List<Object> getStudentsEnrolledInCourse(Long courseId) {
        getCourseById(courseId);
        return studentFeignClient.getStudentsByCourseId(courseId);
    }

    public Course updateCourse(Long id, Course courseDetails) {
        Course course = getCourseById(id);
        course.setTitle(courseDetails.getTitle());
        course.setDescription(courseDetails.getDescription());
        course.setDurationHours(courseDetails.getDurationHours());
        return courseRepository.save(course);
    }

    public void deleteCourse(Long id) {
        Course course = getCourseById(id);
        courseRepository.delete(course);
    }
}