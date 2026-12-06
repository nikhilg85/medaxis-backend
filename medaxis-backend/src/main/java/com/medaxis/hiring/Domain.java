package com.medaxis.hiring;
import jakarta.persistence.*; import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public class Domain {
  @Entity @Table(name = "jobs", indexes = @Index(columnList = "status,specialty")) public static class Job {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id; public Long employerId; public String employerName; public boolean employerVerified;
    public String title, specialty, location, salary, skills, status = "ACTIVE"; @Column(length = 4000) public String description; public long createdAt = System.currentTimeMillis(); }
  @Entity @Table(name = "applications", uniqueConstraints = @UniqueConstraint(columnNames = {"jobId", "candidateId"})) public static class Application {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id; public Long jobId, candidateId; public String status = "APPLIED"; @Column(length = 1000) public String coverNote; public long appliedAt = System.currentTimeMillis(); }
  public interface Jobs extends JpaRepository<Job, Long> { List<Job> findByStatusOrderByIdDesc(String s); List<Job> findByEmployerIdOrderByIdDesc(Long e); }
  public interface Apps extends JpaRepository<Application, Long> { List<Application> findByCandidateId(Long c); List<Application> findByJobId(Long j); boolean existsByJobIdAndCandidateId(Long j, Long c); }
}
