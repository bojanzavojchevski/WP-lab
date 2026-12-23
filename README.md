# Team Manager — Lab 4

Based on the existing Lab 3 commit `245a8a7` (complete lab 3).
Java 21, Spring Boot 4.1.2, Maven, Thymeleaf, Spring Security, Spring Data JPA.

## Test accounts

These are intentionally simple **local laboratory credentials**, not production credentials.

| Username           | Password | Role / league                     |
|--------------------|----------|-----------------------------------|
| admin              | admin    | ADMIN                             |
| bojan.zavojchevski | manager1 | MANAGER — Macedonian First League |
| marija.cvetanova   | manager2 | MANAGER — Balkan League           |
| stanko.dzeparoski  | manager3 | MANAGER — European League         |
| user1              | user1    | USER                              |
| user2              | user2    | USER                              |

The third league has no teams in the original Lab 3 seed data. Its manager can create teams.

## Run with PostgreSQL (prod, default)

Open the extracted project folder in IntelliJ as a Maven project, select JDK 21 and use Bundled Maven 3 if Maven import gives errors.

From the project directory (PowerShell):

```powershell
docker compose up -d
.\mvnw.cmd spring-boot:run
```

Or run `LabApplication` in IntelliJ after Docker starts. Open http://localhost:8080/teams.
The project keeps the original Docker configuration: PostgreSQL at localhost:5433, database teams, username postgres, default local password labpassword. Hibernate updates the existing schema; DataHolder backfills missing manager usernames and automatically upgrades the three previous Lab 4 demo manager usernames without deleting data. The existing Docker volume is retained. Do not use `docker compose down -v` unless you intend to delete the database.

## Run with H2 (dev)

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

Or put `--spring.profiles.active=dev` in the IntelliJ run configuration's program arguments.
Login as admin, then open http://localhost:8080/h2/ (JDBC URL `jdbc:h2:mem:teams;DB_CLOSE_ON_EXIT=FALSE`, username `sa`, empty password). H2 data resets when the application restarts.

## Tests

```powershell
.\mvnw.cmd clean test
```

The tests explicitly use the dev profile and a real embedded server. They reset only the in-memory test database, never PostgreSQL. They cover Lab 3 functionality, login and logout, CSRF, role-based permissions, direct URL access, a manager's league restriction, favorite ownership, cleanup on deletion, existing data initialization, and legacy servlets.

## Lab 4 walkthrough

1. Anonymous: open /teams and team details, try /teams/team-form/1 (login required).
2. Login as user1. Add Skopje Eagles to favorites. Try the same again: Team already in favorites. View /favorites and remove it. Check that user2 has separate favorites. Direct edit URL must return 403.
3. Login as bojan.zavojchevski. You land at /my-league. Create a team and edit teams from Macedonian First League. Try an edit form or player form for another league: 403. In the manager form the league is fixed server-side, even if a different ID is posted.
4. Login as user1 and user2 and favorite a team in the manager's league. Login again as its manager to see the fan count and usernames.
5. Login as admin. All team CRUD actions and player assignments are allowed. Delete a favorited team; its favorite records disappear and its players become available. The original league deletion action is also ADMIN-only.
6. View page source of a POST form and search for `_csrf`. Logout sends POST. Legacy servlet routes /servlet/teams, /servlet/players and /servlet/teamDetails and the H2 console are restricted to admin and deliberately exempt from CSRF per the lab.
7. In prod, restart the application to confirm team/player/favorite data persists.

## Code organization

- `config/WebSecurityConfig.java`: in-memory users, roles, security filter chain, CSRF, login/logout.
- `model/League.java`: manager username with a unique column.
- `model/FavoriteTeam.java`: favorite links with a database uniqueness constraint.
- `service/impl/TeamServiceImpl.java`: ownership check and transactional deletion of favorites and player associations.
- `service/impl/FavoriteTeamServiceImpl.java`: current-user favorites, duplicate detection and removal ownership.
- `web/controller`: server-side access checks, manager-specific league resolution, favorites and league dashboards.
- `templates`: role-aware Thymeleaf headers and pages. Legacy servlet templates are separate because the original servlets use a plain Thymeleaf Context rather than Spring MVC.

## Verification of the original Lab 4 delivery

- Original Lab 4 Maven clean test with JDK 21: 15 tests passed, 0 failures, 0 errors.
- Original Lab 4 Maven package: successful.
- Original Lab 4 PostgreSQL 17.12 smoke test with the prod profile (temporary local PostgreSQL, not Docker): login, manager permissions, favorite and player assignment, restart persistence, team deletion, favorite cleanup and player release verified.
- Manager usernames now use the requested names; the updated tests include a regression test for upgrading the old seeded names. The renamed revision has not been independently rerun in this environment.
- The ZIP contains source and Maven wrapper only (no .git, database files or target directory). To commit after review, copy its contents over a clean local clone of your repository; do not replace the clone's .git directory.
- The GitHub source commit contained league filtering, not the later name/city specification changes. Those uncommitted changes are not assumed or introduced here.
