# Automated unit tests

Apply Final Fix 01 first: tests use PlacementRepository.countFulfilledVacancies.
Run `mvn "-Dtest=ApplicationServiceTest,AttendanceServiceTest" test` from the project root with JDK 21.
27 recruitment tests and 13 attendance tests use mocked repositories; no MySQL or server is required.
Expected: 40 tests, zero failures/errors/skips. This is not an observed execution result.
Reports: target/surefire-reports/.
These tests do not prove JPQL correctness, database constraints, locking, CSRF, HTTP authorization or browser integration. Test those separately on an isolated database.
