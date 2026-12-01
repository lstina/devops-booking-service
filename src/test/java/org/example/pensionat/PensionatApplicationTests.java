package org.example.pensionat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@Import(PensionatApplicationTests.TestDatabaseConfiguration.class)
class PensionatApplicationTests {

    @Test
    void contextLoads() {
    }

    @TestConfiguration
    static class TestDatabaseConfiguration {

        @Bean
        DataSource testDataSource() {
            String password = System.getenv("BACKEND2_BOOKING_TEST_DB_PASSWORD");
            if (password == null || password.isBlank()) {
                throw new IllegalStateException("Ange BACKEND2_BOOKING_TEST_DB_PASSWORD för att köra databastestet.");
            }

            return new DriverManagerDataSource(
                    "jdbc:mysql://localhost:3306/backend2_booking_test",
                    "backend2_booking_test_app",
                    password
            );
        }
    }

}
