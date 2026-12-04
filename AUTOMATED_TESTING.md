# Automated Testing

## Overview

The Manpower Management System includes 40 automated unit tests implemented using JUnit 5 and Mockito. The recruitment tests use `PlacementRepository.countFulfilledVacancies` as implemented in the finalized recruitment logic.

## Prerequisites

- JDK 21
- Apache Maven
- Project source code and Maven dependencies

The unit tests use mocked repositories. MySQL, a running Spring Boot server and database credentials are not required.

## Running the tests

From the project root (the directory containing `pom.xml`), run:

```powershell
mvn clean test
```

To run only the recruitment and attendance test suites:

```powershell
mvn "-Dtest=ApplicationServiceTest,AttendanceServiceTest" test
```

## Test results

| Test suite | Reported tests passed |
| --- | ---: |
| ApplicationServiceTest — recruitment | 27/27 |
| AttendanceServiceTest — attendance and wages | 13/13 |
| **Total** | **40/40** |

Previously reported Maven output:

```text
Tests run: 40, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Test reports are generated in `target/surefire-reports/`. Run the tests again to verify the current source code.

## Fresh database and integration testing

Live database and application tests are separate from the automated unit tests. Use an isolated database to avoid modifying existing application records.

With MySQL running and a database account that has sufficient creation privileges, initialize a new, empty test database using PowerShell:

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/labour_placement_test_db?useSSL=false&createDatabaseIfNotExist=true"
$env:SPRING_SQL_INIT_MODE="always"
$env:SPRING_JPA_HIBERNATE_DDL_AUTO="validate"
mvn spring-boot:run
```

The JDBC driver can create the missing database, while Spring Boot executes `schema.sql` and `data.sql` to initialize tables, constraints and default skills. For administrator provisioning, follow the instructions in `README.md` before launching the application.

After successful initialization, stop the application and disable repeated SQL initialization:

```powershell
$env:SPRING_SQL_INIT_MODE="never"
mvn spring-boot:run
```

Keep the test database URL configured throughout live testing. Do not enable repeated initialization on an existing working database. The normal application configuration uses `ddl-auto=validate` and `spring.sql.init.mode=never`.

## Live verification

The project has undergone fresh database initialization, database integrity verification, recruitment and contract workflow testing, attendance and wage testing, CRUD and security testing, and final regression testing, as reported during development.

The initialized test schema was verified to contain nine tables, nine primary keys, eight UNIQUE constraints, eleven foreign keys and fourteen enforced CHECK constraints. Invalid rate and foreign key rejection were also tested.

The mocked unit tests alone do not establish JPQL correctness, database constraint enforcement, concurrent recruitment safety, locking behavior, CSRF protection, HTTP authorization or browser integration. These require separate live or integration tests. The new automatic database-creation JDBC option should also be verified on a fresh database; the previously reported test results do not independently verify that configuration change.
