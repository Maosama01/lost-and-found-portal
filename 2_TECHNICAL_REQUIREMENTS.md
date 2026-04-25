# Technical Requirements Document

## System Requirements

### Hardware Minimum
- CPU: Dual-core 2GHz
- RAM: 4GB
- Disk: 500MB free space
- Display: 1280x720 minimum

### Software Requirements
- Java 11 or higher (openjdk-11-jdk)
- MySQL 8.0 or MariaDB 10.5
- Maven 3.6.0+
- Git (for version control)

---

## Project Structure

```
lost-found-portal/
├── src/main/java/com/lostfound/
│   ├── algorithm/
│   │   └── MatchingAlgorithm.java
│   ├── dao/
│   │   ├── UserDAO.java
│   │   ├── PostDAO.java
│   │   ├── MatchDAO.java
│   │   ├── NotificationDAO.java
│   │   └── MessageDAO.java
│   ├── db/
│   │   └── DatabaseConnection.java          (Singleton)
│   ├── exceptions/
│   │   ├── LostFoundSystemException.java
│   │   ├── PostNotFoundException.java
│   │   ├── InvalidMatchException.java
│   │   ├── InvalidLoginException.java
│   │   ├── UserNotFoundException.java
│   │   └── MatchingEngineException.java
│   ├── gui/
│   │   ├── LoginFrame.java
│   │   ├── StudentDashboard.java
│   │   ├── CreatePostFrame.java
│   │   ├── PostDetailFrame.java
│   │   ├── MatchesFrame.java
│   │   ├── MessagingFrame.java
│   │   └── AdminDashboard.java
│   ├── interfaces/
│   │   ├── Matchable.java
│   │   ├── Notifiable.java
│   │   ├── Searchable.java
│   │   ├── Exportable.java
│   │   ├── MatchingListener.java
│   │   └── Identifiable.java
│   ├── model/
│   │   ├── User.java                        (abstract)
│   │   ├── Student.java
│   │   ├── Admin.java
│   │   ├── Post.java                        (abstract)
│   │   ├── LostPost.java
│   │   ├── FoundPost.java
│   │   ├── Match.java
│   │   ├── Notification.java
│   │   ├── Message.java
│   │   └── enums/
│   │       ├── UserType.java
│   │       ├── PostType.java
│   │       ├── PostStatus.java
│   │       ├── MatchStatus.java
│   │       └── NotificationType.java
│   ├── repository/
│   │   ├── Repository.java                  (abstract generic)
│   │   ├── UserRepository.java
│   │   ├── PostRepository.java
│   │   ├── MatchRepository.java
│   │   ├── NotificationRepository.java
│   │   └── MessageRepository.java
│   ├── service/
│   │   ├── AuthService.java
│   │   ├── PostService.java
│   │   ├── MatchService.java
│   │   └── NotificationService.java
│   ├── threading/
│   │   └── MatchingEngine.java              (implements Runnable)
│   └── Application.java                     (main entry point)
├── src/test/java/com/lostfound/
│   ├── MatchingAlgorithmTest.java
│   ├── PostServiceTest.java
│   ├── MatchServiceTest.java
│   └── IntegrationTest.java
├── src/main/resources/
│   └── config/
│       ├── application.properties
│       └── log4j.properties
├── sql/
│   ├── init_database.sql
│   └── sample_data.sql
├── pom.xml
├── build.sh
└── README.md
```

---

## Design Patterns

| Pattern        | Usage                          | Location                        |
|----------------|--------------------------------|---------------------------------|
| **Singleton**  | Database connection            | DatabaseConnection.java         |
| **Observer**   | Match notifications            | MatchingListener, Notifiable    |
| **Repository** | Generic data access            | Repository<T> abstract class    |
| **Strategy**   | Matching algorithm             | Matchable<T,S> interface        |
| **Factory**    | Object creation                | Services                        |
| **DAO**        | Database abstraction           | *DAO.java classes               |

---

## Code Quality Standards

- ✅ 100% use of PreparedStatement (no SQL injection)
- ✅ All exceptions caught and logged
- ✅ No null pointer exceptions (use Optional<T>)
- ✅ Java naming conventions (camelCase, PascalCase)
- ✅ Javadoc comments on public methods
- ✅ Unit test coverage ≥ 70%
- ✅ No hardcoded credentials (use config file)
- ✅ Proper resource management (connection closing)

---

## Dependencies (Maven)

```xml
<dependencies>
    <dependency>
        <groupId>mysql</groupId>
        <artifactId>mysql-connector-java</artifactId>
        <version>8.0.33</version>
    </dependency>
    <dependency>
        <groupId>junit</groupId>
        <artifactId>junit</artifactId>
        <version>4.13.2</version>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>log4j</groupId>
        <artifactId>log4j</artifactId>
        <version>1.2.17</version>
    </dependency>
</dependencies>
```

---

## Performance Requirements

| Operation                    | Target     |
|------------------------------|------------|
| Login response               | < 1 second |
| Post creation                | < 2 seconds|
| Match generation (100 posts) | ≤ 2 seconds|
| Search results (1000+ posts) | < 1 second |
| Database queries average     | < 500ms    |

---

## Security Requirements

- ✅ Passwords hashed (SHA-256)
- ✅ Session tokens using UUID
- ✅ SQL injection prevention (PreparedStatement)
- ✅ Input validation on all forms
- ✅ User permissions enforced (Student vs Admin)
- ✅ Audit logging for admin actions

---

## Browser & OS Support

- ✅ Windows 7+
- ✅ macOS 10.12+
- ✅ Linux (Ubuntu 18.04+)
- ✅ Java 11+ required
