# Manpower Management System

A university database mini-project for connecting skilled workers with companies offering short-term contract work. The application manages recruitment, contract placements, attendance and earned wages through a single web interface.

## Features

| Role | Capabilities |
| --- | --- |
| Worker | Register, manage profile and skills, set availability, browse jobs, apply or withdraw, accept or decline invitations, view contracts and earnings. |
| Company | Register, manage company profile, create and manage jobs, review applications, invite eligible workers, manage contracts, record attendance and view earned wages. |
| Administrator | Manage the skills catalogue and monitor workers, companies, jobs, contracts and attendance. |

Recruitment supports both worker-initiated applications and company-initiated invitations. An accepted application or invitation creates a placement, subject to skill, availability, ownership and capacity checks. Earned wages are based on attendance: present = full daily rate, half day = half rate, absent = zero. Estimated full-period wages are not actual payments.

## Technology stack

- Java 21, Spring Boot 3.3.3, Spring Web, Spring Security, Spring Data JPA and Bean Validation
- MySQL, MySQL Connector/J; WAMP and phpMyAdmin for local database management
- HTML, CSS and vanilla JavaScript; served directly by Spring Boot
- Maven, JUnit 5 and Mockito

## Architecture

```text
Browser (HTML / CSS / JavaScript)
             | HTTP, same-origin REST API
Spring Security (sessions, roles, CSRF)
             |
Controllers -> Services -> JPA repositories -> MySQL
```

The service layer implements recruitment and contract business rules. Passwords are hashed with BCrypt. Role and record-ownership checks restrict access; frontend validation supplements backend validation. The application is configured for local development, not public production deployment.

## Database design

| Table | Purpose |
| --- | --- |
| `users` | Authentication and roles |
| `client_organizations` | Company profiles |
| `skills` | Skill catalogue and standard rates |
| `labourers` | Worker profiles and availability |
| `labourer_skills` | Worker-to-skill many-to-many relationship |
| `requisitions` | Job postings and worker requirements |
| `applications` | Worker applications and company invitations |
| `placements` | Contract assignments and agreed terms |
| `attendance_logs` | Daily attendance per placement |

The relational design uses primary keys, foreign keys, unique constraints and a junction table. Contract dates and rates are retained as agreed historical terms. The updated schema includes domain checks for fresh installations; existing databases may need a separate migration. `database/schema-audit.sql` provides a read-only audit of existing records.

### Database normalization

The database is designed to follow Third Normal Form (3NF).

- **First Normal Form (1NF):** Attributes contain atomic values, and repeating groups are avoided.
- **Second Normal Form (2NF):** Non-key attributes depend on the complete primary key. The labourer_skills junction table uses a composite primary key to represent worker-skill associations.
- **Third Normal Form (3NF):** Authentication details, worker profiles, company profiles, skills, recruitment records, contracts and attendance are separated into related tables to minimize redundancy and avoid unnecessary transitive dependencies.

Primary keys, foreign keys, unique constraints and CHECK constraints maintain database integrity. Contract dates and agreed wages are preserved separately to retain historical contract terms.

## Getting started (Windows / PowerShell)

### 1. Prerequisites

Install JDK 21, Maven and MySQL (8.0.16 or later for enforced CHECK constraints). WAMP with phpMyAdmin is one way to run MySQL locally. Check that Java and Maven are on PATH:

```powershell
java -version
mvn -version
```

Clone the repository or extract the project ZIP and open a terminal in the directory containing `pom.xml`.

```powershell
git clone https://github.com/SithuraJayawardana/Manpower_Management_System.git
cd Manpower_Management_System
```

### 2. Configure MySQL

Start MySQL (for example, through WAMP Server). The default connection uses `localhost:3306`, database `labour_placement_db`, username `root` and an empty password for local WAMP compatibility.

The datasource configuration in `src/main/resources/application.properties` should be:

```properties
spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/labour_placement_db?useSSL=false&createDatabaseIfNotExist=true}
spring.datasource.username=${DB_USERNAME:root}
spring.datasource.password=${DB_PASSWORD:}
spring.jpa.hibernate.ddl-auto=validate
spring.sql.init.mode=never
```

The `createDatabaseIfNotExist=true` JDBC option allows MySQL Connector/J to create the database if it is missing, provided the configured database account has the required CREATE privileges. MySQL itself must already be installed and running. See the [MySQL Connector/J connection properties documentation](https://dev.mysql.com/doc/connector-j/en/connector-j-connp-props-connection.html).

For the default local database, remove any previous test database URL override:

```powershell
Remove-Item Env:DB_URL -ErrorAction SilentlyContinue
```

If your MySQL connection differs from the defaults, set the following overrides in the same PowerShell terminal used to launch the application:

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/labour_placement_db?useSSL=false&createDatabaseIfNotExist=true'
$env:DB_USERNAME = 'your_database_username'
$env:DB_PASSWORD = 'your_database_password'
```

Replace placeholders with your own settings. Prefer a dedicated database account with appropriate permissions and a password. Do not commit credentials. The application binds to `127.0.0.1` on port `8080` by default (port overridable with `SERVER_PORT`).

### 3. First run — automatic database initialization and administrator setup

For a fresh installation only (a missing or empty database), enable SQL initialization in PowerShell:

```powershell
$env:SPRING_SQL_INIT_MODE = 'always'
$env:SPRING_JPA_HIBERNATE_DDL_AUTO = 'validate'
```

Public registration is for workers and companies only. To provision the initial administrator, set the following variables before starting the application. Use a unique password of at least 12 characters and at most 72 UTF-8 bytes.

```powershell
$env:LABOUR_ADMIN_USERNAME = 'admin'
$securePassword = Read-Host 'New administrator password' -AsSecureString
$env:LABOUR_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', $securePassword).Password
mvn spring-boot:run
```

On successful first startup:

1. MySQL Connector/J creates `labour_placement_db` if it does not exist.
2. Spring Boot executes `src/main/resources/schema.sql` to create the nine InnoDB tables and their constraints.
3. Spring Boot executes `src/main/resources/data.sql` to seed the initial eight skills.
4. Hibernate validates the entity mappings against the database structure.
5. The administrator bootstrap creates the initial administrator if needed.

No manual database creation or SQL import is required when automatic creation is enabled and the account has sufficient permissions.

The administrator bootstrap does not reset an existing administrator password. The username must contain 3–50 lowercase letters, digits or underscores (the bootstrap normalizes input to lowercase).

For an existing initialized database, leave SQL initialization disabled and do not rerun the seed scripts. If automatic creation is unavailable, create an empty database manually and import `schema.sql` followed by `data.sql`, then start with SQL initialization disabled. Back up existing data before migrations; initialization scripts are not a migration mechanism.

### 4. Subsequent startups

After the first successful startup, stop the application with Ctrl+C and run:

```powershell
$env:SPRING_SQL_INIT_MODE = 'never'
Remove-Item Env:LABOUR_ADMIN_USERNAME -ErrorAction SilentlyContinue
Remove-Item Env:LABOUR_ADMIN_PASSWORD -ErrorAction SilentlyContinue
Remove-Variable securePassword -ErrorAction SilentlyContinue
```

Disabling repeated initialization prevents deleted default skills from being reinserted. The administrator account and all existing records remain in the database.

For normal usage, start the application with:

```powershell
mvn spring-boot:run
```

With the recommended properties above, a new terminal uses `sql.init.mode=never` and `ddl-auto=validate` by default. Reapply any custom database connection overrides when opening a new terminal. The JDBC option creates only the database; the first-run SQL initialization is still required for a new empty database.

### 5. Open the application

Visit [http://localhost:8080/](http://localhost:8080/) in a browser. Use the registration page to create worker and company accounts, or sign in with the administrator account created above. The appropriate dashboard opens according to the user's role.

Do not use Live Server or a separate frontend server. The frontend and API share the Spring Boot origin, session cookies and CSRF protection.

## Suggested demonstration workflow

1. Sign in as administrator and review or create a skill.
2. Register a worker and add the matching skill; set availability to AVAILABLE.
3. Register a company and publish a job with a valid date range, required worker count and daily wage.
4. Apply as the worker, then accept the application as the company. Alternatively, invite another eligible worker and accept the invitation from that worker's account.
5. Review the generated contract and updated worker/job statuses.
6. For a contract that has begun and remains active, record attendance on valid work dates. View the earnings summary in both dashboards.
7. Review the system-wide records as administrator. Complete or terminate a disposable demonstration contract according to the allowed status transitions.

Future-dated contracts cannot record attendance yet. Zero earned wages are expected when there are no paid attendance records.

## Automated tests

Run from the project root using JDK 21:

```powershell
mvn test
```

Or execute just the recruitment and attendance service suites:

```powershell
mvn "-Dtest=ApplicationServiceTest,AttendanceServiceTest" test
```

Latest developer-reported result:

| Suite | Tests passed |
| --- | ---: |
| Recruitment and applications | 27/27 |
| Attendance and wages | 13/13 |
| **Total** | **40/40** |

Failures: 0; errors: 0; skipped: 0. Maven reported `BUILD SUCCESS` in 16.786 seconds. Reports are generated in `target/surefire-reports/`.

These unit tests use mocked repositories and do not require MySQL or a running web server. They do not establish live database constraint enforcement, concurrent recruitment safety, HTTP authorization/CSRF correctness or complete browser integration. The project has undergone automated unit testing, fresh database initialization, database constraint verification, end-to-end functional testing, role-based security testing and final regression testing. The automated test suite contains 40 tests covering recruitment, attendance and wage calculation.

The fresh MySQL database contains nine relational tables, nine primary keys, eight unique constraints, eleven foreign keys and fourteen enforced CHECK constraints. Database-level domain integrity and referential integrity have also been tested.

## Project structure

```text
Manpower_Management_System/
├── pom.xml
├── README.md
├── resources.txt
├── AUTOMATED_TESTING.md
├── database/
│   └── schema-audit.sql
└── src/
    ├── main/
    │   ├── java/com/labour/placement/
    │   │   ├── config/
    │   │   ├── controller/
    │   │   ├── dto/
    │   │   ├── model/
    │   │   ├── repository/
    │   │   ├── service/
    │   │   └── LabourPlacementApplication.java
    │   └── resources/
    │       ├── application.properties
    │       ├── schema.sql
    │       ├── data.sql
    │       └── static/
    │           ├── index.html
    │           ├── register.html
    │           ├── dashboard.html
    │           └── assets/
    │               ├── app.css
    │               ├── api.js
    │               ├── auth.js
    │               └── dashboard.js
    └── test/java/com/labour/placement/service/
        ├── ApplicationServiceTest.java
        └── AttendanceServiceTest.java
```

## Troubleshooting

- **Database connection failure:** check MySQL is running, database name, port and credentials.
- **Port 8080 in use:** stop the other server or set `SERVER_PORT` to an unused port and open the corresponding URL.
- **Missing database or tables:** check the JDBC URL includes `createDatabaseIfNotExist=true`, the database account has creation privileges, and SQL initialization was enabled for the first run only.
- **No skills on a new database:** verify that `data.sql` executed successfully during initial setup. Do not re-seed an existing working database merely because skills were intentionally deleted.
- **Administrator cannot log in:** confirm the bootstrap variables were set in the launching terminal and the account was created. Setting a new bootstrap password does not reset an existing account.
- **Stale frontend:** reload with Ctrl+F5 after updating static files.
- **Test JVM compatibility problems:** check `mvn -version` and use JDK 21.

## Scope and limitations

This is an academic, localhost-oriented application. Wage summaries are estimates of earned amounts, not payment processing; overtime settlement and production deployment hardening are outside the implemented scope. Keep database backups, credentials, build output and personal data out of the public repository.
