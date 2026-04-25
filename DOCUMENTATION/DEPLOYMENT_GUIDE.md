# Deployment Guide

## Prerequisites

| Tool    | Minimum Version | Check Command         |
|---------|-----------------|-----------------------|
| Java    | 11              | `java -version`       |
| MySQL   | 8.0             | `mysql --version`     |
| Maven   | 3.6             | `mvn -version`        |
| Git     | 2.x             | `git --version`       |

---

## Step 1: Clone the Repository

```bash
git clone <repository-url>
cd lost-found-portal
```

---

## Step 2: Set Up MySQL Database

```bash
# Log in to MySQL
mysql -u root -p

# Run the schema script
mysql -u root -p < sql/init_database.sql
```

This creates:
- Database: `lost_found`
- All 11 tables with indexes and constraints
- Sample users and posts for testing

**Verify:**
```sql
USE lost_found;
SHOW TABLES;
SELECT username, user_type, reputation FROM users;
```

---

## Step 3: Configure Application

Edit `src/main/resources/config/application.properties`:

```properties
db.url=jdbc:mysql://localhost:3306/lost_found?useSSL=false&serverTimezone=UTC
db.username=root
db.password=YOUR_ACTUAL_PASSWORD_HERE
```

> ⚠️ Never commit real passwords to version control.

---

## Step 4: Build

```bash
# Option A: Using build script
chmod +x CONFIGURATION/build.sh
./CONFIGURATION/build.sh run

# Option B: Using Maven directly
mvn clean compile
mvn test           # optional: run unit tests
mvn package        # creates runnable JAR
```

---

## Step 5: Run

```bash
# Option A: From classes (development)
mvn exec:java -Dexec.mainClass="com.lostfound.Application"

# Option B: From fat JAR (production)
java -jar target/lost-found-portal-1.0.0-runnable.jar

# Option C: Build script
./CONFIGURATION/build.sh package
```

---

## Default Login Credentials

| Role    | Username  | Password    |
|---------|-----------|-------------|
| Student | student1  | password123 |
| Student | student2  | password123 |
| Admin   | admin     | admin123    |

> Change all passwords before any production deployment.

---

## Directory Structure After Build

```
lost-found-portal/
├── target/
│   ├── classes/                  ← compiled .class files
│   ├── lost-found-portal-1.0.0-runnable.jar   ← fat JAR
│   └── surefire-reports/         ← test results
├── logs/
│   └── lostfound.log             ← application log
└── exports/                      ← CSV/PDF match exports (created at runtime)
```

---

## Troubleshooting

### "Communications link failure"
- MySQL not running → `sudo service mysql start`
- Wrong port in `db.url` → default is 3306
- Firewall blocking connection

### "Access denied for user 'root'"
- Wrong password in `application.properties`
- Run: `ALTER USER 'root'@'localhost' IDENTIFIED BY 'new_password';`

### "Table 'lost_found.users' doesn't exist"
- Schema not initialized → re-run `mysql -u root -p < sql/init_database.sql`

### GUI doesn't appear
- Headless environment → Swing requires a display
- On Linux: `export DISPLAY=:0` before running

### Tests fail: "Connection refused"
- Integration tests need MySQL running
- Unit tests (algorithm, service logic) can run without DB

---

## Running Tests Only

```bash
# All tests
mvn test

# Specific test class
mvn test -Dtest=MatchingAlgorithmTest

# Skip integration tests (no DB needed)
mvn test -Dtest="MatchingAlgorithmTest,PostServiceTest,AuthServiceTest"
```

---

## Generating Javadoc

```bash
mvn javadoc:javadoc
# Output: target/site/apidocs/index.html
open target/site/apidocs/index.html
```
