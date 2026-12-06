# medaxis-backend (monolith, PostgreSQL)
One Spring Boot 3 / Java 21 app on port 8080. Modules (packages): `identity` (auth, profiles, documents, admin), `hiring` (jobs, applications), `community` (feed), `common` (JWT filter).
Database: PostgreSQL 14+, database name `medaxis`. Create it once: `CREATE DATABASE medaxis;` (PostgreSQL does not auto-create databases). Tables and the admin user (admin@medaxis.local / Admin@12345) are created on first start.
Run in IntelliJ: open this folder, JDK 21, run `com.medaxis.App`. Default DB login postgres/postgres on localhost:5432; override with DB_URL, DB_USER, DB_PASS.
Env: JWT_SECRET, FILES_DIR (uploads, default ./uploads), ADMIN_EMAIL, ADMIN_PASS, SERVER_PORT.
