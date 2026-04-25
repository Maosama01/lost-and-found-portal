# Implementation Checklist

## Phase 1: Models & Enums (Days 1–3)

### Enums
- [ ] `UserType.java` — ADMIN, STUDENT
- [ ] `PostType.java` — LOST, FOUND
- [ ] `PostStatus.java` — ACTIVE, MATCHED, CLOSED, ARCHIVED
- [ ] `MatchStatus.java` — SUGGESTED, CONFIRMED, REJECTED, RESOLVED
- [ ] `NotificationType.java` — NEW_MATCH, MESSAGE, POST_ACTIVITY, SYSTEM

### Interfaces
- [ ] `Identifiable.java` — `getId(): int`
- [ ] `Matchable.java` — `@FunctionalInterface`, `calculateSimilarity()`, `isValidMatch()`
- [ ] `Notifiable.java` — `onMatchFound()`, `onMessageReceived()`
- [ ] `Searchable.java` — `search()`, `filterByCategory()`, `sortBy()`
- [ ] `Exportable.java` — `exportToCSV(path)`, `exportToPDF(path)`
- [ ] `MatchingListener.java` — `onMatchGenerated()`, `onMatchingComplete()`

### Abstract Classes
- [ ] `User.java` (abstract, implements Identifiable, Notifiable)
  - [ ] All private fields with getters/setters
  - [ ] `addReputation(int)`, `removeReputation(int)`
  - [ ] `abstract getDashboard()`, `abstract getWelcomeMessage()`

- [ ] `Post.java` (abstract, implements Searchable<Post>)
  - [ ] All fields, constructor
  - [ ] `extractKeywords()` returns `Set<String>`
  - [ ] `close()`, `archive()`, `markMatched()`, `incrementViews()`
  - [ ] `abstract match(Post other): Match`

### Concrete Model Classes
- [ ] `Student extends User`
  - [ ] `enrollmentNo`, `department`, `semester`
  - [ ] `favorites: List<Post>`
  - [ ] `addFavorite()`, `removeFavorite()`

- [ ] `Admin extends User`
  - [ ] `adminCode: String`

- [ ] `LostPost extends Post`
  - [ ] `rewardAmount: BigDecimal`, `timeRange`, `searchArea`
  - [ ] `postType` set to `PostType.LOST` in constructor
  - [ ] Implement `match(Post other): Match`

- [ ] `FoundPost extends Post`
  - [ ] `findDate: LocalDate`, `finderNotes: String`
  - [ ] `postType` set to `PostType.FOUND` in constructor
  - [ ] Implement `match(Post other): Match`

- [ ] `Match implements Identifiable, Exportable`
  - [ ] `matchId`, `lostPost`, `foundPost`, `matchScore`, `matchReason`
  - [ ] `algorithmVersion`, `matchStatus`, `confirmedByUser1/2`
  - [ ] `createdAt`, `resolvedAt`
  - [ ] `confirmByUser(User)`, `areBothConfirmed()`, `markResolved()`
  - [ ] `exportToCSV(path)` using FileWriter/BufferedWriter
  - [ ] `exportToPDF(path)` using FileOutputStream/PrintStream

- [ ] `Notification implements Identifiable`
  - [ ] All fields, `markAsRead()`

- [ ] `Message implements Identifiable`
  - [ ] All fields, `markAsRead()`

---

## Phase 2: Database & JDBC (Days 4–6)

### DatabaseConnection (Singleton)
- [ ] `private static DatabaseConnection instance`
- [ ] `private constructor`
- [ ] `getInstance()` — synchronized
- [ ] `getConnection()` — reads from `application.properties`
- [ ] `closeConnection()` — throws `SQLException`

### UserDAO
- [ ] `findById(id)` — PreparedStatement
- [ ] `findByUsername(username)` — PreparedStatement
- [ ] `save(user)` — PreparedStatement (INSERT)
- [ ] `update(user)` — PreparedStatement (UPDATE)
- [ ] `findAll()` — Statement
- [ ] `delete(id)` — PreparedStatement
- [ ] `mapRowToUser(ResultSet)` — private helper

### PostDAO
- [ ] `findById(id)`, `findByUser(userId)`, `findActive()`
- [ ] `findByCategory(category)`, `findByType(postType)`
- [ ] `searchFullText(keyword)` — MATCH...AGAINST
- [ ] `save(post)`, `update(post)`, `delete(id)`
- [ ] `mapRowToPost(ResultSet)` — private helper

### MatchDAO
- [ ] `findById(id)`, `findByPost(postId)`, `findUnconfirmed()`
- [ ] `save(match)`, `update(match)`
- [ ] `mapRowToMatch(ResultSet)`

### NotificationDAO
- [ ] `findByUser(userId)`, `findUnread(userId)`
- [ ] `save(notif)`, `update(notif)`, `delete(id)`

### MessageDAO
- [ ] `findByMatch(matchId)`
- [ ] `save(message)`, `update(message)`

---

## Phase 3: Repositories (Days 7–8)

- [ ] `Repository<T>` — abstract with all generic CRUD + stream ops
- [ ] `UserRepository extends Repository<User>` — delegates to UserDAO
- [ ] `PostRepository extends Repository<Post>` — + `findByUser()`, `findByCategory()`, `searchFullText()`
- [ ] `MatchRepository extends Repository<Match>` — + `findByPost()`, `findUnconfirmed()`
- [ ] `NotificationRepository extends Repository<Notification>`
- [ ] `MessageRepository extends Repository<Message>`

---

## Phase 4: Algorithm & Threading (Days 9–10)

### MatchingAlgorithm
- [ ] `calculateSimilarity(p1, p2): Double` — weighted 5-factor formula
- [ ] `isValidMatch(score): boolean` — score >= 65
- [ ] `levenshteinDistance(s1, s2): int` — DP table
- [ ] `haversineDistance(lat1,lng1,lat2,lng2): double` — great-circle
- [ ] `calculateColorSimilarity(c1, c2): double` — fuzzy map
- [ ] `calculateTimeProximity(d1, d2): double` — days diff
- [ ] `extractKeywords(text): Set<String>` — stopword removal

### MatchingEngine
- [ ] `ConcurrentLinkedQueue<Post> matchQueue`
- [ ] `volatile boolean running`
- [ ] `volatile long pollIntervalMs`
- [ ] `start()` — creates daemon thread, sets running=true
- [ ] `stop()` — sets running=false, joins thread
- [ ] `run()` — main loop: poll → calculate → save → notify
- [ ] `addToMatchQueue(Post)`, `getQueueSize()`
- [ ] `addMatchingListener()`, `removeMatchingListener()`

---

## Phase 5: Services (Days 11–12)

### AuthService
- [ ] `login(username, password)` — throws `InvalidLoginException`
- [ ] `register(user)` — throws `DuplicateUserException`, hashes password
- [ ] `logout(userId)`, `verifySession(token)`
- [ ] `hashPassword(pwd): String` — SHA-256

### PostService
- [ ] `createPost(post)` — throws `DuplicatePostException`, enqueues in engine
- [ ] `getPostById(id)` — throws `PostNotFoundException`
- [ ] `searchPosts(keyword): List<Post>` — full-text + lambda filter
- [ ] `getPostsByCategory(cat)` — `filterBy(p -> p.getItemCategory().equals(cat))`
- [ ] `getActivePostsSortedByDate()`, `getPostsByType()`, `getPostsByLocation()`
- [ ] `closePost(id)`, `incrementViews(id)`, `updatePost()`
- [ ] `getPostStatistics(): Map<String, Object>` — stream counts

### MatchService
- [ ] `getMatchesForPost(postId)` — sorted by score desc
- [ ] `getMatchesForUser(userId)` — lambda filter both parties
- [ ] `confirmMatch(matchId, userId)` — throws `InvalidMatchException`
- [ ] `rejectMatch(matchId, userId)`, `resolveMatch(matchId)`
- [ ] `exportMatches(userId, format, path)` — CSV or PDF
- [ ] `getMatchStatistics(userId): Map<String, Long>`

### NotificationService
- [ ] `createNotification(notif)` — save + forEach listener
- [ ] `getUnreadNotifications(userId)`, `getUnreadCount(userId)`
- [ ] `markAsRead(notificationId)`, `markAllAsRead(userId)`
- [ ] `sendMessage(message)` — save + forEach listener
- [ ] `getConversation(matchId): List<Message>` — sorted by time ASC

---

## Phase 6: GUI (Days 13–17)

### LoginFrame
- [ ] `JTextField usernameField`, `JPasswordField passwordField`
- [ ] `JComboBox<String> roleCombo` — STUDENT / ADMIN
- [ ] `onLoginClicked()` → `authService.login()` → open dashboard or show error

### StudentDashboard
- [ ] `JTabbedPane` with 4 tabs: My Posts, Browse, My Matches, Messages
- [ ] "Create New Post" button → `CreatePostFrame`
- [ ] `PostCard` component — title, category, views, "View Details" button
- [ ] `MatchCard` component — score, reason, Confirm/Reject/Resolve buttons

### CreatePostFrame
- [ ] All fields: title, type, category, description, location, color, brand
- [ ] `onSubmitPost()` — validate → create post → call `postService.createPost()`

### PostDetailFrame
- [ ] Display full post info
- [ ] "Suggested Matches" section with `MatchCard` per match

### MatchesFrame
- [ ] Tabs: Suggested, Confirmed, Resolved

### AdminDashboard
- [ ] Stats: total posts, matches, active users, success rate
- [ ] User management table

### Application.java (Bootstrap)
- [ ] Init: DB → DAOs → Repos → Algorithm → Engine → Services
- [ ] `SwingUtilities.invokeLater(() -> new LoginFrame(...).setVisible(true))`
- [ ] Catch `SQLException` → error dialog → `System.exit(1)`

---

## Phase 7: Testing (Days 18–19)

### Unit Tests (`JUnit 4`)
- [ ] `MatchingAlgorithmTest` — high/low match, keyword extraction, Levenshtein, color, location
- [ ] `PostServiceTest` — createPost, search, filterByCategory, getByLocation
- [ ] `AuthServiceTest` — login success/failure, register
- [ ] `MatchServiceTest` — confirm, reject, resolve

### Integration Tests
- [ ] End-to-end: Create post → Engine → Match → Confirm → Resolve → Reputation
- [ ] Message exchange test
- [ ] Export to CSV/PDF test

---

## Phase 8: Cleanup (Day 20)

- [ ] Remove all `System.out.println` debug statements
- [ ] Add Javadoc to all `public` methods
- [ ] Run `mvn clean test` — all tests pass
- [ ] Run `mvn checkstyle:check` — no violations
- [ ] Verify no hardcoded credentials
- [ ] `mvn clean package` — produces runnable JAR

---

## Final Success Criteria

- [ ] `mvn clean compile` — no errors
- [ ] `mvn test` — ≥ 80% coverage, all pass
- [ ] End-to-end GUI demo works (post → match → confirm → resolve)
- [ ] No `NullPointerException` in normal usage
- [ ] No SQL injection vector
- [ ] All custom exceptions thrown appropriately
- [ ] Export CSV/PDF files created correctly
- [ ] Matching engine runs without blocking UI
