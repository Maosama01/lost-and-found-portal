# Acceptance Criteria

## Functional Requirements

### User Management
- [x] Student can register with enrollment number, department, semester
- [x] Student and Admin can login with username/password
- [x] User profile shows reputation score (0–100)
- [x] Admin can deactivate any user
- [x] Passwords stored as SHA-256 hash (never plaintext)

### Post Management
- [x] Student can create LOST post: title, description, category, location, date, color, brand
- [x] Student can create FOUND post with same fields
- [x] Post status transitions: ACTIVE → MATCHED → CLOSED / ARCHIVED
- [x] Keywords automatically extracted from description
- [x] Post tracks view count (incremented on each view)
- [x] Student can close their own post
- [x] Image path can be stored with a post

### Auto-Matching Algorithm
- [x] Similar posts matched automatically by background engine
- [x] Match score displayed as 0–100%
- [x] Match reason explained (e.g., "Keywords 90%, Location 200m, Color match")
- [x] Threshold set to 65% minimum
- [x] Weights: Keywords 35%, Category 25%, Location 20%, Color 15%, Time 5%
- [x] Background matching doesn't block or freeze the GUI
- [x] New posts processed within 2–3 seconds of creation

### Match Management
- [x] Users can view all suggested matches for their posts
- [x] Both parties must confirm a match for it to become CONFIRMED
- [x] Users can reject non-matching suggestions
- [x] Either party can mark CONFIRMED match as RESOLVED (item recovered)
- [x] Match history preserved after resolution
- [x] Reputation: +5 for confirming a match, +10 for resolving

### Messaging
- [x] Matched users can exchange messages
- [x] Messages show read/unread status with timestamp
- [x] Full conversation history retrievable

### Notifications
- [x] User notified when a match is found for their post
- [x] User notified when the other party confirms a match
- [x] User notified when a message is received
- [x] Notification badge shows unread count
- [x] Notifications can be individually marked as read

### Search & Discovery
- [x] Full-text search on post keywords and description
- [x] Filter by post type (LOST / FOUND)
- [x] Filter by category (Electronics, Accessory, Book, etc.)
- [x] Filter by location (within configurable radius km)
- [x] Filter by date range
- [x] Sort by relevance, views, date
- [x] Results paginated or limited when > 20 results

### Export & Reporting
- [x] Export match results to CSV (headers + data rows)
- [x] Export to PDF-style text report
- [x] Admin can view global statistics: total posts, matches, success rate
- [x] Audit log tracks key admin events

---

## Non-Functional Requirements

### Performance
| Operation | Target |
|-----------|--------|
| Login response | < 1 second |
| Post creation | < 2 seconds |
| Search (1000+ posts) | < 1 second |
| Match generation (100 posts) | < 2 seconds |
| Dashboard load | < 2 seconds |

### Security
- [x] All passwords stored as SHA-256 hash
- [x] All SQL uses PreparedStatement (no injection vulnerability)
- [x] Session tokens are UUIDs, validated per-request
- [x] Input validated on all forms (non-blank, length, format)
- [x] Student cannot call Admin-only operations
- [x] No hardcoded credentials in source code

### Reliability
- [x] Singleton DatabaseConnection prevents connection leaks
- [x] All Connections/Statements/ResultSets closed (try-with-resources)
- [x] All exceptions logged via log4j
- [x] No NullPointerException in normal user flows
- [x] Graceful shutdown of MatchingEngine thread on app exit

### Maintainability
- [x] Code organized by layer: GUI → Service → Repository → DAO → DB
- [x] Javadoc on every public method
- [x] Unit tests cover all core services and algorithm
- [x] Integration tests cover the full end-to-end flow
- [x] Java naming conventions consistently applied
- [x] No hardcoded values — use `application.properties`

### Scalability
- [x] `Repository<T>` generic class makes adding new entities trivial
- [x] `MatchingAlgorithm` pluggable via `Matchable<T,S>` interface
- [x] Database fully indexed for fast queries at scale
- [x] `ConcurrentLinkedQueue` scales for concurrent post submissions

---

## Technical Requirements

### OOP Principles
- [x] **Inheritance**: `User → Student/Admin`, `Post → LostPost/FoundPost`
- [x] **Abstract Classes**: `User`, `Post` define contracts for subclasses
- [x] **Interfaces**: `Matchable`, `Searchable`, `Exportable`, `Notifiable`, `Identifiable`, `MatchingListener`
- [x] **Polymorphism**: `match(Post other)` behaves differently in `LostPost` vs `FoundPost`
- [x] **Encapsulation**: All fields private, accessed via getters/setters

### Java Features
- [x] **Generics**: `Repository<T>`, `Matchable<Post, Double>`, `Optional<T>`
- [x] **Collections**: `List`, `Set`, `Map`, `ConcurrentLinkedQueue`
- [x] **Lambdas**: `Predicate<T>`, `Comparator<T>`, `forEach`, stream pipelines
- [x] **Functional Interface**: `@FunctionalInterface ResultFilter<T>`
- [x] **Multithreading**: `MatchingEngine implements Runnable`, `volatile`, daemon thread
- [x] **Custom Exceptions**: 6 exception types with error codes
- [x] **I/O Streams**: `FileWriter`, `BufferedWriter`, `FileOutputStream`, `PrintStream`
- [x] **JDBC**: `PreparedStatement`, `ResultSet`, `Connection` with try-with-resources

### Database
- [x] MySQL 8.0+
- [x] 11 tables with proper PRIMARY KEY, FOREIGN KEY, UNIQUE, NOT NULL constraints
- [x] `FULLTEXT` index on `posts.keywords` and `posts.description`
- [x] Composite indexes on frequently queried column combinations
- [x] Schema normalized to 3NF

### GUI
- [x] Java Swing
- [x] GUI never freezes — matching runs on daemon thread
- [x] `SwingUtilities.invokeLater()` used for all GUI updates from non-EDT threads
- [x] Error dialogs shown for all user-facing failures
- [x] Multiple JFrame windows with proper navigation

---

## Deliverables Checklist

- [x] Complete source code — all Java files in correct package structure
- [x] `3_DATABASE_SCHEMA.sql` — `init_database.sql` and sample data
- [x] `pom.xml` — Maven build configuration with all dependencies
- [x] `README.md` — setup and usage instructions
- [x] `5_CODE_ARCHITECTURE.md` — design decisions explained
- [x] `4_UML_DIAGRAM.txt` — full class hierarchy
- [x] Unit tests — JUnit 4, ≥ 70% coverage
- [x] Integration tests — full end-to-end flow
- [x] `application.properties` — configurable, no hardcoded values
- [x] `build.sh` — compile and run script
- [x] Javadoc on all public methods
- [x] Zero compiler warnings

---

## Pre-Delivery Validation Checklist

### Code
- [ ] `mvn clean compile` — 0 errors
- [ ] `mvn test` — all tests pass
- [ ] `mvn checkstyle:check` — 0 violations
- [ ] IDE shows 0 warnings
- [ ] No TODO or FIXME left in code
- [ ] No `System.out.println` debug statements

### Functionality
- [ ] Login works with valid credentials
- [ ] Login rejected with invalid credentials
- [ ] LOST post creation works end-to-end
- [ ] FOUND post creation works end-to-end
- [ ] Matching engine generates match within 3 seconds
- [ ] Both users receive match notifications
- [ ] Confirm/Reject match buttons work
- [ ] Messages can be exchanged
- [ ] Export to CSV/PDF works
- [ ] Search and filter work correctly
- [ ] Reputation increases on resolve

### Security
- [ ] All SQL uses PreparedStatement
- [ ] User table shows hashed passwords, not plaintext
- [ ] No credentials in source code files

### Performance
- [ ] Login < 1s
- [ ] Post creation < 2s
- [ ] Search < 1s
- [ ] Matching < 2s per 100 posts
- [ ] No UI freeze at any point

### Documentation
- [ ] README.md is complete and accurate
- [ ] Architecture doc explains all layers and design patterns
- [ ] Setup steps reproducible on a fresh machine
