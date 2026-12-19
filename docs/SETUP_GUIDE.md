# SalonEase — Complete Windows Software Installation & Setup Guide

This guide walks you through everything you need to install and verify on a **Windows** computer before running **SalonEase** locally as a real MySQL-backed full-stack application.

---

## 1. Required vs. Optional Software

| Software | Status | Why It Is Needed |
|---|---|---|
| **Java 21 JDK** | **Mandatory** | Compiles and runs the Spring Boot 3.2.12 backend (`<java.version>21</java.version>` in `backend/pom.xml`). |
| **MySQL 8** *(or **XAMPP MariaDB 10.4+**)* | **Mandatory** | Stores users, services, staff schedules, concurrency locks (`staff_day_locks`), bookings, UPI attempts, verifications, and notifications. |
| **Node.js LTS & npm** | **Mandatory** | Installs React/Vite dependencies and runs the frontend dev server and production build. |
| **Maven Wrapper (`mvnw.cmd`)** | **Included** | Already bundled in `backend/mvnw.cmd` — you do **not** need to install Maven globally. |
| **Git** | Recommended | Version control and cloning/managing the repository. |
| **IDE (IntelliJ IDEA or VS Code)** | Recommended | Code editing, debugging, and running Spring Boot / React terminals. |
| **MySQL Workbench** | Optional (Helpful) | Visual SQL editor to create the `salonease` database, inspect Flyway tables, and run verification queries. |
| **Postman** | Optional (Helpful) | Testing REST API endpoints directly alongside Swagger UI (`http://localhost:8080/swagger-ui.html`). |

---

## 2. Java 21 JDK

### Why Needed
Spring Boot 3.2.12 in `backend/pom.xml` targets Java 21. Older versions (Java 8, 11, or 17) will fail to compile or run the backend.

### Installation (Windows)
1. Download **Oracle JDK 21** or **Eclipse Temurin JDK 21 (LTS)** `.msi` installer for Windows x64.
2. During installation, allow the installer to set `JAVA_HOME` and add `bin` to `PATH`.

### Verify in PowerShell
```powershell
java -version
$env:JAVA_HOME
```
Expected output shows `java version "21.x.x"` or `openjdk version "21.x.x"`.

### Common Errors & Solutions
- **`'java' is not recognized`**: Add `C:\Program Files\Java\jdk-21\bin` (or your JDK path) to your Windows User/System `Path` environment variable and reopen PowerShell.
- **`release version 21 not supported`**: Ensure `JAVA_HOME` points to JDK 21, not an older JDK 17 installation.

---

## 3. MySQL 8 or XAMPP (MariaDB)

### Why Needed
SalonEase connects via JDBC (`org.mariadb.jdbc.Driver` by default in local `dev` for XAMPP MariaDB / MySQL compatibility, and `com.mysql.cj.jdbc.Driver` in `prod` for MySQL 8 with SSL) and validates its schema on startup with Flyway + Hibernate (`ddl-auto: validate`).

> [!NOTE]
> The backend uses **Flyway 9.22.3** (managed by Spring Boot 3.2.12), which supports **both MySQL 8.0 and MariaDB 10.4+** (such as XAMPP's bundled MariaDB 10.4.32). See [DATABASE_SETUP.md](DATABASE_SETUP.md) for full details.

### Installation Options
- **Option 1 (Official MySQL 8)**: Install **MySQL Community Server 8.0** + **MySQL Workbench** via the MySQL Installer for Windows. Choose a strong `root` password during setup.
- **Option 2 (XAMPP — already popular for local dev)**: Install XAMPP for Windows, which bundles `mysqld.exe` (MariaDB) under `C:\xampp\mysql\bin\`.

### Verify in PowerShell
If using MySQL 8 (`PATH` configured):
```powershell
mysql --version
```
If using XAMPP:
```powershell
& "C:\xampp\mysql\bin\mysql.exe" --version
```

### Common Errors & Solutions
- **`mysql : The term 'mysql' is not recognized`**: Add `C:\Program Files\MySQL\MySQL Server 8.0\bin` (for MySQL 8) or `C:\xampp\mysql\bin` (for XAMPP) to `PATH`, or invoke the full path in quotes (`& "C:\xampp\mysql\bin\mysql.exe"`).
- **Port 3306 already in use**: Check which service is holding port `3306` with `Get-NetTCPConnection -LocalPort 3306 -State Listen`. Stop conflicting MySQL/MariaDB services in `services.msc` before starting XAMPP MySQL.

---

## 4. Node.js LTS and npm

### Why Needed
Required to install packages in `frontend/package.json` (`React 18.3`, `Vite 5.4`, `Tailwind CSS 3.4`, `Recharts`, `Vitest`) and run the Vite dev server and production build.

### Installation
1. Download the **Node.js LTS (v20 or v22)** Windows `.msi` installer from `nodejs.org`.
2. Keep the default option to add `node` and `npm` to `PATH`.

### Verify in PowerShell
```powershell
node -v
npm -v
```

### Common Errors & Solutions
- **`running scripts is disabled on this system` when running `npm`**: Run in PowerShell:
  ```powershell
  Set-ExecutionPolicy -Scope CurrentUser -ExecutionPolicy RemoteSigned
  ```

---

## 5. Maven Wrapper (`mvnw.cmd`) — No Global Maven Install Needed

The repository includes `backend\mvnw.cmd` and `backend\.mvn\wrapper\maven-wrapper.properties` configured for Apache Maven 3.9.16.

### Verify in PowerShell
```powershell
cd c:\Users\vamsh\Downloads\SalonEase\backend
.\mvnw.cmd -v
```
Expected output shows `Apache Maven 3.9.16` and `Java version: 21.x.x`.

### Common Errors & Solutions
- **First run takes 1–2 minutes**: Maven downloads project dependencies into `%USERPROFILE%\.m2\repository` on the first run; subsequent builds are fast.

---

## 6. Recommended Optional Tools

### Git
Verify with:
```powershell
git --version
```
Used for source control. Never force-add `.env` files (`.gitignore` already excludes `backend/.env` and `frontend/.env`).

### IDE / Editor
- **IntelliJ IDEA (Community or Ultimate)** for Java/Spring Boot backend (open `backend/pom.xml` as a Maven project).
- **VS Code** for the React frontend (open `c:\Users\vamsh\Downloads\SalonEase\frontend`).

### Postman & MySQL Workbench
- **MySQL Workbench**: Connect to `127.0.0.1:3306` to browse the `salonease` schema, verify Flyway migrations, and inspect `bookings`, `payment_attempts`, and `email_notifications`.
- **Postman**: Import or call endpoints documented at `http://localhost:8080/swagger-ui.html` or `http://localhost:8080/v3/api-docs`.

---

## Next Step
Proceed to [DATABASE_SETUP.md](DATABASE_SETUP.md) to create the `salonease` MySQL database and run Flyway migrations, followed by [ENVIRONMENT_CONFIGURATION.md](ENVIRONMENT_CONFIGURATION.md).
