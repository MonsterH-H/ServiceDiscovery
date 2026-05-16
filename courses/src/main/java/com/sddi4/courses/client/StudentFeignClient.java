package com.sddi4.courses.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;

// Le "name" correspond exactemement au nom du microservice inscrit sur Eureka
@FeignClient(name = "students", path = "/api/students")
public interface StudentFeignClient {

    // CORRIGÉ : Ajout explicite de "courseId" à l'intérieur de @PathVariable
    @GetMapping("/course/{courseId}")
    List<Object> getStudentsByCourseId(@PathVariable Long courseId);
}