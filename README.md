# GreenCharge Backend

GreenCharge is a web application for electric vehicle users that shows how clean the UK's electricity mix is in the coming days, identifies the best time to charge a vehicle, and lets users reserve chargers and manage their reservations.

- **Frontend:** [green-charge-frontend](https://github.com/AlbertPec/green-charge-frontend)
- **Database:** PostgreSQL
- **Java:** 21

## Available functionalities

### Required

- **Energy mix:** average share of each source and clean-energy percentage for today, tomorrow, and the day after tomorrow (biomass, nuclear, hydro, wind, and solar count as clean).
- **Optimal charging window:** cleanest window for a 1-6 hour charge in the next 48 hours, returned with start, end, and average clean-energy percentage.
- **Chargers:** list of chargers seeded in the database.
- **Reservations:** create, list, and cancel reservations of 1-6 whole hours for a chosen charger. Past start times and overlapping bookings of the same charger are rejected.
- **Charger schedule:** occupied slots of a charger for a given time range, with the user's own reservations marked.

### Additional

- **48-hour forecast:** half-hourly clean-energy percentages for the next 48 hours.

## Architecture and implementation decisions

### Modular monolith instead of microservices

The application is a single Spring Boot deployment, divided by domain into `charger`, `energy`, and `common` packages. This is sufficient for the scope of the project: all endpoints share the same process and PostgreSQL database, so separate services would add deployment and operational complexity without a clear benefit. Domain packages keep the boundaries visible and allow future modules or services to be extracted.

### Flyway and database constraints

Flyway owns schema changes and seed data. The migration in [V1__create_schema.sql](src/main/resources/db/migration/V1__create_schema.sql) creates PostgreSQL tables, checks for reservation duration and status, and enables `btree_gist` for an exclusion constraint that prevents active reservations for the same charger from overlapping.

Using the database constraint is especially important for concurrent requests. Application-level checks in [ReservationService.java](src/main/java/io/github/albertpec/greencharge/charger/ReservationService.java) provide a fast, readable conflict response, but they are not an atomic guarantee. PostgreSQL performs the final race-safe overlap check during insert, and the service translates the constraint violation back to the same `409 RESERVATION_OVERLAP` result used for a normal conflict.

### Reservation grid and backend validation

Reservation starts must fall on a 30-minute boundary and durations must be 1-6 whole hours. The 30-minute grid matches the half-hour intervals returned by the Carbon Intensity API and gives the frontend a predictable, usable set of slots. It also ensures that one-hour charging blocks and longer blocks cannot leave arbitrary unusable gaps.

These rules are enforced by [ReservationRules.java](src/main/java/io/github/albertpec/greencharge/charger/domain/ReservationRules.java) on the backend, rather than being trusted to the frontend. The frontend controls only convenience and presentation. The database adds an additional duration constraint, and the service rejects starts earlier than the application clock.

### External API resilience

The [HTTP client](src/main/java/io/github/albertpec/greencharge/energy/client/HttpCarbonIntensityClient.java) translates unavailable or empty Carbon Intensity responses into a domain-level `EXTERNAL_SERVICE_ERROR` instead of exposing `RestClient` or HTTP implementation details. Where a day contains no returned intervals, [EnergyMixCalculator.java](src/main/java/io/github/albertpec/greencharge/energy/domain/EnergyMixCalculator.java) does not fabricate data: fuel averages are empty and the average clean-energy share is `0.0`. Other available intervals remain usable in the corresponding calculations.

### Anonymous identity and reservation data

The application deliberately does not implement authentication in this recruitment version. The frontend generates a UUID and sends it in `X-User-Id`; [UserRepository.java](src/main/java/io/github/albertpec/greencharge/charger/persistence/UserRepository.java) creates a corresponding database user only when needed. This satisfies ownership and persistent reservation requirements while keeping the API independent of a specific login provider. The UUID relationship is isolated enough that authentication or OAuth2 can be added later without storing passwords or rewriting reservation rules.

### Cancellation as a state transition

Reservations are retained in PostgreSQL and change from `ACTIVE` to `CANCELLED` rather than being deleted. This preserves history, keeps `DELETE` idempotent for already cancelled reservations, and allows future reporting or customer-support workflows. [Reservation.java](src/main/java/io/github/albertpec/greencharge/charger/persistence/Reservation.java) owns the state transition, while the exclusion constraint ignores cancelled reservations so their slots become available again.

### Consistent UTC clock

The application injects a UTC [Clock](src/main/java/io/github/albertpec/greencharge/common/config/ClockConfig.java) instead of scattered direct calls to `LocalDateTime.now()`. It is used for validation, reservation timestamps, forecast periods, API error timestamps, and tests. This avoids mixed timezone behavior and makes time-dependent behavior deterministic to test.


## Getting started

### Prerequisites

- **JDK 21**
- **PostgreSQL 14+** with the `btree_gist` extension (used by the reservation overlap constraint). The extension ships with standard PostgreSQL distributions. The database can be:
  - a local instance, e.g. started with Docker, or
  - a cloud-hosted instance (the deployed version uses a managed PostgreSQL, e.g. Neon).
- **Docker** (optional for running a local PostgreSQL instance or building the backend image). Testcontainers dependencies are configured, but no active Testcontainers test class is currently present in `src/test`.

Gradle is provided through the wrapper (`gradlew`), so no separate installation is needed. Flyway applies the schema and seeds the chargers automatically on startup.

### 1. Prepare a database

**Local (Docker):**

```bash
docker run -d --name greencharge-db -p 5432:5432 \
  -e POSTGRES_DB=greencharge \
  -e POSTGRES_USER=greencharge_app \
  -e POSTGRES_PASSWORD=your_password \
  postgres:16
```

**Cloud (e.g. Neon, Supabase):** create a project and a database, then copy the host, database name, user and password from the provider's dashboard into the variables below. Cloud providers require an SSL connection, so make sure it is enabled for your connection.

**SSL note:** The application currently adds `sslmode=require` to every PostgreSQL JDBC URL. The standard `postgres:16` Docker image used below does not enable SSL in its default configuration, so enable SSL on that container or use a cloud-hosted PostgreSQL instance. Otherwise, the backend may connect successfully in the shell but fail when Spring starts.

### 2. Configure environment variables

Linux:

```bash
cp .env.example .env
```
Windows:
```Powershell
Copy-Item .env.example .env
```

| Variable | Description | Example |
| --- | --- | --- |
| `DB_HOST` | PostgreSQL host | `localhost` |
| `DB_NAME` | Database name | `greencharge` |
| `DB_USER` | Database user | `greencharge_app` |
| `DB_PASSWORD` | Database password | `your_password` |
| `CORS_ALLOWED_ORIGINS` | Allowed frontend origin(s), comma-separated | `http://localhost:5173` |

Spring Boot does not read `.env` files on its own, so load the variables into your shell first.

### 3. Run the backend

**Linux / macOS:**

```bash
set -a && source .env && set +a
./gradlew bootRun
```

**Windows (PowerShell):**

```powershell
Get-Content .env | ForEach-Object { if ($_ -match '^\s*([^#=]+)=(.*)$') { Set-Item "env:$($Matches[1])" $Matches[2] } }
.\gradlew.bat bootRun
```

The API is available at `http://localhost:8080` (try `http://localhost:8080/energy/mix`).

**Alternatively, with Docker:**

```bash
docker build -t greencharge-backend .
docker run --env-file .env -p 8080:8080 greencharge-backend
```

When running in a container, `DB_HOST` must be reachable from inside it (use `host.docker.internal` for a database on your machine, or the cloud host).


## API

Times in request and response bodies are UTC `LocalDateTime` values written without an offset, for example `2026-11-29T14:30:00`.

### Energy endpoints

#### `GET /energy/mix`

Returns average fuel shares and clean-energy percentages for today, tomorrow, and the day after tomorrow.

```json
{
  "today": {
    "date": "2026-01-13",
    "avgFuelShare": [
      { "fuel": "hydro", "perc": 0.0 },
      { "fuel": "wind", "perc": 32.4 }
    ],
    "cleanEnergyPercentage": 51.82
  },
  "tomorrow": {},
  "afterTomorrow": {}
}
```

#### `GET /energy/forecast`

Returns the clean-energy percentage for every half-hour interval in the next 48 hours.

```json
{
  "forecast": [
    {
      "from": "2026-01-14T21:30:00",
      "to": "2026-01-14T22:00:00",
      "cleanEnergyPercentage": 65.6
    }
  ]
}
```

#### `GET /energy/optimal-charging-window`

Finds the highest-average clean-energy window in the next 48 hours.

| Parameter | Type | Description |
| --- | --- | --- |
| `windowHours` | integer | Charging duration, from 1 to 6 hours |

Example: `GET /energy/optimal-charging-window?windowHours=6`

```json
{
  "windowDateTimeStart": "2026-01-14T21:30:00",
  "windowDateTimeEnd": "2026-01-15T03:30:00",
  "avgCleanEnergyPercentage": 65.6
}
```

### Charger endpoints

#### `GET /chargers`

Returns all chargers, ordered by name.

```json
[
  {
    "id": 1,
    "name": "Charger 1",
    "location": "London",
    "powerKw": 22
  }
]
```

#### `GET /chargers/{id}/schedule`

Returns active reservations overlapping the requested time range `[from, to)`. Times are UTC `LocalDateTime` values written without an offset. The range must be non-empty and no longer than 31 days.

| Parameter | Type | Description |
| --- | --- | --- |
| `from` | date-time | Inclusive start of the schedule range |
| `to` | date-time | Exclusive end of the schedule range |

Example: `GET /chargers/1/schedule?from=2026-12-01T00:00:00&to=2026-12-02T00:00:00`

```json
[
  {
    "startTime": "2026-12-01T01:00:00",
    "endTime": "2026-12-01T02:00:00",
    "mine": true
  }
]
```

The optional `X-User-Id: <UUID>` header marks a slot as `mine=true` when it belongs to that user. Without the header, all slots have `mine=false`.

### Reservation endpoints

Every reservation endpoint requires the `X-User-Id: <UUID>` header. Request and response times are UTC `LocalDateTime` values written without an offset.

#### `POST /reservations`

Creates a reservation and returns it with status `201 Created`.

```json
{
  "chargerId": 1,
  "startTime": "2026-12-03T14:30:00",
  "durationHours": 3
}
```

The response contains the reservation details:

```json
{
  "id": 10,
  "chargerId": 1,
  "chargerName": "Charger 1",
  "startTime": "2026-12-03T14:30:00",
  "endTime": "2026-12-03T17:30:00",
  "status": "ACTIVE",
  "createdAt": "2026-12-02T10:00:00"
}
```

The request requires all three fields and must satisfy these rules:

- A duration from 1 to 6 whole hours.
- A start time on a 30-minute boundary.
- A start time that is not in the past.
- No overlap with another active reservation for the same charger.

#### `GET /reservations`

Returns the identified user's reservations, including active and cancelled reservations, ordered by start time descending. Cancelled entries have status `CANCELLED` and include a `cancelledAt` timestamp.

```json
[
  {
    "id": 10,
    "chargerId": 1,
    "chargerName": "Charger 1",
    "startTime": "2026-12-03T14:30:00",
    "endTime": "2026-12-03T17:30:00",
    "status": "ACTIVE",
    "createdAt": "2026-12-02T10:00:00"
  }
]
```

#### `DELETE /reservations/{id}`

Cancels the identified user's reservation and returns `204 No Content`. Cancelling an already-cancelled reservation also returns `204`; a reservation that has already started cannot be cancelled. A reservation belonging to another user is returned as not found.

## Configuration

Copy [.env.example](.env.example) and provide the PostgreSQL and CORS settings:

```dotenv
DB_HOST=localhost
DB_NAME=greencharge
DB_USER=greencharge_app
DB_PASSWORD=your_password
CORS_ALLOWED_ORIGINS=http://localhost:5173
```

`CORS_ALLOWED_ORIGINS` accepts a comma-separated list, for example `https://app.example.com,https://admin.example.com`, and defaults to `http://localhost:5173`. The server runs on port `8080`; the Carbon Intensity API base URL defaults to `https://api.carbonintensity.org.uk`.

Flyway applies the database schema and seed data at startup. The migrations create the users, chargers, reservations, exclusion constraint, and a starter set of chargers.

## Running locally

### With Gradle

```powershell
Copy-Item .env.example .env
.\gradlew.bat bootRun
```

Set the PostgreSQL environment variables before starting the application. If they are loaded from a local `.env` file, use a process or IDE that expands that file or export the variables in the shell.

### With Docker

Build and run the backend image:

```powershell
docker build -t greencharge-backend .
docker run --env-file .env -p 8080:8080 greencharge-backend
```

The container's runtime uses Eclipse Temurin JRE 21 and exposes port `8080`.

## Testing

The test suite covers backend behavior across the energy, charger, reservation, HTTP, validation, and database layers:

- **Energy calculations:** tests verify average daily fuel shares, clean-energy percentages, 48-hour forecasts, and selection of the optimal charging window.
- **Charging window validation:** tests verify that requested durations must be between 1 and 6 hours and that results include the correct start, end, and average clean-energy value.
- **Reservations:** tests cover valid reservation durations, 30-minute slot boundaries, past starts, overlap prevention, listing, cancellation, and user ownership.
- **Chargers and schedules:** tests verify charger listing, schedule ranges, missing chargers, and occupied-slot ownership.
- **API error handling:** tests verify structured responses for validation errors, missing parameters or headers, invalid ranges, conflicts, and external API failures.
- **PostgreSQL integration:** Testcontainers verify reservation overlap constraints against a real PostgreSQL database, especially the `btree_gist` exclusion constraint.
- **External API client:** tests cover generation requests and error handling when the UK Carbon Intensity API is unavailable or returns an empty response.

Reservation conflicts and database constraints are prioritized because overlapping bookings could make the service unusable, while energy calculations and charging-window selection are central to the application's purpose. HTTP and validation tests ensure that frontend clients receive clear, consistent responses.

Run the unit and integration test suite with:

```powershell
.\gradlew.bat test
```

Testcontainers-based tests require Docker and are used for PostgreSQL-specific behavior, including reservation overlap constraints.

## External service

Generation forecasts and fuel shares come from the [UK Carbon Intensity API](https://carbonintensity.github.io/api-definitions/?shell#get-generation-from-to). A three-hour charging period consists of six 30-minute intervals.
