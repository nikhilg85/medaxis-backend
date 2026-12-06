package com.medaxis.hiring;
import com.medaxis.hiring.Domain.*; import java.util.*; import java.util.stream.*;
import org.springframework.beans.factory.annotation.Value; import org.springframework.http.HttpStatus; import org.springframework.web.bind.annotation.*;
import com.medaxis.identity.IdentityApi; import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api")
public class HiringApi {
  final Jobs jobs; final Apps apps; final IdentityApi identity;
  HiringApi(Jobs j, Apps a, IdentityApi i) { jobs = j; apps = a; identity = i; }
  static ResponseStatusException err(HttpStatus s, String m) { return new ResponseStatusException(s, m); }
  static Set<String> set(Object s) { return s == null ? Set.of() : Arrays.stream(String.valueOf(s).split(",")).map(x -> x.trim().toLowerCase()).filter(x -> !x.isEmpty()).collect(Collectors.toSet()); }
  /** In-process call to the identity module (was a REST call in the microservice version). */
  @SuppressWarnings("unchecked") Map<String, Object> profile(Object id, String az) { return identity.profile(Long.valueOf(String.valueOf(id))); }
  void need(String have, String want) { if (!want.equals(have)) throw err(HttpStatus.FORBIDDEN, "Requires " + want); }
  Job own(Long id, Long uid, String role) { Job j = jobs.findById(id).orElseThrow(() -> err(HttpStatus.NOT_FOUND, "Job not found")); if (!"ADMIN".equals(role) && !j.employerId.equals(uid)) throw err(HttpStatus.FORBIDDEN, "Not your job"); return j; }

  @GetMapping("/jobs") List<Map<String, Object>> list(@RequestAttribute(required = false) Long uid, @RequestHeader(value = "Authorization", required = false) String az, @RequestParam(defaultValue = "") String q) {
    Set<String> mine = Set.of(); if (uid != null) try { mine = set(profile(uid, az).get("skills")); } catch (Exception ignored) { }
    final Set<String> sk = mine; String k = q.toLowerCase();
    return jobs.findByStatusOrderByIdDesc("ACTIVE").stream().filter(j -> (j.title + " " + j.specialty + " " + j.location + " " + j.employerName).toLowerCase().contains(k)).map(j -> {
      Set<String> req = set(j.skills); long hit = req.stream().filter(sk::contains).count(); Map<String, Object> m = new LinkedHashMap<>();
      m.put("job", j); m.put("match", req.isEmpty() || sk.isEmpty() ? null : (int) (45 + 54 * hit / req.size())); return m; }).toList(); }
  @PostMapping("/jobs") Job post(@RequestAttribute Long uid, @RequestAttribute String role, @RequestAttribute String name, @RequestAttribute Boolean verified, @RequestBody Job j) {
    need(role, "EMPLOYER"); j.id = null; j.employerId = uid; j.employerName = name; j.employerVerified = verified; j.status = "ACTIVE"; j.createdAt = System.currentTimeMillis(); return jobs.save(j); }
  @GetMapping("/jobs/mine") List<Job> mine(@RequestAttribute Long uid) { return jobs.findByEmployerIdOrderByIdDesc(uid); }
  @PatchMapping("/jobs/{id}/status") Job status(@PathVariable Long id, @RequestAttribute Long uid, @RequestAttribute String role, @RequestBody Map<String, String> b) {
    Job j = own(id, uid, role); j.status = "CLOSED".equals(b.get("status")) ? "CLOSED" : "ACTIVE"; return jobs.save(j); }
  @PostMapping("/jobs/{id}/apply") Application apply(@PathVariable Long id, @RequestAttribute Long uid, @RequestAttribute String role, @RequestBody(required = false) Map<String, String> b) {
    need(role, "CANDIDATE"); if (!jobs.existsById(id)) throw err(HttpStatus.NOT_FOUND, "Job not found"); if (apps.existsByJobIdAndCandidateId(id, uid)) throw err(HttpStatus.CONFLICT, "Already applied");
    Application a = new Application(); a.jobId = id; a.candidateId = uid; a.coverNote = b == null ? null : b.get("coverNote"); return apps.save(a); }
  @GetMapping("/applications/mine") List<Map<String, Object>> myApps(@RequestAttribute Long uid) {
    return apps.findByCandidateId(uid).stream().map(a -> Map.<String, Object>of("application", a, "job", jobs.findById(a.jobId).orElse(new Job()))).toList(); }
  @GetMapping("/jobs/{id}/applications") List<Map<String, Object>> applicants(@PathVariable Long id, @RequestAttribute Long uid, @RequestAttribute String role, @RequestHeader("Authorization") String az) {
    own(id, uid, role); return apps.findByJobId(id).stream().map(a -> Map.<String, Object>of("application", a, "candidate", profile(a.candidateId, az))).toList(); }
  @PatchMapping("/applications/{id}/status") Application move(@PathVariable Long id, @RequestAttribute Long uid, @RequestBody Map<String, String> b) {
    Application a = apps.findById(id).orElseThrow(() -> err(HttpStatus.NOT_FOUND, "Not found")); if (!jobs.findById(a.jobId).orElseThrow().employerId.equals(uid)) throw err(HttpStatus.FORBIDDEN, "Not your job");
    if (!List.of("APPLIED", "SHORTLISTED", "INTERVIEW", "HIRED", "REJECTED").contains(b.get("status"))) throw err(HttpStatus.BAD_REQUEST, "Bad status"); a.status = b.get("status"); return apps.save(a); }
}
