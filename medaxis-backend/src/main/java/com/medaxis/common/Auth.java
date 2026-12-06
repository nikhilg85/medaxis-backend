package com.medaxis.common;
import jakarta.servlet.*; import jakarta.servlet.http.*; import java.io.IOException; import java.security.MessageDigest;
import java.util.Base64; import java.util.regex.*; import javax.crypto.Mac; import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Component; import org.springframework.web.filter.OncePerRequestFilter;

/** Shared by all services: issues/verifies HS256 JWTs (claims: sub, role, nm=name, vf=verified, exp). */
@Component
public class Auth extends OncePerRequestFilter {
  @Value("${app.jwt.secret}") String secret;
  static final Base64.Encoder E = Base64.getUrlEncoder().withoutPadding();
  String sign(String d) { try { Mac m = Mac.getInstance("HmacSHA256"); m.init(new SecretKeySpec(secret.getBytes(), "HmacSHA256")); return E.encodeToString(m.doFinal(d.getBytes())); } catch (Exception e) { throw new RuntimeException(e); } }
  public String token(Object id, String role, String name, boolean vf) {
    String h = E.encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes());
    String p = E.encodeToString(("{\"sub\":\"" + id + "\",\"role\":\"" + role + "\",\"nm\":\"" + E.encodeToString(name.getBytes()) + "\",\"vf\":" + vf + ",\"exp\":" + (System.currentTimeMillis() + 7L * 86400000) + "}").getBytes());
    return h + "." + p + "." + sign(h + "." + p); }
  static String g(String j, String k) { Matcher m = Pattern.compile("\"" + k + "\":\"?([^\",}]*)").matcher(j); return m.find() ? m.group(1) : null; }
  @Override protected void doFilterInternal(HttpServletRequest rq, HttpServletResponse rs, FilterChain c) throws ServletException, IOException {
    String path = rq.getRequestURI(), a = rq.getHeader("Authorization"); boolean ok = false;
    try { if (a != null && a.startsWith("Bearer ")) { String[] t = a.substring(7).split("\\.");
      if (t.length == 3 && MessageDigest.isEqual(sign(t[0] + "." + t[1]).getBytes(), t[2].getBytes())) {
        String j = new String(Base64.getUrlDecoder().decode(t[1]));
        if (Long.parseLong(g(j, "exp")) > System.currentTimeMillis()) {
          rq.setAttribute("uid", Long.valueOf(g(j, "sub"))); rq.setAttribute("role", g(j, "role"));
          rq.setAttribute("name", new String(Base64.getUrlDecoder().decode(g(j, "nm")))); rq.setAttribute("verified", Boolean.valueOf(g(j, "vf"))); ok = true; } } } } catch (Exception ignored) { }
    boolean pub = path.startsWith("/api/auth/") || (rq.getMethod().equals("GET") && (path.equals("/api/jobs") || path.equals("/api/posts"))) || rq.getMethod().equals("OPTIONS") || !path.startsWith("/api");
    if (!ok && !pub) { rs.setStatus(401); rs.setContentType("application/json"); rs.getWriter().write("{\"message\":\"Login required\"}"); return; }
    c.doFilter(rq, rs); }
}
