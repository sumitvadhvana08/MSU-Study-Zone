# MSU Study Zone — Project Guide

This guide explains the **MSU Study Zone** codebase in simple English. Every detail comes directly from the code in this repository. Where something cannot be confirmed from the code, it is marked **Not confirmed**.

---

## 1. Overview

**Purpose:**  
MSU Study Zone is a web platform for students and administrators of **The Maharaja Sayajirao University of Baroda (MSU)** (Faculty of Technology & Engineering). It organizes study materials (PDF, PPT, PPTX), lecture timetables, and syllabus units by **Branch → Semester → Subject**.

**User types:**
* **Visitor (not logged in):** Can view the landing page, sign up as a student, sign in, and fetch public branch/semester/subject lists.
* **Student (`ROLE_STUDENT`):** Can view their dashboard, browse/view/download study materials for their branch and semester, view their weekly timetable, update their profile (name, branch, semester), and change their password. (Backend APIs for syllabus unit progress tracking also exist, but the student UI route currently redirects to Study Materials.)
* **Admin (`ROLE_ADMIN`):** Can view the admin dashboard and manage branches, semesters, subjects, study materials, timetable entries, syllabus units, and student accounts (view, search, activate/deactivate).

**Main features:**
* Email/password login and student self-registration
* Google Sign-In (verifies ID token `aud` and `email_verified` through Google's `tokeninfo` endpoint)
* Role-based access control (`STUDENT` and `ADMIN`) with session cookies and CSRF protection
* Study materials organized into 3 categories: `FACULTY_MATERIAL`, `SENIOR_NOTES`, and `PREVIOUS_YEAR_PAPERS`
* Document upload (PDF, PPT, PPTX up to 20 MB), inline browser view, and file download via Supabase Storage (private bucket) or local disk (dev)
* Weekly lecture timetable filtered by branch, semester, and day
* Admin syllabus unit management and backend student syllabus progress tracking
* Student directory search and account activation/deactivation
* Note: `README.md` still describes an older MySQL, PDF-only version of the project without Google Sign-In or material categories.

---

## 2. Technology Stack

| Layer | Technology | Version (from code) | Why it is used |
| :--- | :--- | :--- | :--- |
| **Frontend framework** | React (`react`, `react-dom`) | `^18.3.1` | Builds the single-page web UI |
| **Frontend routing** | React Router (`react-router-dom`) | `^6.26.2` | Client-side routes and role-protected page wrappers |
| **Frontend build/dev tool** | Vite (`vite`), `@vitejs/plugin-react` | `^5.4.2`, `^4.3.1` | Fast dev server, JSX build, and `/api` proxy to port `8080` |
| **Frontend types (dev)** | `@types/react`, `@types/react-dom` | `^18.3.5`, `^18.3.0` | Editor/type definitions in `frontend/package.json` |
| **Frontend styling** | Plain CSS (`frontend/src/index.css`) + inline styles | N/A | Custom MSU-themed design without a CSS framework |
| **Backend language** | Java | `21` | Configured in `pom.xml` (`<java.version>21</java.version>`) |
| **Backend framework** | Spring Boot (`spring-boot-starter-parent`) | `3.3.5` | Parent POM and auto-configuration |
| **Web / REST API** | `spring-boot-starter-web` | Managed by Boot `3.3.5` | REST controllers, embedded Tomcat, Jackson JSON |
| **Security / Auth** | `spring-boot-starter-security` | Managed by Boot `3.3.5` | Session auth, BCrypt hashing, CSRF, CORS, role checks |
| **Data access** | `spring-boot-starter-jdbc` | Managed by Boot `3.3.5` | Direct SQL with `JdbcTemplate` and HikariCP (no JPA/Hibernate) |
| **Validation** | `spring-boot-starter-validation` | Managed by Boot `3.3.5` | Jakarta bean validation on request DTOs |
| **Database** | PostgreSQL (Supabase-compatible SQL & config) | Driver `42.7.4` (managed by Boot `3.3.5`, `org.postgresql:postgresql`); server version **Not confirmed** | Relational storage with foreign keys, constraints, and RLS |
| **Build tool** | Apache Maven | Exact required version **Not confirmed** (no wrapper `mvnw` in repo) | Builds, tests, and packages the Spring Boot JAR |
| **Testing** | `spring-boot-starter-test`, `spring-security-test` | Managed by Boot `3.3.5` | JUnit 5 tests (`FileValidationUtilTest`, `MSUStudyZoneApplicationTests`) |
| **Authentication** | Spring Security HTTP Session + BCrypt (10 rounds) + Google Identity Services (`gsi/client`) | N/A | Stateful cookie login (`JSESSIONID`), password hashing, and optional Google Sign-In |
| **File storage** | Supabase Storage private bucket (`SupabaseStorageService`) or local disk (`FileSystemStorageService`) | Spring `RestClient` (built into Boot `3.3.5`) | Switched via `STORAGE_PROVIDER` (`supabase` for live, `local` for dev); saves object path only in `supabase` mode |
| **External APIs** | Google OAuth2 `tokeninfo` endpoint (`https://oauth2.googleapis.com/tokeninfo`), Google Identity Services script, Google Fonts (`Inter`) | N/A | Verifies Google ID tokens, renders Sign-In button, loads font |
| **Hosting** | **Not confirmed** | No `Dockerfile`, `Procfile`, `render.yaml`, or `vercel.json` in repo | Deployment target is not configured in code |

---

## 3. Project Structure

Build/dependency/IDE folders (`node_modules/`, `target/`, `.idea/`, `.github/modernize/`) are skipped or summarized briefly.

```text
MSU Study Zone 1.0/
├── pom.xml                               # Maven config: Java 21, Spring Boot 3.3.5, PostgreSQL driver
├── README.md                             # Older project overview (partially out of date)
├── .gitignore                            # Ignores target/, uploads/, node_modules/, dist/, .idea/, and .env files
├── .env.example                          # Backend environment variable template (names only)
├── package-lock.json                     # Empty root lockfile stub (no root package.json)
├── uploads/
│   └── materials/                        # Local disk storage for uploaded PDF/PPT/PPTX files (4 PDFs present)
├── .github/modernize/                    # Local tooling/hook scripts (not app runtime code)
├── src/
│   ├── main/
│   │   ├── java/com/msustudyzone/
│   │   │   ├── MSUStudyZoneApplication.java  # Spring Boot entry point
│   │   │   ├── config/
│   │   │   │   └── DatabaseInitializer.java  # Startup idempotent column migrations (no password resets)
│   │   │   ├── controller/               # 15 REST controllers (public, auth, student, admin)
│   │   │   │   ├── AuthController.java
│   │   │   │   ├── PublicCatalogController.java
│   │   │   │   ├── StudentDashboardController.java
│   │   │   │   ├── StudentProfileController.java
│   │   │   │   ├── StudentStudyMaterialController.java
│   │   │   │   ├── StudentSyllabusController.java
│   │   │   │   ├── StudentTimetableController.java
│   │   │   │   ├── AdminDashboardController.java
│   │   │   │   ├── AdminBranchController.java
│   │   │   │   ├── AdminSemesterController.java
│   │   │   │   ├── AdminSubjectController.java
│   │   │   │   ├── AdminStudyMaterialController.java
│   │   │   │   ├── AdminTimetableController.java
│   │   │   │   ├── AdminSyllabusController.java
│   │   │   │   └── AdminStudentController.java
│   │   │   ├── dto/                      # 27 immutable Java records (requests, responses, ApiResponse, ErrorResponse)
│   │   │   ├── exception/                # 4 custom exceptions + GlobalExceptionHandler
│   │   │   ├── model/                    # 10 domain classes/enums (User, Role, DayOfWeek, Branch, Semester, Subject, StudyMaterial, TimetableEntry, SyllabusUnit, StudentProgress)
│   │   │   ├── repository/               # 8 entity sets x 3 files (Interface, Jdbc*Repository, *RowMapper)
│   │   │   ├── security/
│   │   │   │   ├── SecurityConfig.java          # CORS, CSRF, sessions, route rules, BCrypt, logout
│   │   │   │   ├── CustomUserDetails.java       # Wraps User for Spring Security
│   │   │   │   ├── CustomUserDetailsService.java# Loads user by email
│   │   │   │   ├── JsonAuthenticationEntryPoint.java # JSON 401 handler
│   │   │   │   ├── JsonAccessDeniedHandler.java # JSON 403 handler
│   │   │   │   └── SecurityUtils.java           # Helpers to read current user & check ownership
│   │   │   ├── service/                  # Business logic & storage (10 Service/Impl pairs + StorageService/FileSystemStorageService)
│   │   │   │   ├── AuthService[Impl].java
│   │   │   │   ├── GoogleAuthService[Impl].java
│   │   │   │   ├── UserService[Impl].java
│   │   │   │   ├── BranchService[Impl].java
│   │   │   │   ├── SemesterService[Impl].java
│   │   │   │   ├── SubjectService[Impl].java
│   │   │   │   ├── StudyMaterialService[Impl].java
│   │   │   │   ├── TimetableService[Impl].java
│   │   │   │   ├── SyllabusService[Impl].java
│   │   │   │   ├── DashboardService[Impl].java
│   │   │   │   ├── StorageService.java
│   │   │   │   ├── FileSystemStorageService.java # Local disk storage (STORAGE_PROVIDER=local)
│   │   │   │   └── SupabaseStorageService.java   # Private bucket storage (STORAGE_PROVIDER=supabase)
│   │   │   └── util/
│   │   │       └── FileValidationUtil.java      # Size, extension, MIME, magic bytes, filename sanitization
│   │   └── resources/
│   │       ├── application.properties    # Server port, PostgreSQL/HikariCP, SQL init, Google & storage env vars
│   │       ├── schema.sql                # PostgreSQL DDL (8 tables, indexes, RLS enabled)
│   │       ├── seed-reference.sql        # Live-safe seed: branches and semesters only + sequence sync
│   │       ├── data.sql                  # Dev-only sample seed data (demo users, subjects, etc.)
│   │       └── static/                   # Legacy unused assets (css/style.css, js/api.js stub)
│   └── test/java/com/msustudyzone/
│       ├── MSUStudyZoneApplicationTests.java    # Checks @SpringBootApplication annotation
│       ├── service/
│       │   ├── GoogleAuthServiceImplTest.java   # Tests Google aud & email_verified rejection (mocked)
│       │   ├── StudyMaterialServiceImplTest.java# Tests branch/semester checks on getMaterialById
│       │   └── SupabaseStorageServiceTest.java  # Tests private bucket HTTP calls & path rules (loopback mock)
│       └── util/FileValidationUtilTest.java     # Unit tests for PDF/PPT/PPTX validation & filename cleanup
└── frontend/
    ├── package.json                      # React 18, React Router 6, Vite 5 scripts and dependencies
    ├── package-lock.json                 # Locked frontend dependencies
    ├── vite.config.js                    # Dev server on :5173 with /api proxy to http://localhost:8080
    ├── index.html                        # HTML shell, Inter font, Google GSI script
    ├── .env                              # Local env file (contains VITE_GOOGLE_CLIENT_ID)
    ├── .env.example                      # Template listing VITE_GOOGLE_CLIENT_ID
    └── src/
        ├── main.jsx                      # React root mount
        ├── App.jsx                       # Route definitions & ProtectedRoute guards
        ├── index.css                     # Global CSS variables, layout, cards, tables, modals, tabs, buttons
        ├── api/client.js                 # Fetch wrapper (cookies, X-XSRF-TOKEN, downloadFile, viewFile)
        ├── context/AuthContext.jsx       # Auth state (user, loading, login, googleLogin, register, logout)
        ├── components/
        │   ├── Alert.jsx                 # Dismissible success/error banner
        │   ├── Navbar.jsx                # Sticky top bar with logo, user info, auth buttons, sign out
        │   ├── Sidebar.jsx               # Role-based left navigation menu
        │   └── ProtectedRoute.jsx        # Auth & role guard wrapping Navbar + Sidebar + Outlet
        └── pages/
            ├── LandingPage.jsx           # Public homepage
            ├── LoginPage.jsx             # Email/password login + optional Google Sign-In button
            ├── RegisterPage.jsx          # Student signup with dynamic branch & semester dropdowns
            ├── student/
            │   ├── StudentDashboard.jsx  # Summary cards, today's lectures, recent materials, subjects
            │   ├── StudyMaterials.jsx    # 3-tier category tabs, subject filter, search, view/download
            │   ├── Timetable.jsx         # Weekly schedule with day filter buttons
            │   ├── SyllabusTracker.jsx   # Unit checklist UI (currently NOT routed in App.jsx)
            │   └── StudentProfile.jsx    # Edit name/branch/semester & change password
            └── admin/
                ├── AdminDashboard.jsx    # 6 counters, recent uploads, recent students
                ├── AdminBranches.jsx     # Branch CRUD table & modal
                ├── AdminSemesters.jsx    # Semester CRUD per branch
                ├── AdminSubjects.jsx     # Subject CRUD per branch & semester
                ├── AdminMaterials.jsx    # Upload PDF/PPT/PPTX, filter, view, download, edit metadata, delete
                ├── AdminTimetable.jsx    # Lecture schedule CRUD per branch & semester
                ├── AdminSyllabus.jsx     # Syllabus unit CRUD per branch, semester & subject
                └── AdminStudents.jsx     # Student search & activate/deactivate toggle
```

---

## 4. Architecture

The frontend is a React SPA running in the browser. It sends JSON and multipart requests to the Spring Boot REST API using cookie-based sessions (`JSESSIONID`) and a CSRF cookie/header pair (`XSRF-TOKEN` / `X-XSRF-TOKEN`). In local development, Vite proxies `/api/*` to `http://localhost:8080`.

Inside the backend, requests flow strictly through layers:
**Controller → Service (`@Transactional`) → Repository (`JdbcTemplate` + `RowMapper`) → PostgreSQL.**

Uploaded files are handled through `StorageService`: either `SupabaseStorageService` (private Supabase Storage bucket over HTTPS, backend-only service role key) when `STORAGE_PROVIDER=supabase`, or `FileSystemStorageService` (local disk) when `STORAGE_PROVIDER=local`. File metadata and paths are saved in PostgreSQL. Google Sign-In calls Google's external `tokeninfo` endpoint from the backend and verifies `aud` and `email_verified`.

```mermaid
flowchart LR
    User["Browser (Student / Admin)"]
    FE["React 18 SPA (Vite :5173)"]
    GSI["Google Identity Services"]
    Fonts["Google Fonts (Inter)"]

    subgraph BE["Spring Boot 3.3.5 Backend (:8080)"]
        Sec["SecurityConfig (Session, CSRF, CORS, RBAC)"]
        Ctrl["REST Controllers (15)"]
        Svc["Service Layer (11 pairs)"]
        Repo["JDBC Repositories (JdbcTemplate + RowMapper)"]
        Val["FileValidationUtil"]
        Store["StorageService (Supabase or Local)"]
        Ex["GlobalExceptionHandler"]
    end

    DB[("PostgreSQL / Supabase DB (8 tables)")]
    SupaStore[("Supabase Storage (Private Bucket)")]
    Disk[("Local Disk (./uploads/materials)")]
    GoogleAPI["Google OAuth2 tokeninfo API"]

    User --> FE
    FE -->|"Loads GSI script"| GSI
    FE -->|"Loads font"| Fonts
    FE -->|"/api/* (JSESSIONID + X-XSRF-TOKEN)"| Sec
    Sec --> Ctrl
    Ctrl --> Svc
    Svc --> Repo
    Svc --> Val
    Svc --> Store
    Svc -->|"Verify ID token"| GoogleAPI
    Repo -->|"JDBC + HikariCP"| DB
    Store -->|"STORAGE_PROVIDER=supabase"| SupaStore
    Store -.->|"STORAGE_PROVIDER=local"| Disk
    Ctrl -.->|"Errors"| Ex
```

---

## 5. User Flows

### 5.1 App Load / Session Check
1. `frontend/src/main.jsx` mounts `App.jsx`, which wraps routes in `AuthProvider` (`frontend/src/context/AuthContext.jsx`).
2. `AuthProvider` runs `checkCurrentUser()` inside `useEffect`, calling `request('/api/auth/me')` (`frontend/src/api/client.js`).
3. Backend `AuthController.getCurrentUser()` calls `UserServiceImpl.getCurrentUserProfile()`, which reads the user ID via `SecurityUtils.getCurrentUserId()` and fetches the user with `JdbcUserRepository.findById()`.
4. On `200`, `user` is stored in context. On `401` (returned by `JsonAuthenticationEntryPoint`), `user` is set to `null`.

### 5.2 Student Signup (Registration)
1. User opens `/register` (`RegisterPage.jsx`).
2. `loadBranches()` calls `GET /api/public/branches` → `PublicCatalogController.getBranches()` → `BranchServiceImpl.getAllBranches()` → `JdbcBranchRepository.findAll()`.
3. Selecting a branch runs `loadSemesters()` → `GET /api/public/branches/{branchId}/semesters` → `PublicCatalogController.getSemestersByBranch()` → `SemesterServiceImpl.getSemestersByBranchId()`.
4. Submitting the form calls `handleSubmit()` → `AuthContext.register()` → `POST /api/auth/register`.
5. `AuthController.register()` validates `RegisterRequest` and calls `UserServiceImpl.registerStudent()`.
6. `registerStudent()` checks `JdbcUserRepository.existsByEmail()`, hashes the password with `BCryptPasswordEncoder(10)`, sets role `STUDENT` and `active = true`, and saves via `JdbcUserRepository.save()`.
7. Frontend shows success message and redirects to `/login` after 1.5 seconds.

### 5.3 Login (Email & Password)
1. User submits `/login` (`LoginPage.jsx`) → `handleSubmit()` → `AuthContext.login(email, password)` → `POST /api/auth/login`.
2. `AuthController.login()` calls `AuthServiceImpl.login()`.
3. `AuthenticationManager` authenticates via `DaoAuthenticationProvider` → `CustomUserDetailsService.loadUserByUsername()` → `JdbcUserRepository.findByEmail()`. Disabled users fail (`isEnabled()` returns `active`).
4. `AuthServiceImpl.login()` saves the `SecurityContext` into the HTTP session via `HttpSessionSecurityContextRepository`.
5. Frontend stores `user` in `AuthContext` and navigates to `/admin/dashboard` (`ADMIN`) or `/student/dashboard` (`STUDENT`).

### 5.4 Login (Google Sign-In)
1. `index.html` loads Google's `gsi/client` script.
2. In `LoginPage.jsx`, the Google Sign-In button and divider are rendered only when `VITE_GOOGLE_CLIENT_ID` is set. (No manual token prompt fallback exists.)
3. Callback `handleGoogleCredentialResponse()` calls `AuthContext.googleLogin(credential)` → `POST /api/auth/google`.
4. `AuthController.googleLogin()` calls `GoogleAuthServiceImpl.authenticateGoogleUser()`.
5. `verifyGoogleToken()` rejects blank server `GOOGLE_CLIENT_ID`, calls `GET https://oauth2.googleapis.com/tokeninfo?id_token=<credential>`, verifies `sub` and `email` are present, rejects missing/mismatched `aud`, and rejects unless `email_verified` is `true` (boolean or `"true"` string).
6. It looks up the user by `google_id` (`findByGoogleId()`), else by `email` (`findByEmail()`) and links Google info via `updateGoogleDetails()`, else creates a new `STUDENT` with a random UUID password hash (`save()`).
7. It saves the `SecurityContext` into the HTTP session and returns `UserResponse`.

### 5.5 Logout
1. User clicks **Sign Out** in `Navbar.jsx` → `handleLogout()` → `AuthContext.logout()` → `POST /api/auth/logout`.
2. Spring Security's logout filter (configured in `SecurityConfig.java`) handles `/api/auth/logout`, invalidates the session, deletes `JSESSIONID` and `XSRF-TOKEN` cookies, and returns HTTP `200` (via `HttpStatusReturningLogoutSuccessHandler`). This intercepts the request before `AuthController.logout()` executes.
3. Frontend clears `user` in context and navigates to `/login`.

### 5.6 Student Features
* **Dashboard (`/student/dashboard`, `StudentDashboard.jsx`):**
  1. Calls `GET /api/student/dashboard` → `StudentDashboardController.getStudentDashboard()` → `DashboardServiceImpl.getStudentDashboard()`.
  2. Service verifies ownership (`SecurityUtils.validateOwnershipOrAdmin()`), fetches profile (`JdbcUserRepository.findById()`), enrolled subjects (`JdbcSubjectRepository.findByBranchIdAndSemesterId()`), top 5 materials (`JdbcStudyMaterialRepository.findAll()` then `.limit(5)`), today's timetable or first 5 weekly lectures (`JdbcTimetableRepository.findByBranchAndSemester()`), and unit counts (`JdbcStudentProgressRepository`).
  3. Clicking **View** / **Download** calls `viewFile()` or `downloadFile()` in `api/client.js`.
* **Study Materials (`/student/materials`, `StudyMaterials.jsx`):**
  1. `loadSubjects()` calls `GET /api/student/dashboard` to populate the subject dropdown.
  2. `loadMaterials()` calls `GET /api/student/materials` with optional `subjectId`, `search`, `materialType` → `StudentStudyMaterialController.listStudentMaterials()` → `StudyMaterialServiceImpl.listMaterialsForCurrentStudent()` (scoped to the student's `branchId` and `semesterId`).
  3. **Metadata / View Online / Download:** `GET /api/student/materials/{id}`, `/{id}/view` (`inline`), and `/{id}/download` (`attachment`) all call `StudyMaterialServiceImpl.validateStudentAccess()` to confirm branch and semester match before returning metadata or streaming via `StorageService.loadAsResource()`.
* **Timetable (`/student/timetable`, `Timetable.jsx`):**
  1. Calls `GET /api/student/timetable` (optional `?dayOfWeek=`) → `StudentTimetableController.getStudentTimetable()` → `TimetableServiceImpl.getStudentTimetable()` → `JdbcTimetableRepository.findByBranchAndSemester()`.
  2. Groups entries by `dayOfWeek` and displays cards.
* **Syllabus Progress (Backend + unused UI `SyllabusTracker.jsx`):**
  1. `/student/syllabus` currently redirects to `/student/materials` in `App.jsx`.
  2. If `SyllabusTracker.jsx` were routed, it calls `GET /api/student/syllabus` → `StudentSyllabusController.getOverallProgress()` → `SyllabusServiceImpl.getStudentOverallProgress()`, and toggles units with `PUT /api/student/syllabus/units/{unitId}/progress` → `toggleUnitProgress()` → `JdbcStudentProgressRepository.upsertProgress()`.
* **Profile & Password (`/student/profile`, `StudentProfile.jsx`):**
  1. Loads branches and semesters from `/api/public/branches` and `/api/public/branches/{bId}/semesters`.
  2. **Save Profile Changes** calls `PUT /api/student/profile` → `StudentProfileController.updateProfile()` → `UserServiceImpl.updateProfile()` → `JdbcUserRepository.updateProfile()`, then `refreshUser()`.
  3. **Update Password** calls `PUT /api/student/profile/password` → `StudentProfileController.changePassword()` → `UserServiceImpl.changePassword()` (checks current password, checks new differs from current, saves BCrypt hash).

### 5.7 Admin Actions
* **Dashboard (`/admin/dashboard`, `AdminDashboard.jsx`):** Calls `GET /api/admin/dashboard` → `AdminDashboardController.getDashboardStats()` → `DashboardServiceImpl.getAdminDashboardStats()`. Loads 6 counts, 5 recent uploads (`findRecent(5)`), and 5 recent students (`findRecentStudents(5)`).
* **Manage Branches (`/admin/branches`, `AdminBranches.jsx`):** CRUD via `AdminBranchController` → `BranchServiceImpl` → `JdbcBranchRepository` (`GET`, `POST`, `PUT`, `DELETE`).
* **Manage Semesters (`/admin/semesters`, `AdminSemesters.jsx`):** Lists semesters per selected branch and performs CRUD via `AdminSemesterController` → `SemesterServiceImpl` → `JdbcSemesterRepository`.
* **Manage Subjects (`/admin/subjects`, `AdminSubjects.jsx`):** Filters by branch/semester and performs CRUD via `AdminSubjectController` → `SubjectServiceImpl` → `JdbcSubjectRepository` (validates semester belongs to branch and code is unique per branch+semester).
* **Manage Study Materials (`/admin/materials`, `AdminMaterials.jsx`):**
  * **Upload:** Submits `FormData` to `POST /api/admin/materials` → `AdminStudyMaterialController.uploadMaterial()` → `StudyMaterialServiceImpl.uploadMaterial()` → `FileValidationUtil.validateDocument()` (20 MB max, `.pdf`/`.ppt`/`.pptx`, MIME + magic bytes) → `StorageService.store()` (UUID object name; local disk or private Supabase bucket) → `JdbcStudyMaterialRepository.save()`.
  * **Filter / View / Download:** Uses `GET /api/admin/materials`, `/{id}/view`, and `/{id}/download`.
  * **Edit Metadata:** `PUT /api/admin/materials/{id}` → `updateMetadata()` → `JdbcStudyMaterialRepository.updateMetadata()`.
  * **Delete:** `DELETE /api/admin/materials/{id}` → `deleteMaterial()` → deletes DB row then calls `StorageService.delete()`.
* **Manage Timetable (`/admin/timetable`, `AdminTimetable.jsx`):** Filters by branch/semester and performs CRUD via `AdminTimetableController` → `TimetableServiceImpl` (checks `startTime < endTime`, branch/semester/subject match) → `JdbcTimetableRepository`.
* **Manage Syllabus Units (`/admin/syllabus`, `AdminSyllabus.jsx`):** Selects branch/semester/subject and performs CRUD via `AdminSyllabusController` → `SyllabusServiceImpl` → `JdbcSyllabusUnitRepository`.
* **Manage Students (`/admin/students`, `AdminStudents.jsx`):** Searches students via `GET /api/admin/students?search=` and toggles `active` via `PATCH /api/admin/students/{id}/active` → `AdminStudentController.toggleActive()` → `UserServiceImpl.updateActiveStatus()` (refuses non-`STUDENT` accounts).

---

## 6. Pages and Routes

Defined in `frontend/src/App.jsx` using `ProtectedRoute.jsx`.

| URL Path | Component / File | Who can access | Notes |
| :--- | :--- | :--- | :--- |
| `/` | `frontend/src/pages/LandingPage.jsx` | Public | Hero + 3 feature cards + footer |
| `/login` | `frontend/src/pages/LoginPage.jsx` | Public | Email login + optional Google button (shown only if `VITE_GOOGLE_CLIENT_ID` is set) |
| `/register` | `frontend/src/pages/RegisterPage.jsx` | Public | Student registration form |
| `/student` | Redirect → `/student/dashboard` | `STUDENT` | Protected by `ProtectedRoute requiredRole="STUDENT"` |
| `/student/dashboard` | `frontend/src/pages/student/StudentDashboard.jsx` | `STUDENT` | Stats, schedule, materials, subjects |
| `/student/materials` | `frontend/src/pages/student/StudyMaterials.jsx` | `STUDENT` | 3-tier material browser |
| `/student/timetable` | `frontend/src/pages/student/Timetable.jsx` | `STUDENT` | Weekly lecture schedule |
| `/student/syllabus` | Redirect → `/student/materials` | `STUDENT` | `SyllabusTracker.jsx` is imported in `App.jsx` but NOT rendered |
| `/student/profile` | `frontend/src/pages/student/StudentProfile.jsx` | `STUDENT` | Profile edit + password change |
| `/admin` | Redirect → `/admin/dashboard` | `ADMIN` | Protected by `ProtectedRoute requiredRole="ADMIN"` |
| `/admin/dashboard` | `frontend/src/pages/admin/AdminDashboard.jsx` | `ADMIN` | 6 counters + recent feeds |
| `/admin/branches` | `frontend/src/pages/admin/AdminBranches.jsx` | `ADMIN` | Branch management |
| `/admin/semesters` | `frontend/src/pages/admin/AdminSemesters.jsx` | `ADMIN` | Semester management |
| `/admin/subjects` | `frontend/src/pages/admin/AdminSubjects.jsx` | `ADMIN` | Subject management |
| `/admin/materials` | `frontend/src/pages/admin/AdminMaterials.jsx` | `ADMIN` | Material upload and management |
| `/admin/timetable` | `frontend/src/pages/admin/AdminTimetable.jsx` | `ADMIN` | Timetable management |
| `/admin/syllabus` | `frontend/src/pages/admin/AdminSyllabus.jsx` | `ADMIN` | Syllabus unit management |
| `/admin/students` | `frontend/src/pages/admin/AdminStudents.jsx` | `ADMIN` | Student directory & status toggle |
| `*` (fallback) | Redirect → `/` | Public | Unknown URLs return to landing page |

*(If a logged-in `ADMIN` opens a `/student/*` URL, `ProtectedRoute` redirects them to `/admin/dashboard`, and vice versa. Unauthenticated users are redirected to `/login`.)*

---

## 7. API Endpoints

Standard JSON success envelope (`ApiResponse<T>`): `{ "success": true, "message": "...", "data": ... }` (`data` omitted if `null`).  
Standard error envelope (`ErrorResponse`): `{ "status": 400, "error": "...", "message": "...", "details": [...], "timestamp": "..." }`.

### 7.1 Authentication (`/api/auth`) — `AuthController.java`
| Method | Path | Access | Input | Output |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Public (CSRF ignored) | JSON `LoginRequest` (`email`, `password`) | `ApiResponse<UserResponse>` + sets `JSESSIONID` |
| `POST` | `/api/auth/google` | Public (CSRF ignored) | JSON `GoogleLoginRequest` (`credential`, optional `branchId`, `semesterId`) | `ApiResponse<UserResponse>` + sets `JSESSIONID` |
| `POST` | `/api/auth/register` | Public (CSRF ignored) | JSON `RegisterRequest` (`fullName`, `email`, `password`, `branchId`, `semesterId`) | `201` `ApiResponse<UserResponse>` |
| `POST` | `/api/auth/logout` | Public (CSRF ignored) | None | Intercepted by Spring Security logout filter: `200`, clears `JSESSIONID` & `XSRF-TOKEN` |
| `GET` | `/api/auth/me` | Authenticated (via `SecurityUtils` check; route is `permitAll`) | None | `ApiResponse<UserResponse>` (or `401` if not logged in) |
| `GET` | `/api/auth/csrf` | Public | None | `ApiResponse<String>` (CSRF token value + `XSRF-TOKEN` cookie) |

### 7.2 Public Catalog (`/api/public`) — `PublicCatalogController.java`
| Method | Path | Access | Input | Output |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/public/branches` | Public | None | `ApiResponse<List<BranchResponse>>` |
| `GET` | `/api/public/branches/{branchId}/semesters` | Public | Path `branchId` | `ApiResponse<List<SemesterResponse>>` |
| `GET` | `/api/public/subjects` | Public | Query `branchId`, `semesterId` | `ApiResponse<List<SubjectResponse>>` |

### 7.3 Student Endpoints (`/api/student/**`, requires `ROLE_STUDENT`)
| Method | Path | Input | Output | Controller |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/student/dashboard` | None | `ApiResponse<StudentDashboardResponse>` | `StudentDashboardController.java` |
| `GET` | `/api/student/profile` | None | `ApiResponse<UserResponse>` | `StudentProfileController.java` |
| `PUT` | `/api/student/profile` | JSON `UpdateProfileRequest` (`fullName`, `branchId`, `semesterId`) | `ApiResponse<UserResponse>` | `StudentProfileController.java` |
| `PUT` | `/api/student/profile/password` | JSON `ChangePasswordRequest` (`currentPassword`, `newPassword`) | `ApiResponse<Void>` | `StudentProfileController.java` |
| `GET` | `/api/student/materials` | Optional query `subjectId`, `search`, `materialType` | `ApiResponse<List<StudyMaterialResponse>>` | `StudentStudyMaterialController.java` |
| `GET` | `/api/student/materials/{id}` | Path `id` | `ApiResponse<StudyMaterialResponse>` | `StudentStudyMaterialController.java` |
| `GET` | `/api/student/materials/{id}/download` | Path `id` | Binary stream (`Content-Disposition: attachment`) | `StudentStudyMaterialController.java` |
| `GET` | `/api/student/materials/{id}/view` | Path `id` | Binary stream (`Content-Disposition: inline`) | `StudentStudyMaterialController.java` |
| `GET` | `/api/student/timetable` | Optional query `dayOfWeek` | `ApiResponse<List<TimetableResponse>>` | `StudentTimetableController.java` |
| `GET` | `/api/student/syllabus` | None | `ApiResponse<OverallProgressResponse>` | `StudentSyllabusController.java` |
| `GET` | `/api/student/syllabus/subjects/{subjectId}` | Path `subjectId` | `ApiResponse<SubjectProgressResponse>` | `StudentSyllabusController.java` |
| `PUT` | `/api/student/syllabus/units/{unitId}/progress` | Path `unitId`, JSON `ProgressToggleRequest` (`completed`) | `ApiResponse<UnitProgressResponse>` | `StudentSyllabusController.java` |

### 7.4 Admin Endpoints (`/api/admin/**`, requires `ROLE_ADMIN`)
| Method | Path | Input | Output | Controller |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/admin/dashboard` | None | `ApiResponse<AdminDashboardResponse>` | `AdminDashboardController.java` |
| `GET` | `/api/admin/branches` | None | `ApiResponse<List<BranchResponse>>` | `AdminBranchController.java` |
| `GET` | `/api/admin/branches/{id}` | Path `id` | `ApiResponse<BranchResponse>` | `AdminBranchController.java` |
| `POST` | `/api/admin/branches` | JSON `BranchRequest` (`name`, `description`) | `201` `ApiResponse<BranchResponse>` | `AdminBranchController.java` |
| `PUT` | `/api/admin/branches/{id}` | Path `id`, JSON `BranchRequest` | `ApiResponse<BranchResponse>` | `AdminBranchController.java` |
| `DELETE` | `/api/admin/branches/{id}` | Path `id` | `ApiResponse<Void>` | `AdminBranchController.java` |
| `GET` | `/api/admin/semesters` | Query `branchId` (required) | `ApiResponse<List<SemesterResponse>>` | `AdminSemesterController.java` |
| `GET` | `/api/admin/semesters/{id}` | Path `id` | `ApiResponse<SemesterResponse>` | `AdminSemesterController.java` |
| `POST` | `/api/admin/semesters` | JSON `SemesterRequest` (`semesterNumber` 1–12, `branchId`) | `201` `ApiResponse<SemesterResponse>` | `AdminSemesterController.java` |
| `PUT` | `/api/admin/semesters/{id}` | Path `id`, JSON `SemesterRequest` | `ApiResponse<SemesterResponse>` | `AdminSemesterController.java` |
| `DELETE` | `/api/admin/semesters/{id}` | Path `id` | `ApiResponse<Void>` | `AdminSemesterController.java` |
| `GET` | `/api/admin/subjects` | Optional query `branchId`, `semesterId`, `search` | `ApiResponse<List<SubjectResponse>>` | `AdminSubjectController.java` |
| `GET` | `/api/admin/subjects/{id}` | Path `id` | `ApiResponse<SubjectResponse>` | `AdminSubjectController.java` |
| `POST` | `/api/admin/subjects` | JSON `SubjectRequest` (`name`, `code`, `branchId`, `semesterId`) | `201` `ApiResponse<SubjectResponse>` | `AdminSubjectController.java` |
| `PUT` | `/api/admin/subjects/{id}` | Path `id`, JSON `SubjectRequest` | `ApiResponse<SubjectResponse>` | `AdminSubjectController.java` |
| `DELETE` | `/api/admin/subjects/{id}` | Path `id` | `ApiResponse<Void>` | `AdminSubjectController.java` |
| `POST` | `/api/admin/materials` | Multipart: `title`, optional `description`, `subjectId`, `materialType` (default `FACULTY_MATERIAL`), `file` | `201` `ApiResponse<StudyMaterialResponse>` | `AdminStudyMaterialController.java` |
| `GET` | `/api/admin/materials` | Optional query `branchId`, `semesterId`, `subjectId`, `search`, `materialType` | `ApiResponse<List<StudyMaterialResponse>>` | `AdminStudyMaterialController.java` |
| `GET` | `/api/admin/materials/{id}` | Path `id` | `ApiResponse<StudyMaterialResponse>` | `AdminStudyMaterialController.java` |
| `PUT` | `/api/admin/materials/{id}` | Path `id`, JSON `StudyMaterialUpdateRequest` (`title`, `description`, `subjectId`, `materialType`) | `ApiResponse<StudyMaterialResponse>` | `AdminStudyMaterialController.java` |
| `DELETE` | `/api/admin/materials/{id}` | Path `id` | `ApiResponse<Void>` | `AdminStudyMaterialController.java` |
| `GET` | `/api/admin/materials/{id}/download` | Path `id` | Binary stream (`attachment`) | `AdminStudyMaterialController.java` |
| `GET` | `/api/admin/materials/{id}/view` | Path `id` | Binary stream (`inline`) | `AdminStudyMaterialController.java` |
| `GET` | `/api/admin/timetable` | Query `branchId`, `semesterId` (required), optional `dayOfWeek` | `ApiResponse<List<TimetableResponse>>` | `AdminTimetableController.java` |
| `GET` | `/api/admin/timetable/{id}` | Path `id` | `ApiResponse<TimetableResponse>` | `AdminTimetableController.java` |
| `POST` | `/api/admin/timetable` | JSON `TimetableRequest` (`branchId`, `semesterId`, `subjectId`, `dayOfWeek`, optional `lectureDate`, `startTime`, `endTime`, `classroom`, optional `facultyName`) | `201` `ApiResponse<TimetableResponse>` | `AdminTimetableController.java` |
| `PUT` | `/api/admin/timetable/{id}` | Path `id`, JSON `TimetableRequest` | `ApiResponse<TimetableResponse>` | `AdminTimetableController.java` |
| `DELETE` | `/api/admin/timetable/{id}` | Path `id` | `ApiResponse<Void>` | `AdminTimetableController.java` |
| `GET` | `/api/admin/syllabus/subjects/{subjectId}/units` | Path `subjectId` | `ApiResponse<List<SyllabusUnitResponse>>` | `AdminSyllabusController.java` |
| `GET` | `/api/admin/syllabus/units/{id}` | Path `id` | `ApiResponse<SyllabusUnitResponse>` | `AdminSyllabusController.java` |
| `POST` | `/api/admin/syllabus/units` | JSON `SyllabusUnitRequest` (`subjectId`, `unitNumber`, `unitTitle`) | `201` `ApiResponse<SyllabusUnitResponse>` | `AdminSyllabusController.java` |
| `PUT` | `/api/admin/syllabus/units/{id}` | Path `id`, JSON `SyllabusUnitRequest` | `ApiResponse<SyllabusUnitResponse>` | `AdminSyllabusController.java` |
| `DELETE` | `/api/admin/syllabus/units/{id}` | Path `id` | `ApiResponse<Void>` | `AdminSyllabusController.java` |
| `GET` | `/api/admin/students` | Optional query `search` | `ApiResponse<List<UserResponse>>` | `AdminStudentController.java` |
| `GET` | `/api/admin/students/{id}` | Path `id` | `ApiResponse<UserResponse>` | `AdminStudentController.java` |
| `PATCH` | `/api/admin/students/{id}/active` | Path `id`, JSON `ToggleActiveRequest` (`active`) | `ApiResponse<UserResponse>` | `AdminStudentController.java` |

---

## 8. Database

Defined for **PostgreSQL / Supabase** in `src/main/resources/schema.sql` and seeded by `src/main/resources/data.sql`. Every table uses `BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY` for `id`.

### Tables and Columns

1. **`branches`**
   * `id` (`BIGINT` PK), `name` (`VARCHAR(100)` NOT NULL, UNIQUE), `description` (`TEXT`), `created_at` (`TIMESTAMP`).
2. **`semesters`**
   * `id` (`BIGINT` PK), `semester_number` (`INT` NOT NULL), `branch_id` (`BIGINT` NOT NULL, FK → `branches.id` `ON DELETE CASCADE`), `created_at` (`TIMESTAMP`).
   * Unique: `(branch_id, semester_number)`.
3. **`users`**
   * `id` (`BIGINT` PK), `full_name` (`VARCHAR(100)` NOT NULL), `email` (`VARCHAR(150)` NOT NULL, UNIQUE), `password_hash` (`VARCHAR(255)` NOT NULL), `role` (`VARCHAR(20)` NOT NULL, `CHECK IN ('STUDENT','ADMIN')`), `branch_id` (`BIGINT` NULL, FK → `branches.id` `ON DELETE SET NULL`), `semester_id` (`BIGINT` NULL, FK → `semesters.id` `ON DELETE SET NULL`), `active` (`BOOLEAN` DEFAULT `TRUE`), `google_id` (`VARCHAR(100)` NULL, UNIQUE), `picture_url` (`VARCHAR(500)` NULL), `auth_provider` (`VARCHAR(20)` DEFAULT `'LOCAL'`), `created_at` (`TIMESTAMP`).
   * Indexes: `idx_users_branch_sem`, `idx_users_role_active`.
4. **`subjects`**
   * `id` (`BIGINT` PK), `name` (`VARCHAR(150)` NOT NULL), `code` (`VARCHAR(50)` NOT NULL), `branch_id` (`BIGINT` NOT NULL, FK → `branches.id` `ON DELETE CASCADE`), `semester_id` (`BIGINT` NOT NULL, FK → `semesters.id` `ON DELETE CASCADE`), `created_at` (`TIMESTAMP`).
   * Unique: `(branch_id, semester_id, code)`. Index: `idx_subjects_branch_sem`.
5. **`study_materials`**
   * `id` (`BIGINT` PK), `title` (`VARCHAR(200)` NOT NULL), `description` (`TEXT`), `subject_id` (`BIGINT` NOT NULL, FK → `subjects.id` `ON DELETE CASCADE`), `material_type` (`VARCHAR(50)` DEFAULT `'FACULTY_MATERIAL'`), `file_name` (`VARCHAR(255)` NOT NULL), `stored_file_path` (`VARCHAR(500)` NOT NULL), `file_size` (`BIGINT` NOT NULL), `uploaded_by` (`BIGINT` NOT NULL, FK → `users.id` `ON DELETE RESTRICT`), `uploaded_at` (`TIMESTAMP`).
   * Indexes: `idx_study_materials_subject`, `idx_study_materials_uploaded_at`.
6. **`timetable`**
   * `id` (`BIGINT` PK), `branch_id` (`BIGINT` FK → `branches.id` CASCADE), `semester_id` (`BIGINT` FK → `semesters.id` CASCADE), `subject_id` (`BIGINT` FK → `subjects.id` CASCADE), `day_of_week` (`VARCHAR(15)` NOT NULL, `CHECK` Monday–Sunday), `lecture_date` (`DATE` NULL), `start_time` (`TIME` NOT NULL), `end_time` (`TIME` NOT NULL), `classroom` (`VARCHAR(50)` NOT NULL), `faculty_name` (`VARCHAR(100)` NULL), `created_at` (`TIMESTAMP`).
   * Index: `idx_timetable_branch_sem_day`.
7. **`syllabus_units`**
   * `id` (`BIGINT` PK), `subject_id` (`BIGINT` NOT NULL, FK → `subjects.id` `ON DELETE CASCADE`), `unit_number` (`INT` NOT NULL), `unit_title` (`VARCHAR(250)` NOT NULL), `created_at` (`TIMESTAMP`).
   * Unique: `(subject_id, unit_number)`. Index: `idx_syllabus_units_subject`.
8. **`student_progress`**
   * `id` (`BIGINT` PK), `student_id` (`BIGINT` NOT NULL, FK → `users.id` `ON DELETE CASCADE`), `unit_id` (`BIGINT` NOT NULL, FK → `syllabus_units.id` `ON DELETE CASCADE`), `completed` (`BOOLEAN` DEFAULT `FALSE`), `completed_at` (`TIMESTAMP` NULL).
   * Unique: `(student_id, unit_id)`. Index: `idx_student_progress_student`.

### Relationships
* `branches` 1 → N `semesters`, `subjects`, `timetable`, `users`
* `semesters` 1 → N `subjects`, `timetable`, `users`
* `subjects` 1 → N `study_materials`, `timetable`, `syllabus_units`
* `users` 1 → N `study_materials` (via `uploaded_by`) and 1 → N `student_progress`
* `syllabus_units` 1 → N `student_progress`

### Seed Data (`seed-reference.sql` vs `data.sql`)
* **`seed-reference.sql` (live-safe):** Contains **only** the 12 MSU FTE branches and 2 CSE semesters (3 and 4). Contains **no** users, passwords, or sample records. Safe to run twice (`ON CONFLICT DO NOTHING`) and syncs `branches` and `semesters` identity sequences with `setval(pg_get_serial_sequence(...))`.
* **`data.sql` (local dev only):** Contains the branches, semesters, 2 default demo accounts (credentials omitted), 6 CSE subjects, 10 syllabus units, 6 timetable entries, and 3 completed progress rows. Do **not** run on live Supabase.
* `DatabaseInitializer.java` checks `information_schema.columns` on startup (`ADD COLUMN IF NOT EXISTS` for `google_id`, `picture_url`, `auth_provider`, `material_type`). It no longer resets any account passwords.

### Database Security Rules
* **Row-Level Security (RLS):** `schema.sql` runs `ALTER TABLE ... ENABLE ROW LEVEL SECURITY;` on all 8 tables with **no** `anon`/`authenticated` policies. This blocks direct Supabase Data API access while allowing Spring Boot's privileged JDBC role to read and write normally.
* **SQL injection defense:** All `Jdbc*Repository` classes use `?` prepared statement placeholders.
* **Password storage:** Passwords are stored as BCrypt hashes (`password_hash`) and omitted from `UserResponse`.

---

## 9. UI Design

Defined mainly in `frontend/src/index.css` plus inline styles in components and pages.

* **Colors (CSS variables in `:root`):**
  * Primary MSU Navy: `--primary: #0b3c5d`, hover `#08283f`, light `#e8f0fe`
  * Secondary Blue: `--secondary: #1d65a6`
  * Accent Gold: `--accent: #d99b00`, light `#fff4d9`
  * Status colors: Success `#10b981` (`#ecfdf5`), Danger `#ef4444` (`#fef2f2`), Warning `#f59e0b` (`#fffbeb`)
  * Neutrals: Page background `#f8fafc`, cards `#ffffff`, borders `#e2e8f0`, text `#0f172a` / muted `#64748b` / light `#94a3b8`
  * Inline badge accents: PDF badge `#ef4444`, PPT badge `#ea580c`, Senior Notes `#f3e8ff`/`#7e22ce`, PYQ `#fef3c7`/`#b45309`, Faculty Material `#e0f2fe`/`#0369a1`
* **Fonts:** `Inter` loaded from Google Fonts (`300`, `400`, `500`, `600`, `700`) with system sans-serif fallbacks.
* **Reusable components (`frontend/src/components/`):**
  * `Navbar.jsx` — sticky top header with logo, role/Google badge, profile picture, branch/semester label, Sign In/Register/Sign Out buttons
  * `Sidebar.jsx` — role-specific vertical nav menu
  * `ProtectedRoute.jsx` — loading screen, login/role redirects, shared layout shell
  * `Alert.jsx` — dismissible `alert-danger` / `alert-success` box
* **Reusable CSS classes (`index.css`):** `.card`, `.stats-grid`, `.stat-card`, `.btn` (primary/secondary/success/danger/sm), `.form-group`, `.form-control`, `.form-row`, `.table-responsive`, `.table`, `.badge`, `.progress-container`, `.progress-bar`, `.modal-overlay`, `.modal-content`, `.material-tabs-container`, `.material-tab-btn`, `.material-card-modern`, `.btn-action-view`, `.btn-action-download`.
* **Mobile responsiveness:**
  * One breakpoint exists in `index.css` (`@media (max-width: 900px)`), stacking `.main-content-wrapper` into a column and reducing `.main-area` padding.
  * Tables use `.table-responsive` (`overflow-x: auto`) and category tabs scroll horizontally.
  * Several layout spots do **not** adapt cleanly to narrow phones (see Section 11).

---

## 10. Setup

### Environment Variables (names only)
See `.env.example` (backend) and `frontend/.env.example` (frontend).

**Backend** (read in `src/main/resources/application.properties`):
* `PORT` (default `8080`)
* `DB_URL` (PostgreSQL JDBC URL; default `jdbc:postgresql://localhost:5432/msu_study_zone`)
* `DB_USERNAME` (default `postgres`)
* `DB_PASSWORD` (default empty)
* `DB_POOL_SIZE` (default `5`)
* `DB_MIN_IDLE` (default `1`)
* `SQL_INIT_MODE` (default `never`; set `always` only for fresh local dev)
* `SQL_INIT_CONTINUE_ON_ERROR` (default `false`)
* `GOOGLE_CLIENT_ID` (default empty; required for backend Google Sign-In verification)
* `STORAGE_PROVIDER` (`local` default for dev; set `supabase` for live)
* `UPLOAD_DIR` (default `./uploads/materials`, used only when `STORAGE_PROVIDER=local`)
* `SUPABASE_URL` (backend only, required when `STORAGE_PROVIDER=supabase`)
* `SUPABASE_SERVICE_ROLE_KEY` (backend only, required when `STORAGE_PROVIDER=supabase` — never put in `frontend/.env`)
* `SUPABASE_BUCKET` (default `study-materials`, private bucket)

**Frontend** (read in `frontend/src/pages/LoginPage.jsx` from `frontend/.env`):
* `VITE_GOOGLE_CLIENT_ID`

### Run Locally
1. **Database:** Have a PostgreSQL (or Supabase) database ready and set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`.
   * For a fresh local DB with sample data, set `SQL_INIT_MODE=always` on first boot (runs `schema.sql` + `data.sql`).
   * For Supabase **Session pooler** (port `5432`): include `?sslmode=require`.
   * For Supabase **Transaction pooler** (port `6543`): include `?sslmode=require&prepareThreshold=0`.
2. **Google Sign-In (optional locally):** Set `GOOGLE_CLIENT_ID` in your backend shell/IDE run config (PowerShell: `$env:GOOGLE_CLIENT_ID="your-client-id"`) and `VITE_GOOGLE_CLIENT_ID` in `frontend/.env`.
3. **Backend:** From the project root:
   ```text
   mvn spring-boot:run
   ```
   (Runs on `http://localhost:8080`, using `STORAGE_PROVIDER=local` unless overridden.)
4. **Frontend:** In a second terminal:
   ```text
   cd frontend
   npm install
   npm run dev
   ```
   (Runs on `http://localhost:5173`, proxying `/api` to `http://localhost:8080`.)

### Build
* **Backend:** `mvn package` or `mvn test` (all **24** offline unit tests pass). Note: `pom.xml` has no Maven wrapper (`mvnw`), so Maven must be installed locally.
* **Frontend:** `cd frontend && npm run build` (outputs to `frontend/dist/`). Preview with `npm run preview`.

### Live Setup (New Empty Supabase Project)
Hosting platform is **Not confirmed** (no `Dockerfile`, `Procfile`, `render.yaml`, or `vercel.json` in repo). Database & storage setup order:
1. Run `src/main/resources/schema.sql` in Supabase SQL Editor (creates all 8 tables and enables RLS).
2. Run `src/main/resources/seed-reference.sql` (adds branches and semesters only — no demo users or sample data).
3. Create a **private** Storage bucket (default name `study-materials`) with a 20 MB limit and allowed MIME types (`application/pdf`, `application/vnd.ms-powerpoint`, `application/vnd.openxmlformats-officedocument.presentationml.presentation`).
4. Set backend environment variables from `.env.example` with `SQL_INIT_MODE=never` and `STORAGE_PROVIDER=supabase`.
5. Register the first account through `/register` with a strong password, then promote it in Supabase SQL Editor:
   ```sql
   UPDATE users
   SET role = 'ADMIN', branch_id = NULL, semester_id = NULL
   WHERE email = '<your-admin-email>';
   ```
6. Log in as admin and upload study materials from `/admin/materials`.
7. Before production launch, also update CORS allowed origins in `SecurityConfig.java` and review session cookie settings (`SameSite=Strict` and `Secure` flag for HTTPS).

---

## 11. Current Problems

Only remaining open issues are listed here.

### Medium
1. **Half-disabled Student Syllabus Tracker (`App.jsx`, `StudentDashboard.jsx`, `Sidebar.jsx`, `SyllabusTracker.jsx`):** `/student/syllabus` redirects to `/student/materials`, `Sidebar.jsx` hides it, and `StudentDashboard.jsx` ignores progress stats it destructures — yet `StudentDashboard.jsx` still renders a **Syllabus** button linking to `/student/syllabus`, and `SyllabusTracker.jsx` is still imported in `App.jsx`.
2. **Bug in `DashboardServiceImpl` progress calculation (`DashboardServiceImpl.java`):** `countCompletedUnitsByStudent(studentId)` counts completed units across *all* branches/semesters. If a student changes branch or semester in their profile, `overallCompletionPercentage` can exceed 100%.
3. **Missing branch/semester validation on registration & profile update (`UserServiceImpl.java`, `GoogleAuthServiceImpl.java`):** Neither checks that `branchId`/`semesterId` exist or that the semester belongs to the chosen branch.
4. **CORS & session cookies are localhost/same-site only (`SecurityConfig.java`, `application.properties`):** Allowed CORS origins only list `localhost`/`127.0.0.1` ports `5173`/`3000`, `same-site=strict` blocks cookies across separate frontend/backend domains, and `server.servlet.session.cookie.secure` is not set for HTTPS.
5. **Local disk storage mode uses absolute paths (`FileSystemStorageService.java`):** Only affects `STORAGE_PROVIDER=local` (dev mode). Live deployments should use `STORAGE_PROVIDER=supabase`.
6. **Admin UI bugs (`AdminSubjects.jsx`, `AdminMaterials.jsx`, `AdminSyllabus.jsx`):**
    * `AdminSubjects.jsx`: Editing while "All Semesters" is selected sends `semesterId: 0`; edit modal has no branch/semester dropdowns.
    * `AdminMaterials.jsx`: Both Upload and Edit modals depend on the filter bar having the target branch/semester selected, otherwise the subject dropdown is empty.
    * `AdminSyllabus.jsx`: Switching to a branch with 0 semesters (or semester with 0 subjects) does not clear the previously selected ID.
7. **Google Sign-In new users start without branch/semester (`LoginPage.jsx`, `GoogleAuthServiceImpl.java`):** `LoginPage.jsx` never passes `branchId`/`semesterId` to `/api/auth/google`, so new Google students cannot view timetable or materials until they manually update their profile.
8. **Weak PPT/PPTX validation (`FileValidationUtil.java`):** Accepts `application/octet-stream` for `.ppt`/`.pptx` and only checks the 4-byte ZIP header (`PK..`) for `.pptx`, so any renamed `.zip` file can pass validation.
9. **Auth controller gaps (`AdminStudentController.java`, `AuthController.java`, `SecurityConfig.java`):**
    * `GET /api/admin/students/{id}` does not verify `role == STUDENT`, so it can return `ADMIN` records.
    * `/api/auth/login`, `/api/auth/google`, `/api/auth/logout` bypass CSRF (login/logout CSRF risk).
    * `SecurityConfig.java` logout filter handles `POST /api/auth/logout`, making `AuthController.logout()` unreachable.
10. **Mobile responsiveness gaps (`Sidebar.jsx`, `Navbar.jsx`, `index.css`, dashboard/profile/materials pages):** `Sidebar` keeps inline `width: '260px'` when stacked below `900px`; `Navbar` does not wrap on small screens; `minmax(330px/350px/360px/400px, 1fr)` grids can overflow narrow phones.
11. **Password form shown to Google-only users (`StudentProfile.jsx`):** Users who signed up with Google get a random UUID password hash, yet the UI still asks for "Current Password".
12. **Limited automated tests (`src/test/`):** 5 unit test files (24 tests) cover validation, storage, Google auth rules, and material access control, but no integration tests cover controllers, repositories, security filters, or the frontend.
13. **Check whether `frontend/.env` was previously committed:** `.env` files are now listed in `.gitignore`, so new `.env` edits are ignored, but if `frontend/.env` was tracked earlier it remains in Git until untracked.

### Low
14. **Unused / legacy code:**
    * `src/main/resources/static/js/api.js` (3-line stub) and `src/main/resources/static/css/style.css` (8 lines), plus `/pages/**` in `SecurityConfig.java` (folder does not exist).
    * Root `package-lock.json` (empty stub).
    * Unused `semesterRepository` field in `DashboardServiceImpl.java`.
    * Unused `SecurityUtils` import in `AuthController.java`.
    * Unused `SyllabusTracker.jsx` import in `App.jsx` and unused destructured progress fields in `StudentDashboard.jsx`.
    * Unused `user` variable in `Sidebar.jsx`.
15. **UI bugs & polish issues:**
    * `StudentDashboard.jsx` displays `${recentMaterials.length}+` (e.g., `3+` when there are only 3 items).
    * `StudyMaterials.jsx` calculates tab counts from the filtered list, so other tab counters disappear when a tab is active.
    * `StudyMaterials.jsx` and `AdminStudents.jsx` call the API on every keystroke with no debounce.
    * `AdminMaterials.jsx` has no search box despite backend support; `AdminTimetable.jsx` has no `lectureDate` input despite schema/DTO support.
    * `AdminDashboard.jsx` has no **View** button for recent uploads (only **Download**).
    * Download/view errors use browser `alert()` instead of `Alert.jsx`.
16. **Minor performance & cleanup notes:**
    * `DashboardServiceImpl.getStudentDashboard()` fetches all materials then applies `.limit(5)` in Java instead of in SQL.
    * `frontend/src/api/client.js` `viewFile()` never calls `URL.revokeObjectURL()`.
    * `GoogleAuthServiceImpl.java` passes the Google ID token in a GET query string.
    * `GoogleAuthServiceImpl.java` and `StudyMaterialServiceImpl.java` still have comments mentioning "MySQL"; `README.md` is outdated.
    * `RegisterPage.jsx` has no confirm-password input.
    * `Content-Disposition` header concatenates `material.getFileName()` directly without re-sanitizing on output (it is sanitized on upload).
    * `SupabaseStorageService` buffers up to 20 MB per file in memory (`byte[]`) during upload/download.

---

## 12. Change Guide

### Adding a New Page
1. Create the component in `frontend/src/pages/student/`, `frontend/src/pages/admin/`, or `frontend/src/pages/`.
2. Add a `<Route>` in `frontend/src/App.jsx` (inside the matching `ProtectedRoute` group if restricted).
3. Add a `<NavLink>` in `frontend/src/components/Sidebar.jsx` (or link from `Navbar.jsx` / `LandingPage.jsx`).
4. **What could break:** Putting a route outside `ProtectedRoute` skips login/role checks; placing a link with a wrong path hits the `*` fallback and sends users to `/`.

### Adding a New Feature (with API)
1. **Database (if needed):** Update `src/main/resources/schema.sql` (and `data.sql` if seeding; keep `ENABLE ROW LEVEL SECURITY`).
2. **Model & Repository:** Add/update class in `model/`, interface + `Jdbc*Repository` + `*RowMapper` in `repository/` (use `new String[]{"id"}` for `GeneratedKeyHolder` and `ON CONFLICT` for upserts).
3. **DTOs:** Add immutable Java records with Jakarta validation annotations in `dto/`.
4. **Service:** Add interface + `*Impl` in `service/` (`@Transactional` on writes, check role/branch/semester scope).
5. **Controller:** Add endpoints in `controller/` under `/api/student/**`, `/api/admin/**`, or `/api/public/**` returning `ApiResponse<T>`.
6. **Frontend:** Call the new endpoint via `request()` in `frontend/src/api/client.js` so session cookies and `X-XSRF-TOKEN` are sent automatically.
7. **What could break:** Using a URL prefix outside `/api/admin/**` or `/api/student/**` bypasses role checks in `SecurityConfig.java` (only `authenticated()` applies); forgetting CSRF header on mutating calls returns `403`; returning raw entities from controllers could leak sensitive fields like `passwordHash`.

### Adding a New Database Field
1. Add the column in `src/main/resources/schema.sql` (and in `DatabaseInitializer.java` `migrateSchemaIfNecessary()` if upgrading an existing database).
2. Update `data.sql` if the column needs seeded values.
3. Update the `model/` class and its `*RowMapper.java`.
4. Update `SELECT_BASE`, `save()`, and `update*()` SQL in `Jdbc*Repository.java` (use `CAST(? AS VARCHAR)` inside `COALESCE` for nullable parameters in PostgreSQL).
5. Update relevant request/response DTOs in `dto/` and mapping logic in `service/*Impl.java`.
6. Update frontend form state, API payload, and display components.
7. **What could break:** Forgetting the column in `SELECT_BASE` leaves it `null` or causes `hasColumn` fallbacks; forgetting it in `RowMapper` drops data silently; adding a `NOT NULL` column without a `DEFAULT` fails on existing rows; PostgreSQL rejects untyped `NULL` in some expressions like `COALESCE`.

### Making a Design Change
1. Update theme variables (`--primary`, `--secondary`, `--accent`, fonts, shadows, radii) and shared classes in `frontend/src/index.css`.
2. Update Google Font link in `frontend/index.html` if changing typography.
3. Check inline styles inside `Navbar.jsx`, `Sidebar.jsx`, `LandingPage.jsx`, `LoginPage.jsx`, `RegisterPage.jsx`, `StudyMaterials.jsx`, and dashboard cards (many colors and widths are hardcoded inline instead of using CSS variables).
4. **What could break:** Removing or renaming shared classes (`.card`, `.btn`, `.form-control`, `.table`, `.modal-overlay`, `.badge`, `.alert`) breaks pages that rely on them; fixed inline widths/minmax grids can break mobile layout.
