package com.medaxis.identity;
import jakarta.persistence.*; import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public class Domain {
  @Entity @Table(name = "users") public static class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id; public String name; @Column(unique = true) public String email;
    public String passwordHash, role, level, status = "ACTIVE"; public boolean verified; public String headline, specialization, license, skills;
    @Column(length = 2000) public String summary; }
  /** Resume and verification documents. status: PENDING | VERIFIED | REJECTED. source: UPLOAD (DIGILOCKER / UNIVERSITY reserved). */
  @Entity @Table(name = "documents") public static class Doc {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id; public Long userId;
    public String type, fileName, storedKey, status = "PENDING", source = "UPLOAD", note; public long uploadedAt = System.currentTimeMillis(); }
  public interface Users extends JpaRepository<User, Long> { Optional<User> findByEmail(String e); }
  public interface Docs extends JpaRepository<Doc, Long> { List<Doc> findByUserIdOrderByIdDesc(Long u); List<Doc> findByStatusOrderByIdDesc(String s); }
}
