# SkillTrack Backend — AI-Powered Student Skill Tracking Platform

## Project Overview

SkillTrack is a full-stack, analytics-driven platform for tracking student skill growth, assessing technical competence, and evaluating placement readiness. This module is the Spring Boot backend.

---

## Technology Stack

| Layer | Technology |
|---|---|
| Framework | Spring Boot 3.2.3 |
| Language | Java 17 |
| Security | Spring Security 6 + JWT (JJWT 0.12.3) |
| ORM | Spring Data JPA / Hibernate |
| Database | MySQL 8+ (H2 for dev/test) |
| Build | Apache Maven |
| IDE | Spring Tool Suite 4 (STS) / IntelliJ IDEA |

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                        React Frontend                           │
│              (http://localhost:5173)                            │
└──────────────────────────┬──────────────────────────────────────┘
                           │ HTTPS / REST + Bearer JWT
┌──────────────────────────▼──────────────────────────────────────┐
│                    Spring Boot Backend                          │
│                  (http://localhost:8080)                        │
│                                                                 │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐  │
│  │ AuthController│  │StudentControl│  │FacultyController     │  │
│  │ /api/auth/**  │  │/api/student/ │  │/api/faculty/         │  │
│  └──────┬───────┘  └──────┬───────┘  └──────────┬───────────┘  │
│         │                 │                      │              │
│  ┌──────▼─────────────────▼──────────────────────▼───────────┐  │
│  │                    Service Layer                           │  │
│  │  AuthService  StudentService  FacultyService  AdminService │  │
│  └──────────────────────────┬───────────────────────────────┘  │
│                             │                                   │
│  ┌──────────────────────────▼───────────────────────────────┐  │
│  │                  Repository Layer (JPA)                   │  │
│  └──────────────────────────┬───────────────────────────────┘  │
│                             │                                   │
│  ┌──────────────────────────▼───────────────────────────────┐  │
│  │               JWT Filter → Security Context               │  │
│  └──────────────────────────────────────────────────────────┘  │
└──────────────────────────┬──────────────────────────────────────┘
                           │ JDBC / JPA
┌──────────────────────────▼──────────────────────────────────────┐
│                       MySQL Database                            │
│                      (skilltrackdb)                             │
└─────────────────────────────────────────────────────────────────┘
```

---

## Entity Relationship Diagram

```
DEPARTMENTS ◄───── STUDENTS ─────► STUDENT_SKILLS ◄──── SKILLS
               │          │                               │
               │          ├──────► ASSESSMENT_RESULTS     │
               │          │                               │
               │          ├──────► STUDENT_BADGES ◄──── BADGES
               │          │
               │          └──────► RECOMMENDATIONS
               │
DEPARTMENTS ◄───── FACULTY
               │
USERS ──────────┤── (OneToOne to Student / Faculty)
               │
               ├──────────────────► NOTIFICATIONS
               │
               └──────────────────► ASSESSMENTS ◄──── QUESTIONS
                                         │
                                         └─── ASSESSMENT_SKILLS ──► SKILLS
```

### Entities & Relationships

| Entity | Relationship | With |
|---|---|---|
| User | OneToOne | Student / Faculty |
| Student | ManyToOne | Department |
| Faculty | ManyToOne | Department |
| StudentSkill | ManyToOne | Student, Skill |
| Assessment | ManyToMany | Skill |
| Question | ManyToOne | Assessment |
| AssessmentResult | ManyToOne | Student, Assessment |
| StudentBadge | ManyToOne | Student, Badge |
| Notification | ManyToOne | User |
| Recommendation | ManyToOne | Student, Skill |

---

## Package Structure

```
src/main/java/com/skilltrack/
├── SkillTrackApplication.java          # Entry point
│
├── config/
│   ├── SecurityConfig.java             # Spring Security + JWT filter chain
│   └── CorsConfig.java                 # CORS for React frontend
│
├── security/
│   ├── JwtUtil.java                    # Token generation & validation
│   ├── JwtAuthenticationFilter.java    # Bearer token extractor filter
│   └── UserDetailsServiceImpl.java     # DB-backed UserDetailsService
│
├── entity/                             # JPA entities (13 classes)
│   ├── User.java
│   ├── Student.java
│   ├── Faculty.java
│   ├── Department.java
│   ├── Skill.java
│   ├── StudentSkill.java
│   ├── Assessment.java
│   ├── Question.java
│   ├── AssessmentResult.java
│   ├── Badge.java
│   ├── StudentBadge.java
│   ├── Notification.java
│   └── Recommendation.java
│
├── enums/                              # Type-safe enumerations
│   ├── Role.java                       # STUDENT | FACULTY | ADMIN
│   ├── SkillLevel.java                 # BEGINNER | INTERMEDIATE | ADVANCED
│   ├── SkillCategory.java              # PROGRAMMING | DATABASE | WEBDEV ...
│   ├── AssessmentType.java             # MCQ | CODING | APTITUDE ...
│   ├── DifficultyLevel.java            # EASY | MEDIUM | HARD
│   └── NotificationType.java           # ACHIEVEMENT | ASSESSMENT | SYSTEM ...
│
├── repository/                         # JPA repositories (13 interfaces)
│   ├── UserRepository.java
│   ├── StudentRepository.java
│   ├── FacultyRepository.java
│   ├── DepartmentRepository.java
│   ├── SkillRepository.java
│   ├── StudentSkillRepository.java
│   ├── AssessmentRepository.java
│   ├── QuestionRepository.java
│   ├── AssessmentResultRepository.java
│   ├── BadgeRepository.java
│   ├── StudentBadgeRepository.java
│   ├── NotificationRepository.java
│   └── RecommendationRepository.java
│
├── dto/
│   ├── request/
│   │   ├── LoginRequest.java
│   │   └── RegisterRequest.java
│   └── response/
│       ├── AuthResponse.java
│       ├── UserResponse.java
│       └── ApiResponse.java            # Generic wrapper T
│
├── service/
│   └── AuthService.java                # Registration, Login, Me
│
├── controller/
│   └── AuthController.java             # POST /register, POST /login, GET /me
│
└── exception/
    ├── ResourceNotFoundException.java
    └── GlobalExceptionHandler.java     # Unified error responses
```

---

## Roles & Permissions

| Role | Permitted Endpoints |
|---|---|
| STUDENT | `/api/student/**`, `/api/assessments/**`, `/api/notifications/**`, `/api/recommendations/**`, `/api/skills/**` |
| FACULTY | All STUDENT endpoints + `/api/faculty/**` |
| ADMIN | All FACULTY endpoints + `/api/admin/**` |
| Public | `/api/auth/register`, `/api/auth/login`, `/h2-console/**` |

---

## API Endpoints (Foundation)

### Auth Controller — `/api/auth`

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register new user |
| POST | `/api/auth/login` | Public | Login, receive JWT |
| GET | `/api/auth/me` | Bearer JWT | Get current user info |

### Request / Response Examples

**POST `/api/auth/register`**
```json
{
  "name": "Aarav Kumar",
  "email": "aarav@student.edu",
  "password": "secret123",
  "role": "STUDENT",
  "departmentId": 1,
  "registrationNumber": "CS2021001",
  "batch": "2021-2025",
  "currentSemester": 6
}
```

**Response:**
```json
{
  "success": true,
  "message": "Registration successful! Welcome to SkillTrack.",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "id": 1,
    "name": "Aarav Kumar",
    "email": "aarav@student.edu",
    "role": "STUDENT"
  }
}
```

**POST `/api/auth/login`**
```json
{
  "email": "aarav@student.edu",
  "password": "secret123"
}
```

**GET `/api/auth/me`** — Header: `Authorization: Bearer <token>`
```json
{
  "success": true,
  "message": "User retrieved successfully",
  "data": {
    "id": 1,
    "name": "Aarav Kumar",
    "email": "aarav@student.edu",
    "role": "STUDENT",
    "enabled": true,
    "createdAt": "2024-01-15T10:30:00"
  }
}
```

---

## Setup & Run Instructions

### Prerequisites

- Java 17+
- Maven 3.8+
- MySQL 8.0+
- Spring Tool Suite 4 (STS) or IntelliJ IDEA

### Step 1 — Database Setup

```sql
CREATE DATABASE skilltrackdb
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

Or just run the app — `createDatabaseIfNotExist=true` in the connection URL handles it automatically.

### Step 2 — Configure Database Credentials

Edit `src/main/resources/application.properties`:
```properties
spring.datasource.username=your_mysql_username
spring.datasource.password=your_mysql_password
```

### Step 3 — Run in STS

1. Open STS → **File → Import → Existing Maven Projects**
2. Select the `skilltrack-backend/` folder → Finish
3. Right-click project → **Run As → Spring Boot App**
4. Server starts at `http://localhost:8080`

### Step 4 — Run from Terminal

```bash
cd skilltrack-backend
mvn spring-boot:run
```

### Step 5 — Test with H2 (No MySQL)

Comment out MySQL config in `application.properties` and uncomment the H2 block:
```properties
# spring.datasource.url=jdbc:h2:mem:skilltrackdb;DB_CLOSE_DELAY=-1;MODE=MySQL
```

Then access H2 Console at `http://localhost:8080/h2-console`

### Step 6 — Test Auth API

```bash
# Register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Aarav Kumar","email":"aarav@test.com","password":"test123","role":"STUDENT"}'

# Login
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"aarav@test.com","password":"test123"}'

# Get current user (replace TOKEN)
curl http://localhost:8080/api/auth/me \
  -H "Authorization: Bearer TOKEN"
```

---

## JWT Configuration

| Property | Value |
|---|---|
| Algorithm | HS256 (HMAC-SHA256) |
| Token TTL | 24 hours (86400000 ms) |
| Header | `Authorization: Bearer <token>` |
| Secret | Base64-encoded 256-bit key |

---

## Security Flow

```
Client Request
      │
      ▼
JwtAuthenticationFilter
      │  Extract token from Authorization header
      │  Validate signature + expiry
      │  Load UserDetails from DB
      │  Set SecurityContext
      ▼
SecurityFilterChain
      │  Match URL pattern → check Role
      ▼
Controller → Service → Repository → DB
```

---

## What's Next (Dashboard Features)

The foundation is complete. The next phase will add:

- `StudentController` + `StudentService` — Dashboard, Skill Matrix, Leaderboard
- `FacultyController` + `FacultyService` — Analytics, Student Reports, Assessments
- `AdminController` + `AdminService` — System Analytics, User Management
- `AssessmentController` — MCQ Engine with Timer and Auto-Eval
- `RecommendationService` — AI-based Skill Gap Analysis
- `GamificationService` — XP, Badges, Streak Tracking
- `DataInitializer` — Pre-loaded demo data

---

## Common Errors & Fixes

| Error | Fix |
|---|---|
| `Access denied for user 'root'@'localhost'` | Check MySQL credentials in `application.properties` |
| `Communications link failure` | Ensure MySQL is running on port 3306 |
| `401 Unauthorized` | Include `Authorization: Bearer <token>` header |
| `403 Forbidden` | Token valid but role insufficient for endpoint |
| `H2 console blank` | Disable `X-Frame-Options` — already done in `SecurityConfig` |
