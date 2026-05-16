package com.sddi4.courses.repositories;

import com.sddi4.courses.entities.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {
    // Recherche de cours contenant un mot-clé dans le titre (ex: "Java")
    List<Course> findByTitleContainingIgnoreCase(String keyword);
}