# Lost & Found Portal — Architecture Guide

## System Overview

The Lost & Found Portal is a layered Java application organized into 5 horizontal layers.
Data flows strictly top-down:  **GUI → Service → Repository → DAO → MySQL**

```
┌────────────────────────────────────────────┐
│          Presentation Layer (Swing GUI)    │
│  LoginFrame, StudentDashboard, ...         │
└─────────────────────┬──────────────────────┘
                      │ calls
┌─────────────────────▼──────────────────────┐
│          Service Layer                     │
│  AuthService, PostService, MatchService    │
│  NotificationService                       │
└─────────────────────┬──────────────────────┘
                      │ delegates to
┌─────────────────────▼──────────────────────┐
│          Repository Layer (Generic<T>)     │
│  UserRepository, PostRepository, ...       │
│  filterBy(Predicate), sortBy(Comparator)   │
└─────────────────────┬──────────────────────┘
                      │ delegates to
┌─────────────────────▼──────────────────────┐
│          DAO Layer (JDBC)                  │
│  UserDAO, PostDAO, MatchDAO, ...           │
│  PreparedStatement everywhere              │
└─────────────────────┬──────────────────────┘
                      │ SQL
┌─────────────────────▼──────────────────────┐
│          Database Layer (MySQL 8.0)        │
│  11 tables, FULLTEXT indexes, FK constraints│
└────────────────────────────────────────────┘

                Background Thread:
┌───────────────────────────────────────────────────┐
│  MatchingEngine (Runnable, daemon thread)          │
│  Polls ConcurrentLinkedQueue<Post> every 2s        │
│  Calls MatchingAlgorithm.calculateSimilarity()     │
│  Saves Match → notifies MatchingListener[]         │
│  SwingUtilities.invokeLater() for any GUI updates  │
└───────────────────────────────────────────────────┘
```

---

## Design Patterns Used

| Pattern        | Purpose                                  | Where                          |
|----------------|------------------------------------------|--------------------------------|
| **Singleton**  | One DB connection shared across app      | `DatabaseConnection`           |
| **Observer**   | Notify GUI when match is found           | `MatchingListener`, `Notifiable` |
| **Repository** | Generic data access abstraction          | `Repository<T>` abstract class |
| **Strategy**   | Swap matching algorithms easily          | `Matchable<T,S>` interface     |
| **DAO**        | Hide SQL from service layer              | `*DAO.java` classes            |
| **Template**   | Common CRUD in Repository, specialize below | `Repository<T>` + concrete repos |

---

## Key Data Flows

### Post Creation Flow
```
User fills CreatePostFrame
  → PostService.createPost(post)
    → PostRepository.save(post)
      → PostDAO.save(post)      [PreparedStatement INSERT]
    → MatchingEngine.addToMatchQueue(post)  [ConcurrentLinkedQueue.offer()]
```

### Matching Flow
```
MatchingEngine.run() polls queue every 2s
  → Gets Post P (e.g., LostPost)
  → Queries PostRepository for all FoundPosts
  → For each candidate C:
      score = MatchingAlgorithm.calculateSimilarity(P, C)
      if score >= 65:
          match = new Match(P, C, score, reason)
          MatchRepository.save(match)
          NotificationService.createNotification(...)
          listeners.forEach(l -> l.onMatchGenerated(match))
```

### Confirm/Resolve Flow
```
User clicks "Confirm" in StudentDashboard
  → MatchService.confirmMatch(matchId, userId)
    → match.confirmByUser(user)     [sets confirmedByUser1 or 2]
    → if areBothConfirmed():
        match.status = CONFIRMED
        user.addReputation(5) x2
        notificationService.createNotification() x2
        matchRepository.update(match)
```

---

## Multithreading Safety Rules

1. `MatchingEngine` runs on its **own daemon thread** — never on the Swing EDT
2. All GUI updates from MatchingEngine callbacks **must** use `SwingUtilities.invokeLater()`
3. `matchQueue` is a `ConcurrentLinkedQueue` — thread-safe for concurrent offer/poll
4. `volatile boolean running` ensures the stop signal is visible to the engine thread immediately
5. `DatabaseConnection.getInstance()` is `synchronized` — safe for multi-thread access

---

## Exception Handling Strategy

All custom exceptions extend `LostFoundSystemException` (checked).

| Layer      | Responsibility                          |
|------------|----------------------------------------|
| DAO        | Wraps `SQLException` → re-throws or logs |
| Repository | Propagates DAO exceptions upward       |
| Service    | Throws custom exceptions with context  |
| GUI        | Catches all exceptions → shows `JOptionPane.showMessageDialog()` |

The GUI **never crashes silently**; all errors are surfaced to the user via dialogs.

---

## Database Index Strategy

| Index                       | Type     | Purpose                         |
|-----------------------------|----------|---------------------------------|
| `ft_posts_keywords`         | FULLTEXT | Fast keyword search             |
| `ft_posts_description`      | FULLTEXT | Fast description search         |
| `idx_posts_type`            | BTREE    | Filter LOST vs FOUND            |
| `idx_posts_status`          | BTREE    | Filter ACTIVE posts             |
| `idx_matches_score`         | BTREE    | Sort matches by score           |
| `uq_match_pair`             | UNIQUE   | Prevent duplicate matches       |
| `idx_notif_unread`          | COMPOSITE| Fast unread count per user      |
