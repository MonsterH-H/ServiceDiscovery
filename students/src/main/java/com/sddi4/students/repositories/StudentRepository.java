package com.sddi4.students.repositories;

import com.sddi4.students.entities.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {
    // Recherche par email exact
    Optional<Student> findByEmail(String email);

    // Recherche par nom de famille
    List<Student> findByLastNameIgnoreCase(String lastName);

    List<Student> findByCourseId(Long courseId);
}

