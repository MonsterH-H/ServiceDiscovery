Voici le guide ultime et absolu de ton architecture. C’est la fusion parfaite entre les **concepts théoriques** et le **code exact** mis en place pour interconnecter tes entités à travers le réseau via Eureka et OpenFeign.

---

## 🗺️ 1. La cartographie des liaisons : Du Physique au Logique

Dans une architecture monolithique classique, pour lier un étudiant à un cours, on crée une clé étrangère physique en SQL (`course_id`) avec une contrainte `@ManyToOne` ou `@OneToMany` en Java.

En **microservices**, c'est interdit car les bases de données sont physiquement isolées. La liaison devient une **liaison logique par ID** :

```
BASE : courses_db (Port 8082)            BASE : students_db (Port 8081)
┌───────────────────────────┐            ┌───────────────────────────┐
│       TABLE COURSES       │            │      TABLE STUDENTS       │
├───────────────────────────┤            ├───────────────────────────┤
│  id : 1                   │            │  id : 12                  │
│  title : "Microservices"  │ ◄──────────┼  course_id : 1  (Clé log) │
└───────────────────────────┘            └───────────────────────────┘
                                         L'étudiant stocke juste le numéro 
                                         du cours, sans contrainte SQL.

```

---

## 📡 2. Le Serveur Eureka (L'Annuaire Central)

Il n'a pas de base de données, pas d'entités, pas de services métiers. Son unique but est d'écouter le réseau sur son port (`8761`) et de lister qui est en ligne.

### La Classe Principale (`DiscoveryServerApplication.java`)

```java
package com.sddi4.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@SpringBootApplication
@EnableEurekaServer // Transforme cette application Spring Boot en serveur d'annuaire
public class DiscoveryServerApplication {
    public static void main(String[] args) {
        SpringApplication.run(DiscoveryServerApplication.class, args);
    }
}

```

### La Configuration (`application.yml`)

```yaml
server:
  port: 8761

eureka:
  client:
    register-with-eureka: false # Il est le serveur, il ne doit pas s'auto-enregistrer
    fetch-registry: false       # Il n'a pas besoin de télécharger l'annuaire d'un autre

```

---

## 🎓 3. Le Microservice `students` (Le Fournisseur de Données)

Ce service est autonome. Il gère ses étudiants et expose une méthode pour que le service `courses` puisse lui demander : *"Donne-moi les étudiants qui ont le `courseId` numéro X"*.

### L'Entité (`Student.java`)

On y déclare la variable `courseId` comme un simple champ numérique (`Long`), sans annotation JPA de relation (`@ManyToOne`).

```java
package com.sddi4.students.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "students")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Student {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    
    private Long courseId; // Liaison logique vers le microservice Courses
}

```

### Le Repository (`StudentRepository.java`)

On ajoute une méthode personnalisée pour pouvoir filtrer les étudiants par cours en SQL.

```java
package com.sddi4.students.repositories;

import com.sddi4.students.entities.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StudentRepository extends JpaRepository<Student, Long> {
    List<Student> findByCourseId(Long courseId); // Cherche tous les élèves d'un cours
}

```

### Le Controller (`StudentController.java`)

Il expose l'URL que le client OpenFeign va venir requêter à distance.

```java
package com.sddi4.students.controllers;

import com.sddi4.students.entities.Student;
import com.sddi4.students.repositories.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentRepository studentRepository;

    // Cet endpoint va être ciblé par le microservice courses via OpenFeign
    @GetMapping("/course/{courseId}")
    public List<Student> getStudentsByCourseId(@PathVariable Long courseId) {
        return studentRepository.findByCourseId(courseId);
    }
}

```

### La Configuration (`application.properties`)

C'est ici qu'on définit l'identité du service sur Eureka.

```properties
server.port=8081
spring.application.name=students

# Connexion BDD
spring.datasource.url=jdbc:postgresql://localhost:5432/students_db
spring.datasource.username=handy
spring.datasource.password=handy2026
spring.jpa.hibernate.ddl-auto=update

# Connexion à l'annuaire
eureka.client.service-url.defaultZone=http://localhost:8761/eureka/

```

---

## 📚 4. Le Microservice `courses` (Le Consommateur / Client Feign)

C’est le cœur de la communication inter-service. Il possède ses cours et utilise **OpenFeign** pour appeler le service `students`.

### La Classe Principale (`CourseApplication.java`)

```java
package com.sddi4.courses;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients // OBLIGATOIRE : Dit à Spring d'activer l'analyse des interfaces @FeignClient
public class CourseApplication {
    public static void main(String[] args) {
        SpringApplication.run(CourseApplication.class, args);
    }
}

```

### L'Entité (`Course.java`)

```java
package com.sddi4.courses.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "courses")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String description;
    private Integer durationHours;
}

```

### Le Client OpenFeign (`StudentFeignClient.java`)

C'est l'outil de liaison. Cette interface n'a pas de code d'implémentation, Spring Cloud s'en charge.

```java
package com.sddi4.courses.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;

// name = l'identifiant exact déclaré dans le application.properties de l'autre service
// path = le préfixe de route du contrôleur de l'autre service
@FeignClient(name = "students", path = "/api/students")
public interface StudentFeignClient {

    // On reproduit exactement la signature de la méthode du StudentController distant
    @GetMapping("/course/{courseId}")
    List<Object> getStudentsByCourseId(@PathVariable("courseId") Long courseId); 
}

```

### Le Service Métier (`CourseService.java`)

C’est lui qui fait la "glue" : il valide le cours localement, puis passe le relai au client Feign pour traverser le réseau.

```java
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
    private final StudentFeignClient studentFeignClient; // Injection du client Feign

    public Course getCourseById(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Cours introuvable avec l'ID : " + id));
    }

    public List<Object> getStudentsByCourse(Long id) {
        // Étape 1 : On sécurise en vérifiant en BDD locale si le cours existe
        getCourseById(id);
        
        // Étape 2 : On passe le coup de fil réseau au microservice 'students' via Feign
        return studentFeignClient.getStudentsByCourseId(id);
    }
}

```

### Le Controller (`CourseController.java`)

```java
package com.sddi4.courses.controllers;

import com.sddi4.courses.services.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    // L'endpoint final pour tester la communication
    @GetMapping("/{id}/students")
    public List<Object> getStudentsByCourse(@PathVariable Long id) {
        return courseService.getStudentsByCourse(id);
    }
}

```

### La Configuration (`application.properties`)

```properties
server.port=8082
spring.application.name=course-service

# Connexion BDD
spring.datasource.url=jdbc:postgresql://localhost:5432/courses_db
spring.datasource.username=handy
spring.datasource.password=handy2026
spring.jpa.hibernate.ddl-auto=update

# Liaison à l'annuaire Eureka
eureka.client.service-url.defaultZone=http://localhost:8761/eureka/

```

---

## ⚡ 5. Synthèse Graphique de la Requête Finale

Quand tu exécutes le test `GET /api/courses/1/students` :

```
[Navigateur / Postman]
       │
       ▼ (HTTP)
[CourseController (8082)] ──> Demande au [CourseService]
                                             │
                                             ▼
                                  [StudentFeignClient]
                                             │
                       Demande l'adresse     ▼
                       de "students" ┌───────────────┐
                       ─────────────►│ EUREKA SERVER │ (Port 8761)
                       ◄──────────── └───────────────┘
                        "C'est le port 8081 !"
                                             │
                                             ▼ (Appel HTTP masqué par Feign)
                                  [StudentController (8081)]
                                             │
                                             ▼ (SQL)
                                    [BDD students_db]

```

Grâce à cette organisation, tes entités restent découplées au niveau du stockage, mais connectées de manière dynamique et performante à l'exécution.