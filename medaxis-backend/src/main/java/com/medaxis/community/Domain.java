package com.medaxis.community;
import jakarta.persistence.*; import java.util.*; import org.springframework.data.jpa.repository.JpaRepository;
public class Domain {
  @Entity @Table(name = "posts") public static class Post { @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id; public Long authorId; public String authorName, authorRole, category, title, tags;
    public boolean authorVerified; @Column(length = 4000) public String content; public long createdAt = System.currentTimeMillis(); }
  @Entity @Table(name = "post_likes", uniqueConstraints = @UniqueConstraint(columnNames = {"postId", "userId"})) public static class Like { @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id; public Long postId, userId; }
  @Entity @Table(name = "post_comments") public static class Comment { @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id; public Long postId; public String authorName; @Column(length = 1000) public String text; public long createdAt = System.currentTimeMillis(); }
  public interface Posts extends JpaRepository<Post, Long> { List<Post> findAllByOrderByIdDesc(); }
  public interface Likes extends JpaRepository<Like, Long> { Optional<Like> findByPostIdAndUserId(Long p, Long u); long countByPostId(Long p); }
  public interface Comments extends JpaRepository<Comment, Long> { List<Comment> findByPostIdOrderByIdAsc(Long p); }
}
