# Code Architecture & Design Decisions

## Layer Breakdown

### Presentation Layer (GUI)
- **Technology**: Java Swing
- **Responsibility**: Display data, handle user input
- **Key Classes**: `LoginFrame`, `StudentDashboard`, `CreatePostFrame`, `PostDetailFrame`, `AdminDashboard`
- **Rule**: Always use `SwingUtilities.invokeLater()` for thread-safe GUI updates from background threads

### Service Layer
- **Technology**: Plain Java POJOs
- **Responsibility**: Business logic, orchestration, validation
- **Classes**: `AuthService`, `PostService`, `MatchService`, `NotificationService`
- **Pattern**: Services delegate to the Repository layer; no direct DAO access

### Repository Layer
- **Technology**: Generic abstract `Repository<T>`
- **Responsibility**: Data-access abstraction with lambda-based filtering and sorting
- **Key API**:
  - `filterBy(Predicate<T>)` → Stream-based filtering
  - `sortBy(Comparator<T>)` → Stream-based sorting
  - `findById(id)` → Returns `Optional<T>` (null-safe)

### DAO Layer
- **Technology**: JDBC (`PreparedStatement`, `ResultSet`)
- **Responsibility**: Direct database interaction
- **Rule**: **ALWAYS use PreparedStatement** — never concatenate strings into SQL
- **Pattern**: Each DAO has a private `mapRowToObject(ResultSet rs)` helper

### Database Layer
- **Technology**: MySQL 8.0
- **Tables**: 11 core tables
- **Key index**: `FULLTEXT` on `posts.keywords` and `posts.description` for fast search

---

## Key Algorithms

### 1. Matching Algorithm (`MatchingAlgorithm.java`)

```
Input:  Post1 (LOST), Post2 (FOUND)
Output: Double score (0–100)

score = (0.35 × keywordScore)
      + (0.25 × categoryScore)
      + (0.20 × locationScore)
      + (0.15 × colorScore)
      + (0.05 × timeScore)

Where:
  keywordScore  = 1 - (levenshteinDistance / maxLength)
  categoryScore = 1.0 if exact match, else 0.0
  locationScore = 1 - (kmDistance / MAX_DISTANCE_KM)
  colorScore    = fuzzyMatch(color1, color2)
  timeScore     = 1 - (daysDifference / MAX_DAYS)

Threshold: score >= 65 → valid match
```

### 2. Keyword Extraction (`Post.extractKeywords()`)

```
1. Split description by whitespace
2. Convert all tokens to lowercase
3. Remove stopwords: {the, a, an, is, it, in, on, at, my, i, was}
4. Remove tokens with length < 3
5. Collect into Set<String> (auto-deduplication)
```

### 3. Levenshtein Distance (`MatchingAlgorithm.levenshteinDistance()`)

Dynamic programming approach:

```
dp[i][j] = minimum edits to transform s1[0..i] → s2[0..j]
Edits: insert, delete, substitute (each costs 1)

"iphone" → "iphone12" = 2 edits (insert '1', insert '2')
similarity = 1 - (distance / max(len1, len2))
```

### 4. Haversine Distance (`MatchingAlgorithm.haversineDistance()`)

```java
double dLat = Math.toRadians(lat2 - lat1);
double dLon = Math.toRadians(lng2 - lng1);
double a = Math.sin(dLat/2)*Math.sin(dLat/2)
         + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
         * Math.sin(dLon/2) * Math.sin(dLon/2);
double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1-a));
return EARTH_RADIUS_KM * c;
```

---

## Threading Model

### MatchingEngine (`implements Runnable`)

```
while (running && !Thread.interrupted()) {
    Post newPost = matchQueue.poll();       // ConcurrentLinkedQueue.poll() — thread-safe
    if (newPost != null) {
        for (Post candidate : postRepository.findByOppositeType(newPost.getPostType())) {
            double score = algorithm.calculateSimilarity(newPost, candidate);
            if (algorithm.isValidMatch(score)) {
                Match match = new Match(newPost, candidate, score, buildReason());
                matchRepository.save(match);
                listeners.forEach(l -> l.onMatchGenerated(match));   // notify observers
            }
        }
    } else {
        Thread.sleep(pollIntervalMs);      // 2000 ms back-off
    }
}
```

**Key decisions:**
| Decision | Rationale |
|----------|-----------|
| Daemon thread | App exits cleanly without waiting for engine |
| `volatile boolean running` | Visibility across threads, cheaper than synchronized |
| `ConcurrentLinkedQueue` | Lock-free FIFO; safe for producer (EDT) / consumer (engine) |
| `SwingUtilities.invokeLater()` | GUI updates pushed back to EDT from engine thread |

---

## Collections Usage

| Collection | Type | Usage | Location |
|------------|------|-------|----------|
| `List<Post>` | ArrayList | Ordered search results | `PostRepository.findAll()` |
| `List<Match>` | ArrayList | Match suggestions per post | `MatchService.getMatchesForPost()` |
| `Set<String>` | HashSet | Unique keywords | `Post.extractKeywords()` |
| `Map<String, Double>` | HashMap | Algorithm weight map | `MatchingAlgorithm.WEIGHTS` |
| `Queue<Post>` | ConcurrentLinkedQueue | Async match queue | `MatchingEngine.matchQueue` |
| `List<MatchingListener>` | ArrayList | Observer pattern | `MatchingEngine.listeners` |
| `Optional<T>` | Optional | Null-safe retrieval | `Repository.findById()` |

---

## Generics & Lambdas

### Generic Repository<T>

```java
public abstract class Repository<T> {
    protected List<T> items = new ArrayList<>();

    public List<T> filterBy(Predicate<T> predicate) {
        return items.stream()
                    .filter(predicate)
                    .collect(Collectors.toList());
    }

    public List<T> sortBy(Comparator<T> comparator) {
        return items.stream()
                    .sorted(comparator)
                    .collect(Collectors.toList());
    }

    public long count() { return items.size(); }
}
```

### Lambda Usage Examples

```java
// Filter active posts with lambda predicate
List<Post> active = postRepository.filterBy(
    p -> p.getPostStatus() == PostStatus.ACTIVE
);

// Sort matches by score descending
List<Match> sorted = matches.stream()
    .sorted((m1, m2) -> Double.compare(m2.getScore(), m1.getScore()))
    .collect(Collectors.toList());

// @FunctionalInterface usage
@FunctionalInterface
interface ResultFilter<T> { boolean filter(T item); }
ResultFilter<Match> confirmed = m -> m.areBothConfirmed();
List<Match> confirmedMatches = matchRepository.filterBy(confirmed::filter);

// Observer notification with forEach lambda
listeners.forEach(l -> l.onMatchGenerated(match));

// Statistics with stream count
long activeCount = posts.stream()
    .filter(p -> p.getPostStatus() == PostStatus.ACTIVE)
    .count();
```

---

## Exception Hierarchy

```
Exception
└── LostFoundSystemException   (base, checked, code: 2000)
    ├── PostNotFoundException   (code: 2001) — post not in DB
    ├── InvalidMatchException   (code: 2002) — illegal match operation
    ├── DuplicatePostException  (code: 2003) — post created twice
    ├── InvalidLoginException   (code: 2004) — bad credentials
    ├── UserNotFoundException   (code: 2005) — user not found
    └── MatchingEngineException (code: 2006) — engine failure
```

Each exception carries:
- Descriptive message (human-readable)
- Integer error code (for logging)
- Original stack trace (via `super(message, cause)`)

---

## File I/O Details

### CSV Export (`FileWriter` + `BufferedWriter`)

```java
try (BufferedWriter bw = new BufferedWriter(new FileWriter(path))) {
    bw.write("MatchID,LostPost,FoundPost,Score,Status,Date");
    bw.newLine();
    for (Match m : matches) {
        bw.write(String.format("%d,%s,%s,%.2f,%s,%s",
            m.getMatchId(), m.getLostPost().getTitle(),
            m.getFoundPost().getTitle(), m.getMatchScore(),
            m.getMatchStatus(), m.getCreatedAt()));
        bw.newLine();
    }
}
```

### PDF-style Export (`FileOutputStream` + `PrintStream`)

```java
try (PrintStream ps = new PrintStream(new FileOutputStream(path))) {
    ps.println("=== LOST & FOUND MATCH REPORT ===");
    ps.printf("Generated: %s%n", LocalDateTime.now());
    for (Match m : matches) {
        ps.printf("Match #%d | Score: %.1f%%%n", m.getMatchId(), m.getMatchScore());
        ps.println("  Lost:  " + m.getLostPost().getTitle());
        ps.println("  Found: " + m.getFoundPost().getTitle());
        ps.println("  Reason: " + m.getMatchReason());
        ps.println("---");
    }
}
```

---

## Security Checklist

| Concern | Implementation |
|---------|---------------|
| SQL Injection | `PreparedStatement` everywhere, no string concatenation |
| Password storage | `SHA-256` via `MessageDigest` |
| Session management | `UUID.randomUUID().toString()` tokens |
| Input validation | Non-blank checks + length limits in services |
| Admin gating | `user.getUserType() == UserType.ADMIN` checks in services |
