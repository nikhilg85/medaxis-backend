package com.medaxis.identity;
import com.medaxis.common.Auth; import com.medaxis.identity.Domain.*; import java.io.IOException; import java.nio.file.*; import java.util.*;
import org.springframework.beans.factory.annotation.Value; import org.springframework.core.io.*; import org.springframework.http.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder; import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile; import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api")
public class IdentityApi {
  final Users users; final Docs docs; final Auth auth; final BCryptPasswordEncoder enc = new BCryptPasswordEncoder(); @Value("${app.files}") String dir;
  IdentityApi(Users u, Docs d, Auth a) { users = u; docs = d; auth = a; }
  static ResponseStatusException err(HttpStatus s, String m) { return new ResponseStatusException(s, m); }
  static boolean has(String s) { return s != null && !s.isBlank(); }
  static void adm(String role) { if (!"ADMIN".equals(role)) throw err(HttpStatus.FORBIDDEN, "Admin only"); }
  User get(Long id) { return users.findById(id).orElseThrow(() -> err(HttpStatus.NOT_FOUND, "User not found")); }

  Map<String, Object> pub(User u) {
    var all = docs.findByUserIdOrderByIdDesc(u.id);
    var badges = all.stream().filter(d -> "VERIFIED".equals(d.status)).map(d -> d.type).distinct().toList();
    var resume = all.stream().filter(d -> "RESUME".equals(d.type)).findFirst();
    long sk = u.skills == null ? 0 : Arrays.stream(u.skills.split(",")).filter(x -> !x.isBlank()).count(); int c = 0;
    if (has(u.headline)) c += 20; if (has(u.specialization)) c += 20; if (has(u.license)) c += 20; if (sk >= 3) c += 25; if (u.summary != null && u.summary.length() >= 30) c += 15;
    Map<String, Object> m = new LinkedHashMap<>(); m.put("id", u.id); m.put("name", u.name); m.put("email", u.email); m.put("role", u.role); m.put("level", u.level); m.put("status", u.status);
    m.put("verified", u.verified); m.put("headline", u.headline); m.put("specialization", u.specialization); m.put("license", u.license); m.put("skills", u.skills); m.put("summary", u.summary);
    m.put("completion", c); m.put("badges", badges); m.put("resumeId", resume.map(d -> d.id).orElse(null)); return m; }
  Map<String, Object> session(User u) { return Map.of("token", auth.token(u.id, u.role, u.name, u.verified), "user", pub(u)); }

  @PostMapping("/auth/register") Map<String, Object> register(@RequestBody Map<String, String> b) {
    if (!has(b.get("email")) || !has(b.get("password")) || !has(b.get("name"))) throw err(HttpStatus.BAD_REQUEST, "Name, email and password are required");
    if (users.findByEmail(b.get("email").toLowerCase()).isPresent()) throw err(HttpStatus.CONFLICT, "Email already registered");
    User u = new User(); u.name = b.get("name"); u.email = b.get("email").toLowerCase(); u.passwordHash = enc.encode(b.get("password"));
    u.role = "EMPLOYER".equals(b.get("role")) ? "EMPLOYER" : "CANDIDATE"; u.level = List.of("STUDENT", "FRESHER", "EXPERIENCED").contains(b.get("level")) ? b.get("level") : "FRESHER"; return session(users.save(u)); }
  @PostMapping("/auth/login") Map<String, Object> login(@RequestBody Map<String, String> b) {
    User u = users.findByEmail(String.valueOf(b.get("email")).toLowerCase()).orElseThrow(() -> err(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
    if (!enc.matches(String.valueOf(b.get("password")), u.passwordHash)) throw err(HttpStatus.UNAUTHORIZED, "Invalid credentials");
    if ("SUSPENDED".equals(u.status)) throw err(HttpStatus.FORBIDDEN, "Account suspended. Contact support."); return session(u); }
  @GetMapping("/me") Map<String, Object> me(@RequestAttribute Long uid) { return pub(get(uid)); }
  @PutMapping("/me") Map<String, Object> put(@RequestAttribute Long uid, @RequestBody Map<String, String> b) {
    User u = get(uid); u.headline = b.get("headline"); u.specialization = b.get("specialization"); u.license = b.get("license"); u.skills = b.get("skills"); u.summary = b.get("summary"); return pub(users.save(u)); }
  /** Internal and cross-service read: other services call this with the caller's token. Email is not exposed. */
  @GetMapping("/profile/{id}") public Map<String, Object> profile(@PathVariable Long id) { var m = new LinkedHashMap<>(pub(get(id))); m.remove("email"); return m; }

  @PostMapping(value = "/docs", consumes = "multipart/form-data") Doc upload(@RequestAttribute Long uid, @RequestParam String type, @RequestParam MultipartFile file) throws IOException {
    if (!List.of("RESUME", "DEGREE", "MARKSHEET", "CERTIFICATE", "EXPERIENCE_LETTER", "LICENSE").contains(type)) throw err(HttpStatus.BAD_REQUEST, "Unknown document type");
    String fn = String.valueOf(file.getOriginalFilename()).replaceAll("[^A-Za-z0-9._-]", "_"), low = fn.toLowerCase();
    if (!List.of(".pdf", ".jpg", ".jpeg", ".png", ".doc", ".docx").stream().anyMatch(low::endsWith)) throw err(HttpStatus.BAD_REQUEST, "Upload PDF, image or Word files");
    Files.createDirectories(Path.of(dir)); String key = uid + "_" + System.currentTimeMillis() + "_" + fn; file.transferTo(Path.of(dir).resolve(key));
    Doc d = new Doc(); d.userId = uid; d.type = type; d.fileName = fn; d.storedKey = key; d.status = "RESUME".equals(type) ? "N/A" : "PENDING"; return docs.save(d); }
  @GetMapping("/docs/mine") List<Doc> mine(@RequestAttribute Long uid) { return docs.findByUserIdOrderByIdDesc(uid); }
  @GetMapping("/docs/{id}/download") ResponseEntity<Resource> download(@PathVariable Long id, @RequestAttribute Long uid, @RequestAttribute String role) {
    Doc d = docs.findById(id).orElseThrow(() -> err(HttpStatus.NOT_FOUND, "Document not found"));
    if (!(d.userId.equals(uid) || "ADMIN".equals(role) || ("EMPLOYER".equals(role) && "RESUME".equals(d.type)))) throw err(HttpStatus.FORBIDDEN, "Not allowed");
    Resource r = new FileSystemResource(Path.of(dir).resolve(d.storedKey));
    return ResponseEntity.ok().header("Content-Disposition", "inline; filename=\"" + d.fileName + "\"").contentType(MediaTypeFactory.getMediaType(r).orElse(MediaType.APPLICATION_OCTET_STREAM)).body(r); }

  @GetMapping("/admin/users") List<Map<String, Object>> allUsers(@RequestAttribute String role) { adm(role); return users.findAll().stream().map(this::pub).toList(); }
  @PatchMapping("/admin/users/{id}") Map<String, Object> patchUser(@PathVariable Long id, @RequestAttribute String role, @RequestBody Map<String, Object> b) {
    adm(role); User u = get(id); if (b.containsKey("verified")) u.verified = Boolean.parseBoolean(String.valueOf(b.get("verified")));
    if (b.containsKey("status")) u.status = "SUSPENDED".equals(b.get("status")) ? "SUSPENDED" : "ACTIVE"; return pub(users.save(u)); }
  @GetMapping("/admin/docs") List<Doc> queue(@RequestAttribute String role, @RequestParam(defaultValue = "PENDING") String status) { adm(role); return docs.findByStatusOrderByIdDesc(status); }
  @PatchMapping("/admin/docs/{id}") Doc review(@PathVariable Long id, @RequestAttribute String role, @RequestBody Map<String, String> b) {
    adm(role); if (!List.of("VERIFIED", "REJECTED").contains(b.get("status"))) throw err(HttpStatus.BAD_REQUEST, "Bad status");
    Doc d = docs.findById(id).orElseThrow(() -> err(HttpStatus.NOT_FOUND, "Document not found")); d.status = b.get("status"); d.note = b.get("note"); docs.save(d);
    User u = get(d.userId); u.verified = docs.findByUserIdOrderByIdDesc(u.id).stream().anyMatch(x -> "VERIFIED".equals(x.status)); users.save(u); return d; }
}
