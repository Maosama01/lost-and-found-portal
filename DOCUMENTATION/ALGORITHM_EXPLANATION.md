# Algorithm Explanation — Matching Engine

## Overview

The matching algorithm computes a weighted similarity score (0–100) between a
LOST post and a FOUND post across 5 dimensions.
If the score meets the minimum threshold (65), a `Match` record is created.

---

## Score Formula

```
score = (0.35 × keywordScore)
      + (0.25 × categoryScore)
      + (0.20 × locationScore)
      + (0.15 × colorScore)
      + (0.05 × timeScore)

score is then mapped to 0–100 by multiplying by 100.
```

### Factor 1 — Keyword Score (35%)

**Algorithm**: Average pairwise Levenshtein similarity across keyword sets.

```
For each keyword k1 in post1.keywords:
    Find the best match in post2.keywords using levenshteinSimilarity()
    levenshteinSimilarity(s1, s2) = 1.0 - distance(s1, s2) / max(len1, len2)

keywordScore = sum(bestMatches) / |post1.keywords|
```

**Levenshtein Distance** uses dynamic programming:
```
dp[i][j] = min edits to turn s1[0..i] into s2[0..j]
            edit = insert, delete, or substitute (cost = 1 each)
```

Example: `"iphone"` → `"iphone12"` = distance 2, similarity = 1 - 2/8 = 0.75

---

### Factor 2 — Category Score (25%)

```
categoryScore = 1.0  if post1.itemCategory.equalsIgnoreCase(post2.itemCategory)
             = 0.0   otherwise
```

This is the hardest filter — an Electronics post can't match a Book post.

---

### Factor 3 — Location Score (20%)

**Algorithm**: Haversine great-circle distance between GPS coordinates.

```java
double dLat = toRadians(lat2 - lat1);
double dLon = toRadians(lng2 - lng1);
double a = sin(dLat/2)² + cos(lat1) × cos(lat2) × sin(dLon/2)²;
double km  = EARTH_RADIUS_KM × 2 × atan2(√a, √(1-a));

locationScore = max(0, 1 - km / MAX_DISTANCE_KM)    // MAX_DISTANCE_KM = 5.0
```

Posts > 5 km apart get locationScore = 0.

---

### Factor 4 — Color Score (15%)

**Algorithm**: Fuzzy dictionary match using predefined color families.

```
colorFamilies = {
    "dark": ["black", "charcoal", "dark", "navy"],
    "light": ["white", "cream", "beige", "silver"],
    "red":   ["red", "maroon", "crimson", "pink"],
    ...
}

If both colors are in the same family → score = 1.0
If exact match                         → score = 1.0
If one is null                         → score = 0.5 (unknown)
Else                                   → score = 0.0
```

---

### Factor 5 — Time Score (5%)

```
days = |ChronoUnit.DAYS.between(post1.dateOccurred, post2.dateOccurred)|
timeScore = max(0, 1 - days / MAX_DAYS)    // MAX_DAYS = 30
```

Posts ≤ 1 day apart get timeScore ≈ 1.0. Posts > 30 days apart get 0.

---

## Keyword Extraction

Runs at post creation time. Stored as comma-separated CSV in the database.

```
Input:  "Lost my black iPhone 12 near the library building"
Steps:
  1. Split by whitespace → ["Lost", "my", "black", "iPhone", "12", "near", "the", "library", "building"]
  2. Lowercase all → ["lost", "my", "black", "iphone", "12", "near", "the", "library", "building"]
  3. Remove stopwords {the, a, an, is, it, in, on, at, my, i, was, and, or, ...}
     → ["lost", "black", "iphone", "12", "near", "library", "building"]
  4. Remove tokens shorter than 3 chars → ["lost", "black", "iphone", "library", "building"]
  5. Collect into HashSet (deduplication) → {lost, black, iphone, library, building}

Output: Set<String> = {lost, black, iphone, library, building}
```

---

## Concrete Example

| Factor    | Post 1 (LOST)                | Post 2 (FOUND)               | Score  | Weight | Contribution |
|-----------|------------------------------|------------------------------|--------|--------|-------------|
| Keywords  | {iphone, black, library}     | {iphone, black, library}     | 1.00   | 35%    | 0.35        |
| Category  | Electronics                  | Electronics                  | 1.00   | 25%    | 0.25        |
| Location  | 28.7041, 77.1025             | 28.7045, 77.1028 (~50m away) | 0.99   | 20%    | 0.198       |
| Color     | black                        | dark black                   | 1.00   | 15%    | 0.15        |
| Time      | 1 day apart                  |                              | 0.97   | 5%     | 0.048       |
| **TOTAL** |                              |                              |        |        | **95%** ✅  |

---

## Match Reason String

The algorithm builds a human-readable explanation:

```
"Keywords match 95% (iphone, black, library), Category match (Electronics),
Location match (50m away), Color match (black/dark black), Time proximity (1 day apart)"
```

This string is stored in `Match.matchReason` and displayed in the GUI.

---

## Threshold & False Positives

| Score Range | Interpretation          |
|-------------|-------------------------|
| 90–100%     | Very likely same item   |
| 75–89%      | Probably same item      |
| 65–74%      | Possible match — verify |
| < 65%       | Not a match (discarded) |

The 65% threshold was chosen to balance:
- **Recall**: Don't miss genuine matches
- **Precision**: Don't flood users with false positives
