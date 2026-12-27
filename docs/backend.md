# Backend Guide: Spring Boot API

A JSON-only REST API built on Spring Boot 4.2 and Java 25. JPA and an H2 file database are configured, but nothing is stored yet: the first tables arrive in Phase 2. This guide covers the layout, the entry points, and how each piece is wired to its framework.

## 1. General structure

```
online-game/
├── pom.xml                              Maven build and dependencies
├── data/                                H2 database files (created at first run)
└── src/main/
    ├── java/com/brian/onlinegame/
    │   ├── OnlineGameApplication.java       Entry point
    │   ├── core/                            Game rules and types, plain Java
    │   ├── config/GameConfig.java           Registers the rules as Spring beans
    │   ├── config/SecurityConfig.java       Login rules and password hashing
    │   ├── security/                        Login, its throttle, the logged-in user and the 401 response
    │   ├── controller/                      REST endpoints
    │   ├── service/                         Business logic
    │   ├── validation/                      Custom validation annotations
    │   ├── model/                           Request and response DTOs
    │   └── exception/                       Maps exceptions to error responses
    └── resources/
        └── application.properties       Datasource, JPA, error settings
```

Today a controller calls the game core directly. From Phase 2, features that store data are planned to use **Controller → Service → Repository → Database**: controllers stay about HTTP, services hold business logic, and repositories stay about persistence.

## 2. Entry points

### Application entry: `OnlineGameApplication`

`main()` calls `SpringApplication.run(...)`. The `@SpringBootApplication` annotation on the class combines three things:

- **`@ComponentScan`** scans `com.brian.onlinegame` and all sub-packages, so controllers and configuration classes are picked up automatically. Anything placed outside this package tree will not be found.
- **`@EnableAutoConfiguration`** inspects the classpath and configures beans for you. Because `spring-boot-starter-webmvc` is present you get an embedded Tomcat and `DispatcherServlet`. Because `spring-boot-starter-data-jpa` and `h2` are present you get a `DataSource`, Hibernate, and a transaction manager.
- **`@Configuration`** lets the class itself define beans if you need to.

### HTTP entry: `LocalGameController`

A two-player game on one screen. Nothing is stored, so the client sends the whole state with each move.

| Method | Path | Behavior |
| --- | --- | --- |
| GET | `/api/local/new` | Returns an empty board |
| POST | `/api/local/move` | Applies a move and returns the new state and outcome. An illegal move returns 422 with a `reason` code. |
| POST | `/api/auth/register` | Creates an account and returns 201 with its id and username. A taken name returns 409. |
| POST | `/api/auth/login` | Logs in and returns the id and username. The session cookie keeps later requests logged in. |
| GET | `/api/auth/me` | Returns the current user, or 401 when nobody is logged in |
| POST | `/api/auth/logout` | Ends the session on the server and returns 204, even when nobody is logged in |

The rules come from `GameConfig`, which registers `TicTacToeRules` as a bean so `core/` needs no Spring annotations.

## 3. How the pieces connect to the frameworks

### Request flow

```
HTTP request
  → embedded Tomcat
  → DispatcherServlet (Spring MVC)
  → Jackson deserializes the JSON body into LocalMoveRequest
  → Bean Validation runs because of @Valid
  → LocalGameController (matched by @RequestMapping)
  → TicTacToeRules.apply()  (plain Java)
  → LocalGameResponse
  → Jackson serializes the result back to JSON
```

### Spring MVC (`spring-boot-starter-webmvc`)

- `@RestController` marks the class as a controller whose return values are written straight to the response body, not resolved as view names.
- `@RequestMapping("/api/local")` sets the base path, with `@GetMapping` and `@PostMapping` for the methods.
- `@RequestBody` tells MVC to deserialize the JSON body into a `LocalMoveRequest` using Jackson.

### Bean Validation (`spring-boot-starter-validation`)

- Constraints live on the request DTO, `LocalMoveRequest`: `@NotNull` on every field, and `@Size` so the board has exactly 9 squares. They only reject requests that cannot be turned into a state. Illegal moves are left to the rules.
- `@Valid` on the controller parameter triggers them. A failure throws `MethodArgumentNotValidException`, which `GlobalExceptionHandler` turns into a 400 with an `errors` array of `{ field, message }`. The frontend shows the first one.

### Error responses (`exception/`)

`GlobalExceptionHandler` is a `@RestControllerAdvice` that returns every error as an RFC 9457 problem (`application/problem+json`, with `status`, `title`, `detail`):

| Cause | Status |
| --- | --- |
| `MoveRejectedException` (the rules do not allow the move; adds a `reason` code) | 422 |
| `UsernameTakenException` | 409 |
| Validation failure (adds an `errors` array) | 400 |
| Wrong password or unknown username (the same response for both) | 401 |
| Too many login attempts (adds a `Retry-After` header) | 429 |
| Not logged in (written by `ProblemDetailEntryPoint`, because the security filters run before Spring MVC) | 401 |
| Malformed JSON, wrong HTTP method, unknown route | 400 / 405 / 404 (handled by the `ResponseEntityExceptionHandler` base class) |
| Anything else | 500 with a generic message. The real exception is logged, never sent to the client. |

To map a new exception, add an `@ExceptionHandler` method that returns a `ProblemDetail`.

### Spring Data JPA and Hibernate (`spring-boot-starter-data-jpa`)

- There are no entities or repositories yet. The dependency and settings are kept for Phase 2.
- `spring.jpa.hibernate.ddl-auto=validate` makes Hibernate check that the entities match the tables, and fail at startup if they do not. It never changes the schema. Flyway does that.
- `spring.jpa.open-in-view=false` keeps the Hibernate session from staying open during view rendering. It is the safer default for an API.

### Schema migrations (`spring-boot-starter-flyway`)

- Flyway runs at startup, before Hibernate checks the schema. It applies any new file in `src/main/resources/db/migration/`, in version order, and records it in the `flyway_schema_history` table. There are no migrations yet.
- Never edit a migration that has run on a database you want to keep. Flyway stores a checksum and refuses to start if the file changes. Add a new version instead.
- Flyway warns that this H2 version is newer than the ones it has been verified with. It works so far, and the warning can be ignored for local development.

### Database (H2)

- `spring.datasource.url=jdbc:h2:file:./data/onlinegame;AUTO_SERVER=TRUE` stores data in a file relative to the working directory, so it survives restarts. `AUTO_SERVER` lets a separate SQL client and the app connect at the same time.
- To use Postgres, swap the `h2` dependency in `pom.xml` for `org.postgresql:postgresql` and update the three `spring.datasource.*` properties. Flyway also needs its Postgres module, `org.flywaydb:flyway-database-postgresql`.

### Build and dev tooling

- `spring-boot-starter-parent` supplies dependency versions, so most dependencies in `pom.xml` have no version tag.
- `spring-boot-devtools` restarts the app on classpath changes when you run from an IDE.
- `mvn spring-boot:run` or the green arrow on `OnlineGameApplication` in IntelliJ both start the server on port 8080.

## 4. Common changes

| Task | Where to change |
| --- | --- |
| Add or rename a field | The DTO in `model/`, then `frontend/src/types/localGameTypes.ts` |
| Another endpoint | Add a method to a controller |
| Game rules | `core/tictactoe/`, with no Spring imports |
| New error case | Throw a specific exception and map it in `GlobalExceptionHandler` |
| Different database | `pom.xml` dependency plus `application.properties` |

## 5. Talking points and tradeoffs

- **DTOs at the edge.** The JSON shapes in `model/` are separate from the types in `core/`, so the API and the rules can change independently. The cost is some mapping code.
- **Stateless endpoint.** The server has to trust the board the client sends. That is fine for a game on one screen, and it is why online games will keep their state on the server.
- **Constructor injection.** The controller takes the rules through its constructor, so its dependencies are explicit and a test can choose what to pass in.
- **Testing.** Plain JUnit for the rules, `@WebMvcTest` with `MockMvc` for controller and validation behavior, and `GlobalExceptionHandlerTest` for error handling every endpoint shares.
- **Security.** `SecurityConfig` requires a login for every path except the local game, register and login. `SessionLogin` stores a login in the HTTP session, which is in memory, so a restart logs everyone out. Logout is handled by Spring Security's own filter, not a controller. CSRF protection is off until Phase 3, so only run the app locally.
- **CORS.** Not configured. In dev the Vite proxy avoids CORS. For a deployed split frontend you would add CORS configuration or serve the built frontend from Spring's `static` folder.
- **Passwords in logs.** Devtools turns on `spring.mvc.log-resolved-exception`, and that log line includes the rejected value of a failed validation, such as a password. `application.properties` turns it off.
- **Session cookie.** `application.properties` sets `HttpOnly` and `SameSite=Lax`. `Secure` is off for local HTTP. Turn it on wherever the app runs on HTTPS by setting `SERVER_SERVLET_SESSION_COOKIE_SECURE=true`.
- **Login throttle.** `LoginThrottle` allows 5 attempts per username and IP address in 5 minutes (the `app.login-throttle` settings). Every attempt counts before the password is checked, and a successful login clears the count. Counts are in memory, so a restart clears them and several servers would not share them. Behind a proxy, every request seems to come from the proxy's address, which makes this a limit per username. That is already so behind Vite's dev proxy, and has to be solved before deploying behind one (Phase 9).
