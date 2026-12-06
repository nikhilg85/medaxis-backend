package com.medaxis.community;
import com.medaxis.community.Domain.*; import java.util.*; import org.springframework.http.HttpStatus; import org.springframework.web.bind.annotation.*; import org.springframework.web.server.ResponseStatusException;
@RestController @RequestMapping("/api")
public class CommunityApi {
  final Posts posts; final Likes likes; final Comments comments; CommunityApi(Posts p, Likes l, Comments c) { posts = p; likes = l; comments = c; }
  static ResponseStatusException err(HttpStatus s, String m) { return new ResponseStatusException(s, m); }
  Post find(Long id) { return posts.findById(id).orElseThrow(() -> err(HttpStatus.NOT_FOUND, "Post not found")); }
  Map<String, Object> view(Post p, Long uid) { Map<String, Object> m = new LinkedHashMap<>(); m.put("post", p); m.put("likes", likes.countByPostId(p.id));
    m.put("liked", uid != null && likes.findByPostIdAndUserId(p.id, uid).isPresent()); m.put("comments", comments.findByPostIdOrderByIdAsc(p.id)); return m; }
  @GetMapping("/posts") List<Map<String, Object>> feed(@RequestAttribute(required = false) Long uid, @RequestParam(required = false) String category) {
    return posts.findAllByOrderByIdDesc().stream().filter(p -> category == null || category.isBlank() || category.equals(p.category)).map(p -> view(p, uid)).toList(); }
  @PostMapping("/posts") Map<String, Object> create(@RequestAttribute Long uid, @RequestAttribute String role, @RequestAttribute String name, @RequestAttribute Boolean verified, @RequestBody Post p) {
    if (p.content == null || p.content.isBlank()) throw err(HttpStatus.BAD_REQUEST, "Write something first");
    p.id = null; p.authorId = uid; p.authorName = name; p.authorRole = role; p.authorVerified = verified; p.createdAt = System.currentTimeMillis(); return view(posts.save(p), uid); }
  @PostMapping("/posts/{id}/like") Map<String, Object> like(@PathVariable Long id, @RequestAttribute Long uid) {
    Post p = find(id); var ex = likes.findByPostIdAndUserId(id, uid); if (ex.isPresent()) likes.delete(ex.get()); else { Like l = new Like(); l.postId = id; l.userId = uid; likes.save(l); } return view(p, uid); }
  @PostMapping("/posts/{id}/comments") Map<String, Object> comment(@PathVariable Long id, @RequestAttribute Long uid, @RequestAttribute String name, @RequestBody Map<String, String> b) {
    Post p = find(id); Comment c = new Comment(); c.postId = id; c.authorName = name; c.text = b.get("text"); comments.save(c); return view(p, uid); }
  @DeleteMapping("/posts/{id}") void delete(@PathVariable Long id, @RequestAttribute Long uid, @RequestAttribute String role) {
    Post p = find(id); if (!p.authorId.equals(uid) && !"ADMIN".equals(role)) throw err(HttpStatus.FORBIDDEN, "Not allowed"); posts.delete(p); }
}
