# Lost & Found Portal - Project Specification

## Executive Summary
Intelligent auto-matching system for lost and found items on college campuses.
The system uses a weighted similarity algorithm to automatically suggest potential
matches between lost and found posts, notifying both parties.

---

## Project Objectives
- [ ] Enable students to post lost/found items with descriptions
- [ ] Automatically match similar lost & found posts using keyword/location/color matching
- [ ] Notify users when potential matches are found
- [ ] Allow matched users to contact each other
- [ ] Export match results to CSV/PDF
- [ ] Track user reputation based on successful matches

---

## Core Features

### 1. User Management
- ✅ Student registration & login (registration number, dept, semester)
- ✅ Admin users for moderation
- ✅ Reputation scoring system (0-100)
- ✅ Session management with token-based auth

### 2. Post Creation & Management
- ✅ Create LOST or FOUND posts
- ✅ Include: title, description, category, location, date, color, brand/model
- ✅ Automatic keyword extraction from description
- ✅ Image upload support (path storage)
- ✅ Post status tracking: ACTIVE, MATCHED, CLOSED, ARCHIVED
- ✅ View count tracking

### 3. Auto-Matching Algorithm (THE UNIQUE PART)
- ✅ Weighted similarity scoring:
  - Keywords (35%): Levenshtein distance
  - Category (25%): Exact match
  - Location (20%): Haversine formula (geographic distance)
  - Color (15%): Fuzzy matching
  - Time (5%): Date proximity
- ✅ Minimum threshold: 65% similarity
- ✅ Background processing via daemon thread
- ✅ Match reason explanation provided to users

### 4. Match Management
- ✅ View suggested matches with score explanation
- ✅ Both parties must confirm match for resolution
- ✅ Message exchange between matched users
- ✅ Resolve match as successful (item recovered)
- ✅ Reject non-matching suggestions

### 5. Notifications
- ✅ Real-time notifications for new matches
- ✅ Message notifications
- ✅ Post activity updates
- ✅ Mark as read/unread
- ✅ Notification badge count

### 6. Search & Discovery
- ✅ Full-text search on keywords
- ✅ Filter by category, post type, location, date
- ✅ Sort by relevance, views, date

### 7. Export & Reporting
- ✅ Export match results to CSV (FileWriter/BufferedWriter)
- ✅ Export to PDF-style text (FileOutputStream)
- ✅ Admin dashboard with statistics

---

## Technology Stack

| Component      | Technology                          |
|----------------|-------------------------------------|
| Language       | Java 11+                            |
| UI Framework   | Java Swing                          |
| Database       | MySQL 8.0                           |
| Database Access| JDBC (PreparedStatement, ResultSet) |
| Build Tool     | Maven 3.6+                          |
| Testing        | JUnit 4                             |

---

## OOP Principles Applied

- ✅ **Inheritance**: User → Student/Admin, Post → LostPost/FoundPost
- ✅ **Abstract Classes**: User, Post (enforce contract in subclasses)
- ✅ **Interfaces**: Matchable<T,S>, Searchable<T>, Exportable, Notifiable, Identifiable
- ✅ **Polymorphism**: match() method differs in LostPost vs FoundPost
- ✅ **Encapsulation**: Private fields, public getters/setters

---

## Advanced Java Concepts

- ✅ **Generics**: Repository<T>, Matchable<Post, Double>
- ✅ **Collections**: List, Set, Map, Queue (ConcurrentLinkedQueue)
- ✅ **Lambdas**: Stream operations, functional interfaces
- ✅ **Multithreading**: MatchingEngine extends Runnable, volatile fields
- ✅ **Custom Exceptions**: TimeUpException, InvalidLoginException, etc.
- ✅ **I/O Streams**: FileWriter, BufferedWriter, FileOutputStream, PrintStream
- ✅ **Functional Interfaces**: @FunctionalInterface ResultFilter<T>

---

## Database Tables

See `3_DATABASE_SCHEMA.sql` for complete schema with:
- users, posts, matches, notifications, messages
- match_queue, audit_log, and supporting tables

Total: 11 core tables with proper relationships and constraints.

---

## Deployment Architecture

```
User Layer (Swing GUI)
        ↓
Service Layer (PostService, MatchService, etc.)
        ↓
Repository Layer (Generic<T> with lambdas)
        ↓
DAO Layer (JDBC, PreparedStatement)
        ↓
Database Layer (MySQL)

Background Thread:
MatchingEngine (Runnable) → Polls match_queue every 2s → Generates matches → Notifies listeners
```

---

## Project Timeline

| Week   | Focus                                   |
|--------|-----------------------------------------|
| Week 1 | Models, Database, JDBC                  |
| Week 2 | Algorithm, Services, Threading          |
| Week 3 | GUI Frames, Integration                 |
| Week 4 | Testing, Polish, Deployment             |

---

## Success Criteria

- ✅ All OOP principles applied correctly
- ✅ Auto-matching algorithm works (65%+ threshold)
- ✅ Background matching engine doesn't block UI
- ✅ All services tested with unit & integration tests
- ✅ JDBC PreparedStatement used everywhere
- ✅ Generics<T> in Repository layer
- ✅ Lambdas in search/filter operations
- ✅ Custom exceptions thrown appropriately
- ✅ GUI shows real data from database
- ✅ End-to-end flow: Create post → Auto-match → Notify → Confirm → Resolve
