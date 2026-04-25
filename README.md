# Lost & Found Portal

## Overview
Intelligent auto-matching system for lost and found items on college campuses.
Uses a weighted 5-factor algorithm (keywords, category, location, color, time)
to automatically match LOST and FOUND posts.

---

## Quick Start

### Prerequisites
- Java 11+
- MySQL 8.0+
- Maven 3.6+

### Installation
```bash
# 1. Initialize database
mysql -u root -p < CONFIGURATION/3_DATABASE_SCHEMA.sql

# 2. Configure credentials
nano src/main/resources/config/application.properties

# 3. Build and run
chmod +x CONFIGURATION/build.sh
./CONFIGURATION/build.sh run
```

### Default Logins
| Role    | Username | Password    |
|---------|----------|-------------|
| Student | student1 | password123 |
| Admin   | admin    | admin123    |

---

## Handover Package Contents

```
LOST_FOUND_PORTAL_HANDOVER/
├── 1_PROJECT_SPECIFICATION.md      ← START HERE — full feature list
├── 2_TECHNICAL_REQUIREMENTS.md     ← tech stack, project structure
├── 3_DATABASE_SCHEMA.sql           ← 11 tables with sample data
├── 4_UML_DIAGRAM.txt               ← full class hierarchy (text-based)
├── 5_CODE_ARCHITECTURE.md          ← design decisions, algorithms
├── 6_IMPLEMENTATION_CHECKLIST.md   ← 20-day day-by-day task breakdown
├── 7_TESTING_REQUIREMENTS.md       ← unit, integration, manual tests
├── 8_ACCEPTANCE_CRITERIA.md        ← success criteria & validation
│
├── CODE_SKELETONS/
│   ├── Phase3_Interfaces.java      ← 6 interfaces (Identifiable, Matchable, ...)
│   ├── Phase3_AbstractClasses.java ← User, Post + subclasses (Student, LostPost, ...)
│   ├── Phase4_Services.java        ← AuthService, PostService, MatchService, NotificationService
│   ├── Phase4_DAO.java             ← DatabaseConnection, UserDAO, PostDAO
│   └── Phase5_GUI.java             ← LoginFrame, StudentDashboard, CreatePostFrame, ...
│
├── CONFIGURATION/
│   ├── pom.xml                     ← Maven dependencies & build
│   ├── application.properties      ← DB config, matching thresholds
│   └── build.sh                    ← compile + run script
│
└── DOCUMENTATION/
    ├── ARCHITECTURE.md             ← layer diagram, data flows, patterns
    ├── ALGORITHM_EXPLANATION.md    ← scoring formula, Levenshtein, Haversine
    └── DEPLOYMENT_GUIDE.md         ← step-by-step setup & troubleshooting
```

---

## Architecture Summary

```
GUI (Swing) → Service Layer → Repository<T> → DAO (JDBC) → MySQL
                                         ↑
              MatchingEngine (daemon thread, ConcurrentLinkedQueue)
```

## Key Features
- ✅ 5-factor weighted matching algorithm (65% threshold)
- ✅ Background matching via daemon thread (non-blocking GUI)
- ✅ Generic `Repository<T>` with lambda `filterBy(Predicate<T>)`
- ✅ Full OOP: abstract classes, interfaces, inheritance, polymorphism
- ✅ PreparedStatement everywhere (no SQL injection)
- ✅ SHA-256 password hashing, UUID session tokens
- ✅ Export to CSV and PDF

## Testing
```bash
mvn test
```

## Documentation
See `DOCUMENTATION/` folder for architecture, algorithm details, and deployment.
