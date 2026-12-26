# Kino

A small cinema app built with Spring Boot 4, Spring Data JPA and an in-memory H2 database.

The project has two parts, built one after the other:

| Part | What it is | Where to read |
|---|---|---|
| **Midterm** | Server-rendered website (Thymeleaf): movies, screenings, bookings, poster upload, Docker | [Part 1: Midterm](#part-1-midterm) |
| **Assignment 1** | Secured JSON REST API on top of the midterm: `@RestController`s, Spring Security, global JSON error handling, Swagger | [Part 2: Assignment 1](#part-2-assignment-1) |

## Run it

Needs Java 17 or newer. From the project folder:

```
./mvnw spring-boot:run          # Windows PowerShell: .\mvnw.cmd spring-boot:run
```

Then open the website at <http://localhost:8080> and Swagger UI at <http://localhost:8080/swagger-ui.html>.

Run the tests with `./mvnw test` (22 tests: 6 from the midterm, 16 for assignment 1).

**Sample data.** On every start the app loads 22 real films (title, description, year, duration, poster)
from the free [Studio Ghibli API](https://ghibliapi.vercel.app), with two future screenings each.
If the API cannot be reached it falls back to 10 built-in sample movies. The database is in memory,
so everything you add is gone after a restart.

### Run it with Docker (data is kept)

Needs Docker with Compose. From the project folder:

```
docker compose up --build
```

Then open <http://localhost:8080>. In Docker the app keeps its data in files on two volumes,
`kino-data` (the H2 database) and `kino-uploads` (uploaded posters), so movies, screenings,
bookings, users and posters stay after a restart.

- `docker compose down` stops the app and keeps the data; `docker compose up` brings it back.
- `docker compose down -v` stops the app and deletes the data, so the next start loads the sample data again.
- Sample data is only loaded when the database is empty. If the first start had no internet, the 10 built-in
  movies are stored; run `docker compose down -v` to load the real films.
- Only one container can use the database at a time.
- Running with `./mvnw spring-boot:run` (above) is unchanged and still starts with an empty in-memory database.
- The container's clock is UTC, so "start time must be in the future" is checked against UTC.
  Add `TZ: <your time zone>` under `environment:` in `docker-compose.yml` if that matters to you.
- The H2 console is switched off in Docker (assignment 1, see below).
- In Docker the app runs with the `prod` profile (INFO logs, no SQL). The log files `kino.log` and `kino-error.log`
  are on a third volume, `kino-logs`. Read them with `docker compose exec kino tail -f /app/logs/kino.log`.
  `docker compose down -v` deletes them with the rest of the data.

---

# Part 1: Midterm

The website. Everything here existed before assignment 1.

## Midterm requirements and where they are done

Topic: free choice (a cinema). Database: H2. Submission: GitHub repository.

| Requirement | Done in |
|---|---|
| **Layered packages** `controller`, `service`, `repository`, `entity` | the four packages under `com.kinoapp.kino` (plus `dto` and `config`) |
| **Stereotype annotations** on every class | `@Controller`, `@Service`, `@Repository`, `@Configuration`, `@Entity` |
| **Constructor injection only**, no field `@Autowired` | every controller, service and config class takes its dependencies in the constructor |
| **At least 3 entities** | `Movie`, `Genre`, `Screening`, `Booking` |
| **Two kinds of relationships** | `@ManyToMany` Movie ↔ Genre; `@OneToMany` / `@ManyToOne` Movie → Screening → Booking |
| **Repositories extend `JpaRepository`** | `MovieRepository`, `GenreRepository`, `ScreeningRepository`, `BookingRepository` |
| **2+ method-name queries** | `findByTitleContainingIgnoreCase`, `findByGenres_NameAndTitleContainingIgnoreCase`, `existsByHallAndStartTime`, `findByCustomerEmailIgnoreCase`, `existsByScreening_Movie_Id` |
| **2+ `@Query` queries** | `ScreeningRepository.findUpcomingByMovie`, `ScreeningRepository.findByIdForUpdate`, `BookingRepository.countBookedSeats` |
| **`@Transactional`** on methods that change data | `MovieService`, `ScreeningService` and `BookingService` create / update / delete / book / cancel |
| **`@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`** | `MovieController`, `ScreeningController`, `BookingController` |
| **`@PathVariable`** | `/movies/{id}`, `/bookings/{id}`, `/screenings/{id}/book` |
| **`@RequestParam`** | movie search and filter (`title`, `genre`, `page`, `sort`, `dir`), bookings lookup (`email`) |
| **`@ModelAttribute`** | `MovieForm`, `ScreeningForm`, `BookingForm` bound from the HTML forms |
| **JSR-303 validation** and `@Valid` | annotations (`@NotBlank`, `@Size`, `@Min`, `@Max`, `@Email`, `@Future`, ...) on the form objects in `dto/`; `@Valid` in the controllers |
| **File upload** with `MultipartFile`, stored on disk, name in the database | movie poster: `MovieForm.poster` → `FileStorageService` saves to `uploads/` → name stored in `Movie.posterPath`; the form uses `enctype="multipart/form-data"` |
| **Pagination and sorting** with `Pageable` and `Sort` | `GET /movies` (`MovieController.list`, `MovieService.search`): 8 per page, sort by title, release date or duration |

## What you can do

- Browse movies with search, genre filter, sorting (title, release date, duration) and pagination (8 per page).
- Add and edit a movie, including a poster image upload (jpg, png or webp, up to 5 MB).
- Add a screening to a movie (hall, start time, seats, price).
- Book seats for a screening. The seats left are shown, and a booking is rejected when there are not enough.
- Look up your bookings by email and cancel them (cancelling needs the same email).
- Delete a movie (blocked while it has bookings).

## Pages and endpoints

| Method | Path | What it does |
|---|---|---|
| GET | `/movies` | list; params `title`, `genre`, `page`, `sort`, `dir` |
| GET | `/movies/{id}` | movie page with upcoming screenings and seats left |
| GET, POST | `/movies/new`, `/movies` | add a movie (multipart form with poster) |
| GET, PUT | `/movies/{id}/edit`, `/movies/{id}` | edit a movie |
| DELETE | `/movies/{id}` | delete a movie |
| GET, POST | `/movies/{movieId}/screenings/new`, `/screenings` | add a screening |
| GET, POST | `/screenings/{id}/book` | booking form and booking |
| GET | `/bookings?email=` | bookings for an email |
| DELETE | `/bookings/{id}` | cancel a booking (param `email`) |

HTML forms only send GET and POST, so `PUT` and `DELETE` are sent as `POST ...?_method=put|delete`
and turned into the real method by Spring (`spring.mvc.hiddenmethod.filter.enabled=true`).
Errors on these pages show an HTML error page (`GlobalExceptionHandler`).

## How the midterm is built

```
com.kinoapp.kino
  entity/      Movie, Genre, Screening, Booking
  repository/  Spring Data JPA repositories
  service/     business rules, @Transactional, file storage, Ghibli API client
  controller/  MovieController, ScreeningController, BookingController, GlobalExceptionHandler
  dto/         form objects with validation (MovieForm, ScreeningForm, BookingForm)
  config/      WebConfig (serves uploaded posters), DataSeeder
```

**Data model**

- `Movie` ↔ `Genre`: many-to-many (join table `movie_genres`).
- `Movie` → `Screening`: one-to-many (each screening has a many-to-one to its movie).
- `Screening` → `Booking`: one-to-many (each booking has a many-to-one to its screening).

**Queries**

- Method-name queries: `findByTitleContainingIgnoreCase`, `findByGenres_NameAndTitleContainingIgnoreCase`,
  `existsByScreening_Movie_Id`, `findByCustomerEmailIgnoreCase`, `existsByHallAndStartTime`.
- `@Query`: upcoming screenings of a movie, seats already booked for a screening, and a row-locking
  lookup of a screening used while booking.

**Rules worth knowing**

- Layers use constructor injection only (no `@Autowired` on fields).
- Services that change data are `@Transactional`.
- Booking locks the screening row (`PESSIMISTIC_WRITE`) so two people cannot take the last seat.
- Uploaded posters are saved under a random name in `uploads/` (setting `app.upload-dir`); the
  file name is stored in `Movie.posterPath`. Seeded movies store the poster's web address instead.
- Validation uses JSR-303 annotations on the form objects, with `@Valid` in the controllers.
- Sorting only accepts a fixed list of fields, so `?sort=anything` falls back to the title.

**Midterm tests:** `BookingServiceTest` and `ScreeningServiceTest` (seat limits, past screenings, cancel needs
the right email, no double-booked hall, no deleting a movie that has bookings) and `KinoApplicationTests`.

## Known limits (midterm)

- "My bookings" trusts the email that is typed in, and anyone can book and cancel without a login.
- Two screenings in the same hall are only rejected when they start at exactly the same time;
  overlapping run times are not checked.
- Posters and the Archivo font load from the internet.
- The Ghibli API has no genres, so genres are assigned by title in `DataSeeder`.

---

# Part 2: Assignment 1

Goal: turn the midterm app into a secure, documented RESTful web service with Spring Security,
centralized exception handling and Swagger. The website from Part 1 is kept; the API is added next to it under `/api`.

## Requirements and where they are done

| Requirement | Done in |
|---|---|
| **1. REST API.** `@RestController`, JSON only, CRUD (GET, POST, PUT, DELETE) | `MovieApiController`, `ScreeningApiController`, `BookingApiController` in `controller/` |
| **2. `SecurityConfig`**, protected endpoints, public endpoints and Swagger open | `config/SecurityConfig.java` (access rules below) |
| HTTP Basic with `Customizer.withDefaults()` | `httpBasic(Customizer.withDefaults())` |
| Logout with `Customizer.withDefaults()` | `logout(Customizer.withDefaults())` |
| CSRF disabled | `csrf(csrf -> csrf.disable())` |
| **`UserDetailsService` backed by the database** | `DbUserDetailsService`, `AppUser` entity (table `app_user`), `AppUserRepository` |
| **`BCryptPasswordEncoder`** | `PasswordEncoder` bean in `SecurityConfig`; users are seeded with hashed passwords in `DataSeeder` |
| **3. Global exception handling** with `@RestControllerAdvice`, structured JSON | `controller/ApiExceptionHandler.java`, body class `dto/ErrorResponse.java` |
| **4. Swagger (OpenAPI)**, UI generated automatically, protected endpoints testable | springdoc in `pom.xml`, `config/OpenApiConfig.java` (Authorize button), `@Tag` / `@Operation` on every controller method |
| Tests | `ApiSecurityTest` (16 tests) |

## Using the API

Swagger UI: <http://localhost:8080/swagger-ui.html> (raw spec: `/v3/api-docs`).
Click **Authorize**, enter a username and password, then try the protected endpoints.

**Logins** (stored in the `app_user` table as BCrypt hashes, created on the first start):

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | ADMIN |
| `user` | `user123` | USER |

These are demo accounts. Set other passwords with the environment variables `APP_ADMIN_PASSWORD` and
`APP_USER_PASSWORD` (Docker: `KINO_ADMIN_PASSWORD`, `KINO_USER_PASSWORD`), or the properties
`app.admin-password` / `app.user-password`. They only apply while the user table is empty, so with
Docker's saved data run `docker compose down -v` first.
Roles are stored but not enforced yet, except for the H2 console: any logged-in user can use every protected endpoint.

### Endpoints

| Method | Path | Auth | What it does |
|---|---|---|---|
| GET | `/api/movies` | no | list; params `title`, `genre` |
| GET | `/api/movies/{id}` | no | one movie |
| POST | `/api/movies` | yes | create (201) |
| PUT | `/api/movies/{id}` | yes | update |
| DELETE | `/api/movies/{id}` | yes | delete (204); 409 if it has bookings |
| GET | `/api/screenings`, `/api/screenings/{id}` | no | list / one screening |
| POST | `/api/screenings` | yes | create (201); 409 if the hall is taken at that time |
| PUT | `/api/screenings/{id}` | yes | update |
| DELETE | `/api/screenings/{id}` | yes | delete (204); 409 if it has bookings |
| GET | `/api/bookings`, `/api/bookings/{id}` | yes | list / one booking |
| POST | `/api/bookings` | yes | book seats (201); 409 if not enough seats |
| DELETE | `/api/bookings/{id}` | yes | cancel (204) |

Requests and responses are JSON only. Responses use DTOs (`MovieResponse`, `ScreeningResponse`,
`BookingResponse`) instead of entities, because the entities point at each other and would loop forever in JSON.

```
curl http://localhost:8080/api/movies
curl -u admin:admin123 -X POST http://localhost:8080/api/movies \
  -H "Content-Type: application/json" \
  -d '{"title":"Test","description":"d","durationMinutes":100,"releaseDate":"2024-01-02","genreIds":[1]}'
```

### Access rules

- `GET /api/movies/**` and `GET /api/screenings/**` are public.
- Every other `/api/**` call needs HTTP Basic credentials: POST, PUT and DELETE on movies and screenings,
  and everything under `/api/bookings` (bookings contain customer emails).
- Swagger UI and `/v3/api-docs` need no login.
- The H2 console (`/h2-console`) needs the `ADMIN` login and is switched off in Docker.
- On the website, browsing, booking and cancelling stay public. Adding, editing and deleting movies, adding
  screenings and the forms for those now need a login (the browser shows a Basic login popup).
  Without this the API protection could be skipped by using the website's forms.
- CSRF is disabled because this is a stateless JSON API. Login is HTTP Basic, so use HTTPS on a real network.

### Error handling

`ApiExceptionHandler` (`@RestControllerAdvice`, only for the `@RestController`s) turns exceptions into JSON:

```json
{
  "timestamp": "2026-12-15T16:24:12.75",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/movies",
  "fieldErrors": { "title": "Title is required" }
}
```

| Status | When |
|---|---|
| 400 | validation errors (with `fieldErrors`), malformed JSON, invalid id such as `/api/movies/abc` |
| 401 | missing or wrong credentials |
| 404 | movie, screening or booking id does not exist |
| 409 | business rule broken (no seats left, hall already used, delete blocked by bookings) or data conflict |
| 415 / 405 | wrong Content-Type or HTTP method (Spring's own answer) |
| 500 | anything unexpected (Spring Boot's JSON error) |

### Tests

`ApiSecurityTest` runs the real security chain against the real user table: public reads, 401 for missing or
wrong credentials, bookings need a login, website writes need a login, H2 console is admin only, passwords are BCrypt,
a full movie create/read/update/delete round trip, unknown genre ids (400), screening update and delete rules (409),
and the JSON errors (404, 400 with field errors, malformed JSON, 415, 409).

## What assignment 1 added or changed in the midterm code

New files:

- `controller/MovieApiController`, `ScreeningApiController`, `BookingApiController`, `ApiExceptionHandler`
- `dto/MovieResponse`, `ScreeningResponse`, `BookingResponse`, `ErrorResponse`
- `entity/AppUser`, `repository/AppUserRepository`
- `config/SecurityConfig`, `DbUserDetailsService`, `OpenApiConfig`
- `src/test/.../ApiSecurityTest`

Changed midterm files:

- `pom.xml`: added Spring Security, springdoc (Swagger) and the security test dependency.
- `MovieForm`: the poster field is hidden from JSON, so the same form class serves the website and the API.
- `ScreeningService`: added list, update and delete (the midterm only had create and get); the hall check and field copying are shared.
- `BookingService`: added get, list and delete for the API.
- `DataSeeder`: also creates the two login users (passwords from properties).
- `application.properties`: the two seed passwords.
- `docker-compose.yml`: turns the H2 console off and passes the seed passwords.

Nothing else in the midterm code was touched, and all midterm tests still pass.

## Known limits (assignment 1)

- Roles are stored but not enforced (any logged-in user may delete). There is no registration endpoint.
- The demo passwords default to `admin123` / `user123`.
- The API movie list returns at most 1000 movies and has no paging parameters. The screening and booking lists are not paged.
- Lowering a screening's seat count below the seats already booked is not blocked.
- The 401 error body comes from Spring Boot and has a slightly different shape from the other errors.
