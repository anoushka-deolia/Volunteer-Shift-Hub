# Volunteer Shift Hub: Spring Boot Lab 02

A REST API for organizer profiles and the volunteer shifts they list. This lab covers two persisted modules, **OrganizerProfile** and **VolunteerShift**. Each one has a controller, a service, a Spring Data JPA repository and DTO-based request/response bodies, all stored in PostgreSQL.

Event publishing, capacity, sign-ups, cancellations, authentication, pagination and a global error handler belong to later labs and are not part of this submission.

## Tech stack

- Java 17, Spring Boot 4.1.2 (Spring Web MVC, Spring Data JPA, Bean Validation)
- PostgreSQL with Hibernate 7
- Maven (wrapper included: `mvnw` / `mvnw.cmd`)

## Project structure

```
src/main/java/edu/sst/volunteershifthub
├── VolunteerShiftHubApplication.java      Spring Boot entry point
├── entity/        OrganizerProfile, VolunteerShift (JPA entities)
├── dto/           *CreateRequest, *ReplaceRequest, *PatchRequest, *Response (records)
├── repository/    OrganizerProfileRepository, VolunteerShiftRepository
├── service/       OrganizerProfileService, VolunteerShiftService
└── controller/    OrganizerProfileController, VolunteerShiftController
postman/VolunteerShiftHub.postman_collection.json
```

## Setup and database

1. Install PostgreSQL and create the database (in psql or pgAdmin):
   ```sql
   CREATE DATABASE volunteer_shift_hub;
   ```
2. Set the database password as an environment variable. It is read from `DB_PASSWORD` and never committed.

   PowerShell (Windows):
   ```powershell
   $env:DB_PASSWORD = "<your actual PostgreSQL password>"
   # optional overrides (defaults shown)
   $env:DB_USERNAME = "postgres"
   $env:DB_URL = "jdbc:postgresql://localhost:5432/volunteer_shift_hub"
   ```
   macOS / Linux:
   ```bash
   export DB_PASSWORD="<your actual PostgreSQL password>"
   ```
3. Run the app:
   ```powershell
   .\mvnw.cmd spring-boot:run      # Windows
   ./mvnw spring-boot:run           # macOS / Linux
   ```
   The API starts on `http://localhost:8080`.

`spring.jpa.hibernate.ddl-auto=update` creates the tables on first start and keeps existing rows, so data survives a restart. Hibernate creates four tables: `organizer_profiles`, `organizer_profile_causes`, `volunteer_shifts` and `volunteer_shift_tags`. The shifts table has an `owner_id` foreign key to `organizer_profiles`, and a unique constraint is on `organizer_profiles.email`.

## Data model

| Entity | Fields |
|---|---|
| `OrganizerProfile` | `id` (generated), `organizationName`, `email` (unique), `mission`, `causes` (`Set<String>`) |
| `VolunteerShift` | `id` (generated), `title`, `description` (assignment and meeting details), `tags` (`Set<String>`), `owner` (`@ManyToOne` → `OrganizerProfile`, required) |

One profile can own many shifts. Each shift must refer to an existing profile. The relationship is persisted with JPA through the `owner_id` join column.

## Endpoints

### Organizer profiles: `/api/profiles`

| HTTP | Path | Method | Success |
|---|---|---|---|
| POST | `/api/profiles` | `create` | 201 |
| GET | `/api/profiles` | `findAll` | 200 |
| GET | `/api/profiles/{id}` | `findById` | 200 |
| PUT | `/api/profiles/{id}` | `replace` | 200 |
| PATCH | `/api/profiles/{id}` | `patch` | 200 |
| GET | `/api/profiles/search?tag=...` | `searchByTag` | 200 |

### Volunteer shifts: `/api/listings`

| HTTP | Path | Method | Success |
|---|---|---|---|
| POST | `/api/listings` | `create` | 201 |
| GET | `/api/listings` | `findAll` | 200 |
| GET | `/api/listings/{id}` | `findById` | 200 |
| PUT | `/api/listings/{id}` | `replace` | 200 |
| PATCH | `/api/listings/{id}` | `patch` | 200 |
| GET | `/api/listings/search?tag=...` | `searchByTag` | 200 |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200 |

**Error codes:** `400` for invalid input (validation failure, malformed JSON, non-numeric id, missing `tag`). `404` for a missing profile, shift or owner. `409` when a contact email is already used by another profile (compared case-insensitively). A search or list with no matches returns `[]`.

### Examples

Create a profile:
```http
POST /api/profiles
Content-Type: application/json

{
  "organizationName": "River Cleanup Collective",
  "email": "river-team@example.test",
  "mission": "Organizes riverside cleanups",
  "causes": ["environment"]
}
```
```json
201 Created
{"id":1,"organizationName":"River Cleanup Collective","email":"river-team@example.test","mission":"Organizes riverside cleanups","causes":["environment"]}
```

Create a shift under that profile:
```http
POST /api/listings
Content-Type: application/json

{
  "title": "Riverside sorting shift",
  "description": "Saturday 09:00 at the east entrance",
  "tags": ["cleanup"],
  "ownerId": 1
}
```
```json
201 Created
{"id":1,"title":"Riverside sorting shift","description":"Saturday 09:00 at the east entrance","tags":["cleanup"],"ownerId":1}
```

Find by tag (case-insensitive, whole tag) and through the owner:
```http
GET /api/profiles/search?tag=Environment
GET /api/listings/search?tag=CLEANUP
GET /api/listings/by-owner/1
```

Patch one field:
```http
PATCH /api/profiles/1
Content-Type: application/json

{ "mission": "Organizes riverside and lakeside cleanups" }
```

## DTO decisions

- **Four DTOs per resource** (`CreateRequest`, `ReplaceRequest`, `PatchRequest`, `Response`) in `edu.sst.volunteershifthub.dto`, written as Java records. Each write operation has different rules, so each one gets its own validation:
  - **Create:** required fields are `@NotBlank` (name/title, email) or `@NotNull` (`ownerId`). Optional fields (mission, description, tags) may be left out.
  - **Replace (PUT):** carries the **full editable state**. Every field is required (`@NotBlank` / `@NotNull`), so a PUT can't half-update a record by accident. To clear a text field, send `""`. To clear tags, send `[]`.
  - **Patch:** every field is optional, but any field that is sent must still be valid (for example, a title of `"   "` is rejected with 400).
  - **Response:** contains only plain fields. A shift response exposes `ownerId` rather than a nested profile. That keeps the JSON flat, avoids infinite recursion, and never sends a JPA entity out of the API.
- **IDs are never accepted in request bodies.** The `id` comes from the URL and the database generates it, so PUT and PATCH always keep the generated ID.
- **Entities stay in the persistence and service layers.** Controllers only accept and return DTOs. The services do all mapping, inside `@Transactional` methods (with `open-in-view` turned off).
- **Tags/causes** are stored as `Set<String>` element collections. Values are trimmed, blank values are dropped, and duplicates are removed. Responses list them in alphabetical order.
- **Emails** are trimmed and checked for uniqueness case-insensitively with `findByEmailIgnoreCase`. A profile may keep its own email on PUT/PATCH, but taking another profile's email gives 409.

### How PATCH handles `null`

**A field that is missing or sent as an explicit `null` is left unchanged.** PATCH can't clear a field by sending `null`. To clear the optional `mission` or `description`, send `""`. To clear tags or causes, send `[]`. Required fields (name, email, title, owner) can be changed through PATCH but never emptied. This is verified in checks 13–15 below: patching only `mission` or `title` keeps every other field, and `{"organizationName": null}` leaves the name as it was.

## Repository queries

| Repository | Method | How |
|---|---|---|
| `OrganizerProfileRepository` | `findByEmailIgnoreCase` | Derived query |
| `OrganizerProfileRepository` | `findDistinctByTag` | JPQL: `select distinct p ... join p.causes c where lower(c) = lower(:tag)` |
| `VolunteerShiftRepository` | `findDistinctByTag` | JPQL: `select distinct s ... join s.tags t where lower(t) = lower(:tag)` |
| `VolunteerShiftRepository` | `findByOwner_Id` | Derived query through the `owner` relationship |

The custom JPQL uses the bound parameter `:tag`, matches a **complete** tag without regard to case (`clean` does not match `cleanup`), and uses `distinct` so each record is returned once. `findByOwnerId` in the service checks that the profile exists (404 if not) before loading its listings.

## Verification results

Run against PostgreSQL on an empty database, in order. Error responses are shortened to `status`, `error` and `message`.

| # | Check | Request | Status | Response |
|---|---|---|---|---|
| 1 | Create sample profile | `POST /api/profiles` | **201** | `{"id": 1, "organizationName": "River Cleanup Collective", "email": "river-team@example.test", "mission": "Organizes riverside cleanups", "causes": ["environment"]}` |
| 2 | Create sample shift under profile 1 | `POST /api/listings` | **201** | `{"id": 1, "title": "Riverside sorting shift", "description": "Saturday 09:00 at the east entrance", "tags": ["cleanup"], "ownerId": 1}` |
| 3 | Find profile by tag (mixed case) | `GET /api/profiles/search?tag=EnViRoNmEnT` | **200** | `[{"id": 1, "organizationName": "River Cleanup Collective", "email": "river-team@example.test", "mission": "Organizes riverside cleanups", "causes": ["environment"]}]` |
| 4 | Find shift by tag (mixed case) | `GET /api/listings/search?tag=CLEANUP` | **200** | `[{"id": 1, "title": "Riverside sorting shift", "description": "Saturday 09:00 at the east entrance", "tags": ["cleanup"], "ownerId": 1}]` |
| 5 | Retrieve listing through its owner | `GET /api/listings/by-owner/1` | **200** | `[{"id": 1, "title": "Riverside sorting shift", "description": "Saturday 09:00 at the east entrance", "tags": ["cleanup"], "ownerId": 1}]` |
| 6 | Second profile (for later checks) | `POST /api/profiles` | **201** | `{"id": 2, "organizationName": "Food Bank Friends", "email": "hello@foodbank.example.test", "mission": "Sorts and delivers food parcels", "causes": ["community", "hunger"]}` |
| 7 | List all profiles | `GET /api/profiles` | **200** | `[{"id": 1, "organizationName": "River Cleanup Collective", "email": "river-team@example.test", "mission": "Organizes riverside cleanups", "causes": ["environment"]}, {"id": 2, "organizationName": "Food Bank Friends", "email": "hello@foodbank.example.test", "mission": "Sorts and delivers food parcels", "causes": ["community", "hunger"]}]` |
| 8 | List all shifts | `GET /api/listings` | **200** | `[{"id": 1, "title": "Riverside sorting shift", "description": "Saturday 09:00 at the east entrance", "tags": ["cleanup"], "ownerId": 1}]` |
| 9 | Get profile by id | `GET /api/profiles/1` | **200** | `{"id": 1, "organizationName": "River Cleanup Collective", "email": "river-team@example.test", "mission": "Organizes riverside cleanups", "causes": ["environment"]}` |
| 10 | Get shift by id | `GET /api/listings/1` | **200** | `{"id": 1, "title": "Riverside sorting shift", "description": "Saturday 09:00 at the east entrance", "tags": ["cleanup"], "ownerId": 1}` |
| 11 | PUT replaces full profile | `PUT /api/profiles/2` | **200** | `{"id": 2, "organizationName": "Food Bank Friends Pune", "email": "hello@foodbank.example.test", "mission": "Delivers food parcels across Pune", "causes": ["hunger"]}` |
| 12 | PUT replaces full shift | `PUT /api/listings/1` | **200** | `{"id": 1, "title": "Riverside sorting shift (morning)", "description": "Saturday 08:30 at the east entrance, bring gloves", "tags": ["cleanup", "outdoors"], "ownerId": 1}` |
| 13 | PATCH one profile field (mission only) | `PATCH /api/profiles/1` | **200** | `{"id": 1, "organizationName": "River Cleanup Collective", "email": "river-team@example.test", "mission": "Organizes riverside and lakeside cleanups", "causes": ["environment"]}` |
| 14 | PATCH with explicit null leaves field unchanged | `PATCH /api/profiles/1` | **200** | `{"id": 1, "organizationName": "River Cleanup Collective", "email": "river-team@example.test", "mission": "Organizes riverside and lakeside cleanups", "causes": ["environment"]}` |
| 15 | PATCH one shift field (title only) | `PATCH /api/listings/1` | **200** | `{"id": 1, "title": "Riverside sorting shift", "description": "Saturday 08:30 at the east entrance, bring gloves", "tags": ["cleanup", "outdoors"], "ownerId": 1}` |
| 16 | Partial tag does not match | `GET /api/listings/search?tag=clean` | **200** | `[]` |
| 17 | Search with no matches returns [] | `GET /api/profiles/search?tag=space-travel` | **200** | `[]` |
| 18 | Owner with no listings returns [] | `GET /api/listings/by-owner/2` | **200** | `[]` |
| 19 | Invalid: blank name + bad email | `POST /api/profiles` | **400** | `{"status": 400, "error": "Bad Request", "message": "Validation failed for object='organizerProfileCreateRequest'. Error count: 2"}` |
| 20 | Invalid: shift without ownerId | `POST /api/listings` | **400** | `{"status": 400, "error": "Bad Request", "message": "Validation failed for object='volunteerShiftCreateRequest'. Error count: 1"}` |
| 21 | Invalid: PATCH blank title | `PATCH /api/listings/1` | **400** | `{"status": 400, "error": "Bad Request", "message": "Validation failed for object='volunteerShiftPatchRequest'. Error count: 1"}` |
| 22 | Invalid: non-numeric id | `GET /api/profiles/abc` | **400** | `{"status": 400, "error": "Bad Request", "message": "Method parameter 'id': Failed to convert value of type 'java.lang.String' to required type 'java.lang.Long'; For input string: \"abc\""}` |
| 23 | Invalid: search without tag | `GET /api/listings/search` | **400** | `{"status": 400, "error": "Bad Request", "message": "Required parameter 'tag' is not present."}` |
| 24 | Missing profile | `GET /api/profiles/999` | **404** | `{"status": 404, "error": "Not Found", "message": "Organizer profile 999 not found"}` |
| 25 | Missing shift | `GET /api/listings/999` | **404** | `{"status": 404, "error": "Not Found", "message": "Volunteer shift 999 not found"}` |
| 26 | Shift for unknown owner | `POST /api/listings` | **404** | `{"status": 404, "error": "Not Found", "message": "Organizer profile 999 not found"}` |
| 27 | List listings of unknown owner | `GET /api/listings/by-owner/999` | **404** | `{"status": 404, "error": "Not Found", "message": "Organizer profile 999 not found"}` |
| 28 | Duplicate email (different case) on create | `POST /api/profiles` | **409** | `{"status": 409, "error": "Conflict", "message": "Contact email RIVER-TEAM@example.test is already used by another profile"}` |
| 29 | Duplicate email via PATCH | `PATCH /api/profiles/2` | **409** | `{"status": 409, "error": "Conflict", "message": "Contact email river-team@example.test is already used by another profile"}` |
| 30 | PUT with own email is allowed | `PUT /api/profiles/1` | **200** | `{"id": 1, "organizationName": "River Cleanup Collective", "email": "river-team@example.test", "mission": "Organizes riverside and lakeside cleanups", "causes": ["environment", "water"]}` |

**Restart check:** the app was stopped and started again. `GET /api/profiles/1` and `GET /api/listings/by-owner/1` returned the same records as before the restart, so the data persists in PostgreSQL.

**Postman:** the collection in `postman/` (29 requests, 37 assertions) was run with the Collection Runner on an empty database: 29/29 requests and 37/37 assertions passed.

## Request checklist (Postman)

Import `postman/VolunteerShiftHub.postman_collection.json`, then run it with the **Collection Runner** on an empty database. It saves the created IDs into collection variables (`profileId`, `profile2Id`, `shiftId`) and has a status assertion on every request. It has three folders:

1. **Organizer profiles:** create ×2, list, get, PUT, PATCH one field, PATCH with explicit null, mixed-case tag search, search with no results
2. **Volunteer shifts:** create, list, get, PUT, PATCH one field, mixed-case tag search, partial tag (no match), listings of an existing owner, listings of an owner with none
3. **Errors and edge cases:** 400 (×5), 404 (×4), 409 (×2)
