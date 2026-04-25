# Testing Requirements

## Unit Test Cases

### MatchingAlgorithm Tests

| Test | Input | Expected |
|------|-------|----------|
| `testHighSimilarityMatch` | LostPost("Black iPhone 12") + FoundPost("Found Black iPhone") | score ≥ 65, `isValidMatch` = true |
| `testLowSimilarityMismatch` | LostPost("Black iPhone") + FoundPost("Blue Notebook") | score < 65, `isValidMatch` = false |
| `testKeywordExtraction` | "Lost my black iPhone 12 near the library" | Set contains {black, iphone, 12, library} |
| `testLevenshteinDistance` | ("iphone", "iphone12") | distance = 2 |
| `testColorSimilarity` | ("black", "dark black") | score > 0.7 |
| `testLocationDistance` | (28.7041, 77.1025), (28.7050, 77.1032) | haversine < 1 km |

### PostService Tests

| Test | Input | Expected |
|------|-------|----------|
| `testCreatePost` | new LostPost(...) | saved to DB, enqueued in MatchingEngine |
| `testSearchPostsFullText` | keyword = "iphone" | all results contain "iphone" |
| `testFilterByCategory` | category = "Electronics" | all results have category == Electronics |
| `testGetPostsByLocation` | lat, lng, radiusKm | all results within radius |

### MatchService Tests

| Test | Input | Expected |
|------|-------|----------|
| `testConfirmMatch` | matchId, userId | status = CONFIRMED, reputation +5, notification created |
| `testRejectMatch` | matchId, userId | status = REJECTED, other party notified |
| `testResolveMatch` | matchId | both posts = MATCHED, both users +10 reputation |

### AuthService Tests

| Test | Input | Expected |
|------|-------|----------|
| `testLoginSuccess` | valid username/password | User returned, session token created |
| `testLoginFailure` | invalid credentials | `InvalidLoginException` thrown |
| `testRegister` | new Student(...) | saved with hashed password |

---

## Integration Tests

### testEndToEndMatching
```
1. Create student1, student2 → save to DB
2. student1 creates LostPost("Black iPhone 12") → enqueued
3. student2 creates FoundPost("Found Black iPhone") → enqueued
4. Wait 3 seconds for MatchingEngine
5. Retrieve matches for LostPost → assert FoundPost in results
6. Assert match score >= 65%
7. student1 confirms match → status = SUGGESTED (still)
8. student2 confirms match → status = CONFIRMED
9. Assert both users have notifications
10. Assert reputation increased (+5 each)
11. resolveMatch() → status = RESOLVED
12. Assert both posts MATCHED, reputation +10 each
```

### testMessageExchange
```
1. Create a CONFIRMED match
2. sendMessage(user1 → user2, "Is this your phone?")
3. getConversation(matchId) → assert 1 message, correct content
4. markConversationAsRead(matchId, user2)
5. Assert message.readAt is set
```

### testExport
```
1. Create 3 resolved matches
2. exportToCSV(userId, "path/matches.csv")
3. Assert file exists and has 4 lines (header + 3 rows)
4. exportToPDF(userId, "path/matches_report.txt")
5. Assert file exists and contains "MATCH REPORT"
```

---

## Manual Testing Checklist

### Login Flow
- [ ] Login with `student1` / `password123` → dashboard opens
- [ ] Login with wrong password → error dialog shown
- [ ] Login with `admin` / `admin123` → admin dashboard opens

### Create Post Flow
- [ ] Create LOST post: title, description, category=Electronics, color=Black, brand=Apple, location
- [ ] Post appears in "My Posts" tab immediately
- [ ] Keywords auto-extracted from description

### Matching Flow
- [ ] Create a FOUND post similar to the LOST post
- [ ] Wait ~3 seconds
- [ ] Matching engine log shows match processing
- [ ] Match appears in both users' "My Matches" with score and reason

### Confirmation Flow
- [ ] User1 clicks "Confirm" on match → status stays SUGGESTED
- [ ] User2 clicks "Confirm" on match → status changes to CONFIRMED
- [ ] Both users see status = CONFIRMED
- [ ] Both users see notification badge

### Search Flow
- [ ] Search "iphone" → shows relevant posts
- [ ] Filter by category "Electronics" → only electronics shown
- [ ] Sort by date → newest first

### Export Flow
- [ ] Export to CSV → file opens, contains data
- [ ] Export to PDF → file opens, formatted report

---

## Performance Tests

| Operation | Target | How to Test |
|-----------|--------|-------------|
| Login | < 1 second | Stopwatch in AuthServiceTest |
| Create Post | < 2 seconds | Stopwatch in PostServiceTest |
| Search 1000+ posts | < 1 second | Load sample_data.sql with 1000 posts, time query |
| Match generation (100 posts) | < 2 seconds | Create 100 posts, measure MatchingEngine cycle |
| Dashboard load | < 2 seconds | GUI manual test, stopwatch |

---

## Security Tests

| Test | Input | Expected Outcome |
|------|-------|-----------------|
| SQL Injection | `' OR '1'='1` in username | No data leak, no error |
| SQL Injection | `'; DROP TABLE users; --` in title | Table intact, error handled |
| Password storage | Query users table | `password_hash` column, not plaintext |
| Session spoofing | Random UUID as session token | `verifySession()` returns null |
| Student as Admin | Student user calls admin API | `SecurityException` or redirect |
| Input validation | Empty title submit | Error dialog: "Title required" |
| Input validation | Title of 1 character | Error dialog: "Title too short" |

---

## Code Quality Checks

- [ ] Zero hardcoded DB credentials
- [ ] Every SQL statement uses `PreparedStatement`
- [ ] Every `Connection`, `Statement`, `ResultSet` closed in `finally` or try-with-resources
- [ ] All public methods have `/** Javadoc */`
- [ ] `log4j` logger used for INFO/WARN/ERROR (no `System.out`)
- [ ] No dead code (`// Unreachable` or commented-out blocks)
- [ ] Consistent naming: `camelCase` for fields/methods, `PascalCase` for classes, `UPPER_CASE` for constants
- [ ] `mvn checkstyle:check` passes with zero violations
