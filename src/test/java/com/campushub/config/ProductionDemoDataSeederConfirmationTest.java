package com.campushub.config;

import com.campushub.course.repository.CourseRepository;
import com.campushub.professor.repository.ProfessorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:production_demo_seed_confirmation;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "app.cors.allowed-origins=http://localhost:3000",
        "app.jwt.secret=4a9f2b6d8c1e5f7a9b3d6e8f1c2a4b6d8e0f2a4b6d8e1f3a5c7d9e2f4b6a8c1",
        "app.jwt.issuer=CampusHubTest",
        "app.jwt.access-token-ttl=15m",
        "app.jwt.refresh-token-ttl=7d",
        "app.production-demo-seed.enabled=true",
        "app.production-demo-seed.confirm=NOT_CONFIRMED"
})
@ActiveProfiles("prod")
class ProductionDemoDataSeederConfirmationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private ProfessorRepository professorRepository;

    @Test
    void productionDemoSeederBeanIsPresentButConfirmationStillRequired() {
        assertThat(applicationContext.getBeansOfType(ProductionDemoDataSeeder.class)).hasSize(1);
        assertThat(courseRepository.findAll()).isEmpty();
        assertThat(professorRepository.findAll()).isEmpty();
    }
}
