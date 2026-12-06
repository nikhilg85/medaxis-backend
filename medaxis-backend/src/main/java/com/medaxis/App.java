package com.medaxis;
import com.medaxis.identity.Domain; import org.springframework.beans.factory.annotation.Value; import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication; import org.springframework.boot.autoconfigure.domain.EntityScan; import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories; import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
/** MedAxis monolith: identity, hiring and community modules in one Spring Boot app and one database. */
@SpringBootApplication @EntityScan("com.medaxis") @EnableJpaRepositories(basePackages = "com.medaxis", considerNestedRepositories = true)
public class App {
  public static void main(String[] a) { SpringApplication.run(App.class, a); }
  @Bean CommandLineRunner seed(Domain.Users u, @Value("${ADMIN_EMAIL:admin@medaxis.local}") String e, @Value("${ADMIN_PASS:Admin@12345}") String p) {
    return x -> { if (u.findByEmail(e).isEmpty()) { var a = new Domain.User(); a.name = "Platform Admin"; a.email = e; a.role = "ADMIN"; a.passwordHash = new BCryptPasswordEncoder().encode(p); u.save(a); } }; }
}
