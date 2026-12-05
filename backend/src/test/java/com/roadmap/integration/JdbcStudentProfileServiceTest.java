package com.roadmap.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.roadmap.dao.SubjectDAO;

class JdbcStudentProfileServiceTest {
    private JdbcTemplate jdbcTemplate;
    private DefaultListableBeanFactory beanFactory;

    @BeforeEach
    void setUp() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:student-profile;MODE=MySQL;DB_CLOSE_DELAY=-1");
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("DROP TABLE IF EXISTS student_profiles");
        jdbcTemplate.execute("""
                CREATE TABLE student_profiles (
                    user_id INTEGER PRIMARY KEY,
                    branch_id INTEGER,
                    semester_id INTEGER,
                    daily_study_hours DECIMAL(4, 2)
                )
                """);
        jdbcTemplate.update("""
                INSERT INTO student_profiles (user_id, branch_id, semester_id, daily_study_hours)
                VALUES (42, 1, 5, 2.50)
                """);
        beanFactory = new DefaultListableBeanFactory();
    }

    @Test
    void requiresAnAuthenticationProviderInsteadOfAssumingAStudent() {
        JdbcStudentProfileService service = service();

        ResponseStatusException exception =
                assertThrows(ResponseStatusException.class, service::getStudentProfile);

        assertEquals(503, exception.getStatusCode().value());
    }

    @Test
    void resolvesProfileOnlyForTheAuthenticatedIdentity() {
        beanFactory.registerSingleton("authenticatedStudentIdProvider",
                new TestAuthenticatedStudentIdProvider());
        JdbcStudentProfileService service = service();

        assertEquals(new StudentProfile(42, 1, 5, new BigDecimal("2.50")),
                service.getStudentProfile());
        assertEquals(new BigDecimal("2.50"), service.getDailyStudyHours());
    }

    private JdbcStudentProfileService service() {
        ObjectProvider<AuthenticatedStudentIdProvider> provider =
                beanFactory.getBeanProvider(AuthenticatedStudentIdProvider.class);
        return new JdbcStudentProfileService(jdbcTemplate, new SubjectDAO(jdbcTemplate), provider);
    }
}
