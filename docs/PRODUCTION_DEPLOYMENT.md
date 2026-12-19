# SalonEase — Production Deployment & Hardening Guide

Do **not** deploy SalonEase publicly until every checklist item below is configured.

---

## 1. Production MySQL Database
1. Provision a managed **MySQL 8** instance (TLS enabled).
2. Create a dedicated schema `salonease` (`utf8mb4_unicode_ci`) and least-privilege user (`GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES ON salonease.*` or `ALL PRIVILEGES ON salonease.*`).
3. `application-prod.yml` automatically enforces SSL (`useSSL=true&requireSSL=true`) and requires `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `MYSQL_USERNAME`, and `MYSQL_PASSWORD` with no empty defaults.
4. **Backups**: Configure automated daily snapshots + binary log retention before go-live.

---

## 2. Production Secrets & Environment Variables
Inject secrets via your cloud secret manager / systemd environment file (never commit `.env` to Git):
- `SPRING_PROFILES_ACTIVE=prod`
- `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `MYSQL_USERNAME`, `MYSQL_PASSWORD`
- `JWT_SECRET` (new unique random 64+ char secret distinct from dev)
- `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM`
- `FRONTEND_URL=https://salonease.yourdomain.com` (exact HTTPS origin for CORS)
- `SALON_TIMEZONE=Asia/Kolkata`
- `FILE_UPLOAD_LOCATION=/var/lib/salonease/uploads` (persistent non-web-served volume)
- `SALONEASE_COOKIE_SECURE=true` *(or pass `--salonease.cookie.secure=true`)* — **Required** so `CookieUtil` sets the `Secure` flag on the `HttpOnly` refresh cookie over HTTPS!
- `SALONEASE_COOKIE_SAME_SITE=None` — **Required** when frontend (e.g. Render Static Site) and backend (e.g. Render Web Service) are on different domains; use `Lax` only when both share one domain via reverse proxy.
- Clear `SALONEASE_ADMIN_PASSWORD` after the initial production `ADMIN` user has been bootstrapped.

---

## 2A. Deploying on Render (`render.yaml` Blueprint)
- **Backend Web Service (`salonease-api`)**: Docker runtime using `backend/Dockerfile`, binding dynamically to Render's `${PORT:8080}`, health check `/api/public/health`, `SPRING_PROFILES_ACTIVE=prod`.
- **Frontend Static Site (`salonease-web`)**: Build command `npm ci && npm run build`, publish directory `dist`, SPA rewrite `/* -> /index.html` (backed by `frontend/public/_redirects` and `render.yaml`), and `VITE_API_BASE_URL=https://<your-backend>.onrender.com/api`.
- **External Managed MySQL 8 / MariaDB**: Render does not natively host managed MySQL/MariaDB; provision an external TLS-enabled managed MySQL 8 / MariaDB database (e.g. Aiven for MySQL, Railway MySQL, AWS RDS, or SkySQL) and supply `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `MYSQL_USERNAME`, and `MYSQL_PASSWORD` in Render environment variables.

---

## 3. Production Flyway Migrations
- Flyway runs automatically on startup (`spring.flyway.enabled=true`) and Hibernate validates the schema (`ddl-auto: validate`).
- Always back up the MySQL database before deploying a JAR containing new `V*__*.sql` migrations.

---

## 4. Building Production Artifacts

### Backend Executable JAR
```powershell
cd c:\Users\vamsh\Downloads\SalonEase\backend
.\mvnw.cmd clean package
```
Output: `backend\target\salonease-backend-0.1.0-SNAPSHOT.jar`

Run in production:
```bash
java -jar salonease-backend-0.1.0-SNAPSHOT.jar --spring.profiles.active=prod --salonease.cookie.secure=true
```

### Frontend Static Bundle
Set `frontend/.env.production` (or build-time env):
```properties
VITE_API_BASE_URL=/api
```
Build:
```powershell
cd c:\Users\vamsh\Downloads\SalonEase\frontend
npm ci
npm run build
```
Output: `frontend\dist\` (never contains DB/JWT/SMTP secrets).

---

## 5. HTTPS, Reverse Proxy (Nginx), CORS & File Upload Security
- Terminate TLS (Let's Encrypt / cloud load balancer) in front of Nginx.
- Serve `frontend/dist/` as static files (`try_files $uri /index.html;`) and reverse-proxy `/api/` to `http://127.0.0.1:8080/api/`.
- Because both frontend and `/api` sit on the same HTTPS origin (`https://salonease.yourdomain.com`), `SameSite=Lax` + `HttpOnly` + `Secure` refresh cookies work seamlessly across browsers.
- Keep `FILE_UPLOAD_LOCATION` outside Nginx's static root; uploaded screenshots are strictly validated by magic bytes (`EvidenceStorageService`) and streamed only via authenticated `/api/admin/payments/{id}/evidence`.
- Configure `client_max_body_size 6m;` in Nginx to match Spring Boot's `5MB` file / `6MB` request limit.

---

## 6. Domain, DNS & Monitoring
- Point an `A` / `CNAME` DNS record for `salonease.yourdomain.com` to your server/load balancer.
- Monitor `/actuator/health`, JVM logs, and `email_notifications` (`FAILED` rows) via your log aggregator/alerting tool.
- Never expose Swagger UI (`/swagger-ui.html`, `/v3/api-docs/**`) publicly in production unless restricted by network/firewall or disabled via `SPRINGDOC_SWAGGER_UI_ENABLED=false`.
