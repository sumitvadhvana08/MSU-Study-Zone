# MSUStudyZone — Maharaja Sayajirao University Academic Resource Platform

A production-grade, secure web platform designed for students and administrators of **The Maharaja Sayajirao University of Baroda (MSU)**. It centralizes course study materials (PDFs), lecture timetables, and interactive syllabus progress tracking, structured hierarchically by **Branch → Semester → Subject**.

---

## 🛠️ Tech Stack

* **Backend**:
  * **Java**: 21 LTS
  * **Framework**: Spring Boot 3.3.5 (Spring Web, Spring Security, Spring Validation)
  * **Data Access**: Spring `JdbcTemplate` (**Strictly NO JPA / Hibernate / Spring Data**)
  * **Database**: MySQL 8.0+
  * **Build Tool**: Apache Maven 3.9+
  * **Security**: BCrypt password hashing (10 rounds), HTTP Session management, Cookie-based CSRF protection (`CookieCsrfTokenRepository.withHttpOnlyFalse()`), Role-based authorization (`ADMIN`, `STUDENT`), Strict PDF binary header (%PDF) validation, Path traversal defense.
* **Frontend**:
  * **Framework**: React 18 SPA (inside dedicated `/frontend` folder)
  * **Routing**: React Router v6
  * **Build & Dev Tool**: Vite 5 (with automated `/api` reverse proxy)
  * **Styling**: Custom MSU-themed responsive design system (Navy `#0b3c5d`, Gold `#d99b00`, Slate `#f8fafc`).

---

## 🏛️ Layered Architecture

```
Controller (REST Endpoints)
    │
    ▼
Service Layer (Business Rules & Transactions)
    │
    ▼
Repository Layer (Spring JdbcTemplate + RowMappers)
    │
    ▼
MySQL 8 Database
```

* **Controllers**: Never interact with the database directly; consume and produce immutable DTO records; return standardized `ApiResponse<T>` envelopes.
* **Services**: Encapsulate transaction boundaries (`@Transactional`), business validation, and authorization rules.
* **Repositories**: Zero string concatenation in SQL queries; use prepared statements, parameter binding (`?`), and dedicated `RowMapper` classes.
* **Global Error Handling**: `@RestControllerAdvice` converts all bean validation errors, resource misses, and security exceptions to uniform `ErrorResponse` JSON objects.

---

## 📁 Project Directory Structure

```
MSU Study Zone 1.0/
├── .gitignore
├── pom.xml
├── README.md
├── uploads/
│   └── materials/                      # Server filesystem storage for PDF files
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── msustudyzone/
│   │   │           ├── MSUStudyZoneApplication.java
│   │   │           ├── config/
│   │   │           │   └── DatabaseInitializer.java
│   │   │           ├── controller/
│   │   │           │   ├── AdminBranchController.java
│   │   │           │   ├── AdminDashboardController.java
│   │   │           │   ├── AdminSemesterController.java
│   │   │           │   ├── AdminStudentController.java
│   │   │           │   ├── AdminStudyMaterialController.java
│   │   │           │   ├── AdminSubjectController.java
│   │   │           │   ├── AdminSyllabusController.java
│   │   │           │   ├── AdminTimetableController.java
│   │   │           │   ├── AuthController.java
│   │   │           │   ├── PublicCatalogController.java
│   │   │           │   ├── StudentDashboardController.java
│   │   │           │   ├── StudentProfileController.java
│   │   │           │   ├── StudentStudyMaterialController.java
│   │   │           │   ├── StudentSyllabusController.java
│   │   │           │   └── StudentTimetableController.java
│   │   │           ├── dto/
│   │   │           │   ├── AdminDashboardResponse.java
│   │   │           │   ├── ApiResponse.java
│   │   │           │   ├── BranchRequest.java
│   │   │           │   ├── BranchResponse.java
│   │   │           │   ├── ChangePasswordRequest.java
│   │   │           │   ├── ErrorResponse.java
│   │   │           │   ├── LoginRequest.java
│   │   │           │   ├── OverallProgressResponse.java
│   │   │           │   ├── ProgressToggleRequest.java
│   │   │           │   ├── RegisterRequest.java
│   │   │           │   ├── SemesterRequest.java
│   │   │           │   ├── SemesterResponse.java
│   │   │           │   ├── StudentDashboardResponse.java
│   │   │           │   ├── StudyMaterialResponse.java
│   │   │           │   ├── StudyMaterialUpdateRequest.java
│   │   │           │   ├── SubjectProgressResponse.java
│   │   │           │   ├── SubjectRequest.java
│   │   │           │   ├── SubjectResponse.java
│   │   │           │   ├── TimetableRequest.java
│   │   │           │   ├── TimetableResponse.java
│   │   │           │   ├── ToggleActiveRequest.java
│   │   │           │   ├── UnitProgressResponse.java
│   │   │           │   └── UserResponse.java
│   │   │           ├── exception/
│   │   │           │   ├── BadRequestException.java
│   │   │           │   ├── ForbiddenException.java
│   │   │           │   ├── GlobalExceptionHandler.java
│   │   │           │   ├── ResourceNotFoundException.java
│   │   │           │   └── UnauthorizedException.java
│   │   │           ├── model/
│   │   │           │   ├── Branch.java
│   │   │           │   ├── DayOfWeek.java
│   │   │           │   ├── Role.java
│   │   │           │   ├── Semester.java
│   │   │           │   ├── StudentProgress.java
│   │   │           │   ├── StudyMaterial.java
│   │   │           │   ├── Subject.java
│   │   │           │   ├── SyllabusUnit.java
│   │   │           │   ├── TimetableEntry.java
│   │   │           │   └── User.java
│   │   │           ├── repository/
│   │   │           │   ├── BranchRepository.java
│   │   │           │   ├── BranchRowMapper.java
│   │   │           │   ├── JdbcBranchRepository.java
│   │   │           │   ├── JdbcSemesterRepository.java
│   │   │           │   ├── JdbcStudentProgressRepository.java
│   │   │           │   ├── JdbcStudyMaterialRepository.java
│   │   │           │   ├── JdbcSubjectRepository.java
│   │   │           │   ├── JdbcSyllabusUnitRepository.java
│   │   │           │   ├── JdbcTimetableRepository.java
│   │   │           │   ├── JdbcUserRepository.java
│   │   │           │   ├── SemesterRepository.java
│   │   │           │   ├── SemesterRowMapper.java
│   │   │           │   ├── StudentProgressRepository.java
│   │   │           │   ├── StudyMaterialRepository.java
│   │   │           │   ├── StudyMaterialRowMapper.java
│   │   │           │   ├── SubjectRepository.java
│   │   │           │   ├── SubjectRowMapper.java
│   │   │           │   ├── SyllabusUnitRepository.java
│   │   │           │   ├── SyllabusUnitRowMapper.java
│   │   │           │   ├── TimetableRepository.java
│   │   │           │   ├── TimetableRowMapper.java
│   │   │           │   ├── UserRepository.java
│   │   │           │   └── UserRowMapper.java
│   │   │           ├── security/
│   │   │           │   ├── CustomUserDetails.java
│   │   │           │   ├── CustomUserDetailsService.java
│   │   │           │   ├── JsonAccessDeniedHandler.java
│   │   │           │   ├── JsonAuthenticationEntryPoint.java
│   │   │           │   ├── SecurityConfig.java
│   │   │           │   └── SecurityUtils.java
│   │   │           ├── service/
│   │   │           │   ├── AuthService.java
│   │   │           │   ├── AuthServiceImpl.java
│   │   │           │   ├── BranchService.java
│   │   │           │   ├── BranchServiceImpl.java
│   │   │           │   ├── DashboardService.java
│   │   │           │   ├── DashboardServiceImpl.java
│   │   │           │   ├── FileSystemStorageService.java
│   │   │           │   ├── SemesterService.java
│   │   │           │   ├── SemesterServiceImpl.java
│   │   │           │   ├── StorageService.java
│   │   │           │   ├── StudyMaterialService.java
│   │   │           │   ├── StudyMaterialServiceImpl.java
│   │   │           │   ├── SubjectService.java
│   │   │           │   ├── SubjectServiceImpl.java
│   │   │           │   ├── SyllabusService.java
│   │   │           │   ├── SyllabusServiceImpl.java
│   │   │           │   ├── TimetableService.java
│   │   │           │   ├── TimetableServiceImpl.java
│   │   │           │   ├── UserService.java
│   │   │           │   └── UserServiceImpl.java
│   │   │           └── util/
│   │   │               └── FileValidationUtil.java
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── schema.sql
│   │       └── data.sql
│   └── test/
│       └── java/
│           └── com/
│               └── msustudyzone/
│                   ├── MSUStudyZoneApplicationTests.java
│                   └── util/
│                       └── FileValidationUtilTest.java
└── frontend/                           # Separate React Application
    ├── package.json
    ├── vite.config.js
    ├── index.html
    └── src/
        ├── App.jsx
        ├── main.jsx
        ├── index.css
        ├── api/
        │   └── client.js
        ├── context/
        │   └── AuthContext.jsx
        ├── components/
        │   ├── Alert.jsx
        │   ├── Navbar.jsx
        │   ├── ProtectedRoute.jsx
        │   └── Sidebar.jsx
        └── pages/
            ├── LandingPage.jsx
            ├── LoginPage.jsx
            ├── RegisterPage.jsx
            ├── admin/
            │   ├── AdminBranches.jsx
            │   ├── AdminDashboard.jsx
            │   ├── AdminMaterials.jsx
            │   ├── AdminSemesters.jsx
            │   ├── AdminStudents.jsx
            │   ├── AdminSubjects.jsx
            │   ├── AdminSyllabus.jsx
            │   └── AdminTimetable.jsx
            └── student/
                ├── StudentDashboard.jsx
                ├── StudentProfile.jsx
                ├── StudyMaterials.jsx
                ├── SyllabusTracker.jsx
                └── Timetable.jsx
```

---

## 🔒 Security Architecture Highlights

1. **Authentication & Session Management**:
   * Uses HTTP sessions (`JSESSIONID`) with `HttpOnly` and `SameSite=Strict`.
   * Passwords hashed using **BCrypt** with 10 cryptographic work factor rounds.
   * Passwords and hashes are **strictly omitted** from all DTO responses.
2. **CSRF Protection for SPA**:
   * `CookieCsrfTokenRepository.withHttpOnlyFalse()` issues an `XSRF-TOKEN` cookie readable by React.
   * `frontend/src/api/client.js` transparently passes this cookie back in the `X-XSRF-TOKEN` header on mutating requests (`POST`, `PUT`, `PATCH`, `DELETE`).
3. **Strict PDF Upload Verification**:
   * Inspects HTTP Content-Type (`application/pdf`).
   * Validates `.pdf` extension (case-insensitive).
   * Verifies the **first 4 bytes** of the binary stream matching `%PDF` (`0x25, 0x50, 0x44, 0x46`).
   * 20 MB ceiling enforced.
   * Filenames are sanitized and files are saved under UUIDs (`<uuid>.pdf`).
   * Destination path normalization prevents Directory Traversal attacks (`startsWith(uploadDir)`).
4. **Ownership & Academic Scope**:
   * Students cannot access or toggle other students' progress (`SecurityUtils.validateOwnershipOrAdmin`).
   * Downloads are strictly vetted: a student can only stream a PDF if the subject's `branch_id` and `semester_id` match their registered department.

---

## 🔑 Default Credentials

| Role | Email | Password | Academic Assignment |
| :--- | :--- | :--- | :--- |
| **ADMIN** | `admin@msu.ac.in` | `Admin@123` | Platform Administrator |
| **STUDENT** | `student@msu.ac.in` | `Student@123` | Computer Science & Engineering (Semester 3) |

*(The login screen also provides 1-click **Auto-Fill** buttons for both test accounts).*

---

## 🚀 Step-by-Step Run Instructions

### Prerequisites
1. **Java 21 JDK** or newer (`java -version`)
2. **Maven 3.8+** (`mvn -v`)
3. **Node.js 18+ & npm** (`node -v`)
4. **MySQL 8.0+** running locally on port `3306`

---

### Step 1: MySQL Database Setup
Open your MySQL terminal or Workbench and run:
```sql
CREATE DATABASE IF NOT EXISTS msu_study_zone CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

*(Note: Spring Boot will automatically execute `schema.sql` and `data.sql` upon the first startup).*

---

### Step 2: Configure Database Credentials
You can either pass environment variables or update `src/main/resources/application.properties`:
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/msu_study_zone?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
spring.datasource.username=root
spring.datasource.password=root
```
Or run with environment variables:
```bash
set DB_URL=jdbc:mysql://localhost:3306/msu_study_zone?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8
set DB_USERNAME=root
set DB_PASSWORD=your_mysql_password
```

---

### Step 3: Build & Start Spring Boot Backend
From the project root:
```bash
# Run unit tests and package jar
mvn clean package -DskipTests

# Start the Spring Boot Application
mvn spring-boot:run
```
The backend API will start on **`http://localhost:8080`**.

---

### Step 4: Start the React Frontend
Open a separate terminal, navigate to the `frontend` folder, install packages, and start Vite:
```bash
cd frontend

# Install dependencies (React 18, React Router v6, Vite)
npm install

# Start development server
npm run dev
```
Open your browser and visit: **`http://localhost:5173`**.

---

## 🌐 API Endpoint Catalog

### 1. Authentication & Catalog (`/api/auth`, `/api/public`)
| Method | URL | Allowed Role | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Public | Authenticates user and creates session |
| `POST` | `/api/auth/register` | Public | Self-registration for new students |
| `POST` | `/api/auth/logout` | Authenticated | Terminates session and clears cookies |
| `GET` | `/api/auth/me` | Authenticated | Returns currently authenticated user profile |
| `GET` | `/api/auth/csrf` | Public | Resolves active CSRF token |
| `GET` | `/api/public/branches` | Public | List all branches for registration dropdown |
| `GET` | `/api/public/branches/{id}/semesters`| Public | List semesters for selected branch |
| `GET` | `/api/public/subjects` | Public | List subjects by branch & semester |

### 2. Student APIs (`/api/student/**`)
| Method | URL | Description |
| :--- | :--- | :--- |
| `GET` | `/api/student/dashboard` | Aggregated dashboard (profile, subjects, materials, schedule, progress %) |
| `GET` | `/api/student/profile` | View profile details |
| `PUT` | `/api/student/profile` | Update student profile (full name, branch, semester) |
| `PUT` | `/api/student/profile/password` | Change password with current password verification |
| `GET` | `/api/student/materials` | Browse & search study materials in enrolled branch/semester |
| `GET` | `/api/student/materials/{id}` | View study material metadata |
| `GET` | `/api/student/materials/{id}/download` | Stream verified PDF (checks branch/semester enrollment) |
| `GET` | `/api/student/timetable` | Weekly timetable scoped to enrolled branch & semester |
| `GET` | `/api/student/syllabus` | Overall & per-subject syllabus completion percentage |
| `GET` | `/api/student/syllabus/subjects/{id}` | Detailed unit checklist and progress for single subject |
| `PUT` | `/api/student/syllabus/units/{id}/progress` | Mark or unmark a syllabus unit as completed |

### 3. Administrator APIs (`/api/admin/**`)
| Method | URL | Description |
| :--- | :--- | :--- |
| `GET` | `/api/admin/dashboard` | 6 system counters, recent uploads feed, recent student feed |
| `GET` | `/api/admin/branches` | List all branches |
| `POST` | `/api/admin/branches` | Create new branch |
| `PUT` | `/api/admin/branches/{id}` | Update branch metadata |
| `DELETE`| `/api/admin/branches/{id}` | Delete branch |
| `GET` | `/api/admin/semesters?branchId={id}` | List semesters for branch |
| `POST` | `/api/admin/semesters` | Create semester level |
| `PUT` | `/api/admin/semesters/{id}` | Update semester |
| `DELETE`| `/api/admin/semesters/{id}` | Delete semester |
| `GET` | `/api/admin/subjects` | List subjects (filter by branch & semester) |
| `POST` | `/api/admin/subjects` | Create subject mapped to branch + semester |
| `PUT` | `/api/admin/subjects/{id}` | Update subject |
| `DELETE`| `/api/admin/subjects/{id}` | Delete subject |
| `POST` | `/api/admin/materials` | Upload multipart PDF material (title, subject, file) |
| `GET` | `/api/admin/materials` | List/search all study materials |
| `PUT` | `/api/admin/materials/{id}` | Update material metadata |
| `DELETE`| `/api/admin/materials/{id}` | Delete material record + physical file from disk |
| `GET` | `/api/admin/materials/{id}/download`| Download PDF as administrator |
| `GET` | `/api/admin/timetable` | Query timetable by branch, semester, and day |
| `POST` | `/api/admin/timetable` | Schedule a lecture |
| `PUT` | `/api/admin/timetable/{id}` | Update lecture schedule |
| `DELETE`| `/api/admin/timetable/{id}` | Delete scheduled lecture |
| `GET` | `/api/admin/syllabus/subjects/{id}/units` | List syllabus units for subject |
| `POST` | `/api/admin/syllabus/units` | Create syllabus unit |
| `PUT` | `/api/admin/syllabus/units/{id}` | Update syllabus unit |
| `DELETE`| `/api/admin/syllabus/units/{id}` | Delete syllabus unit |
| `GET` | `/api/admin/students` | List/search students by name or email |
| `GET` | `/api/admin/students/{id}` | View student details |
| `PATCH` | `/api/admin/students/{id}/active` | Toggle student account active/inactive |

---

## ⚠️ Known Limitations & Out of Scope (v1)

* **Multi-Semester Enrollment**: Students are modeled under a single branch and semester per session.
* **Storage Cluster**: PDF files are stored on the local server filesystem. For multi-node cloud production, an S3/MinIO compatible object store adapter can replace `FileSystemStorageService`.
* **Out of Scope (v1)**: Quizzes, assignments, AI assistants, real-time push notifications, bookmarks, and question paper archives.

---

## 🔮 Suggested Next Steps (v2)

1. **Cloud Object Storage**: Add an AWS S3 / Google Cloud Storage provider implementing `StorageService`.
2. **Bulk Uploading & Extraction**: Support multi-file batch uploads and automatic PDF text extraction for full-text search.
3. **Faculty Role**: Add a dedicated `FACULTY` role with permissions to manage their assigned course syllabus and study materials directly.
4. **Push & Email Alerts**: Integrate JavaMailSender to notify students whenever new lecture materials are published for their subjects.
