# Home Repair Service Hub (Spring Boot Lab 02)

REST API for customer profiles and their repair requests. All demo data is fictional.

## Setup

Requirements: JDK 21 and Maven 3.6.3 or newer (IntelliJ IDEA's bundled Maven works).

```bash
mvn test              # run the tests
mvn spring-boot:run   # start on http://localhost:8080
```

Built with Spring Boot 4.1.4, Spring Data JPA and Bean Validation.

## Database

**Default: H2 in file mode.** No installation is needed. Data is stored in `./data/` and
survives restarts. Delete that folder to start clean.

**Optional: PostgreSQL.** Create a database, then:

```bash
createdb homerepair
export DB_PASSWORD=your-password      # DB_URL and DB_USERNAME are optional
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

Tables are created by Hibernate (`ddl-auto=update`):

| Table | Contents |
|---|---|
| `customer_profile` | id, name, email (unique), description |
| `customer_profile_area_tag` | customer_profile_id, tag |
| `repair_request` | id, title, description, customer_id (foreign key) |
| `repair_request_category_tag` | repair_request_id, tag |

One profile owns many repair requests (`@ManyToOne` from `RepairRequest.owner`).

## Endpoints

| Method | Profiles | Listings | Success |
|---|---|---|---|
| POST | `/api/profiles` | `/api/listings` | 201 |
| GET | `/api/profiles` | `/api/listings` | 200 |
| GET | `/api/profiles/{id}` | `/api/listings/{id}` | 200 |
| PUT | `/api/profiles/{id}` | `/api/listings/{id}` | 200 |
| PATCH | `/api/profiles/{id}` | `/api/listings/{id}` | 200 |
| GET | `/api/profiles/search?tag=` | `/api/listings/search?tag=` | 200 |
| GET | | `/api/listings/by-owner/{ownerId}` | 200 |

Errors: 400 invalid input, 404 missing record or owner, 409 contact email already in use.

### Examples

These assume an empty database, so both new records get ID 1.

```bash
curl -i -X POST localhost:8080/api/profiles -H 'Content-Type: application/json' \
  -d '{"name":"Sam Patel","email":"sam@example.test","description":"Customer in North District","areaTags":["north-district"]}'

curl -i -X POST localhost:8080/api/listings -H 'Content-Type: application/json' \
  -d '{"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base","categoryTags":["plumbing"],"customerId":1}'

curl 'localhost:8080/api/profiles/search?tag=North-District'
curl 'localhost:8080/api/listings/search?tag=PLUMBING'
curl localhost:8080/api/listings/by-owner/1

curl -X PATCH localhost:8080/api/listings/1 -H 'Content-Type: application/json' \
  -d '{"title":"Tap still leaking"}'
```

Sample listing response:

```json
{"id":1,"title":"Leaking kitchen tap","description":"Kitchen tap leaks at the base",
 "categoryTags":["plumbing"],"customerId":1}
```

A Postman collection is in `postman/`. Run it in order against an empty database; it stores
the new IDs and checks each status code.

## DTO decisions

- Each resource has separate `CreateRequest`, `ReplaceRequest`, `PatchRequest` and `Response`
  records. Entities never leave the service layer.
- Request DTOs have no `id`, so generated IDs cannot be changed. An `id` sent by a client is ignored.
- **PUT** supplies the full editable state: every field is required, otherwise 400.
- **PATCH** changes only the supplied fields. **An omitted field and an explicit `null` are treated
  the same: the value is left unchanged.** No field can be cleared, because all are required.
- Blank strings and empty tag lists are rejected with 400.
- A supplied tag list replaces the whole list.
- `customerId` can be changed with PUT or PATCH; the new owner must exist (otherwise 404).
- The listing response returns `customerId`, not a nested profile.

## Other decisions

- Emails are trimmed and stored in lower case, so uniqueness ignores case. A database unique
  constraint backs the service check.
- Text values and tags are trimmed. Tag search matches a complete tag, ignoring case, and returns
  each record once.
- Limits: name 100, title 150, email 254, description 2000, tag 50 characters.

## Verification

Run `mvn test`, then record the result below.

| Requirement | Test | Result |
|---|---|---|
| Sample walkthrough, create/list/retrieve, mixed-case search, DTO-only responses | `sampleWalkthroughWithMixedCaseSearch` | Not yet run |
| Whole-tag match, no results, distinct records | `searchMatchesWholeTagOnlyAndReturnsEachRecordOnce` | Not yet run |
| PUT full replacement, ID preserved | `putReplacesEveryEditableFieldAndKeepsId` | Not yet run |
| PATCH keeps other fields, explicit null | `patchChangesOnlySuppliedFieldsAndIgnoresNull` | Not yet run |
| Invalid input (400) | `invalidInputReturns400` | Not yet run |
| Missing records, existing and unknown owner | `missingRecordsAndOwnersReturn404` | Not yet run |
| Duplicate email (409) | `duplicateEmailReturns409` | Not yet run |
| Records survive restart | `recordsSurviveRestart` | Not yet run |
