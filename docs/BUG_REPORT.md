# FindIt – Bug Report

| | |
|---|---|
| Project | FindIt – Lost and Found Web Application |
| Test date | 30 December 2026 |
| Environment | Windows 11, Java 21, Spring Boot 4.0.9, MySQL 8.0.46, React 19, Chromium-based browser |
| Build tested | Original project as received, then the fixed build |

## Summary

| Severity | Found | Fixed | Open |
|---|---|---|---|
| Critical | 2 | 2 | 0 |
| High | 2 | 2 | 0 |
| Medium | 6 | 6 | 0 |
| Low | 2 | 2 | 0 |
| **Total** | **12** | **12** | **0** |

Observations that are not defects, or are accepted limits, are listed at the end under "Open observations".

**Severity** = how much damage the bug does. **Priority** = how soon it should be fixed.

---

## BUG-001 – Every API endpoint can be used without logging in

| | |
|---|---|
| Severity / Priority | Critical / P1 |
| Module | Security |
| Found by | Code review of `SecurityConfig.java` |
| Status | Fixed, retested |

**Steps to reproduce (original build)**
1. Do not log in.
2. Send `POST /api/items` with a valid item body.

**Expected:** `401 Unauthorized`.
**Actual:** `201 Created`. The security configuration contained `anyRequest().permitAll()`, so create, update and delete were open to anyone.

**Fix:** `SecurityConfig` now lists the public endpoints and requires a login for everything else. Login stores the user in the Spring Security session. Anonymous calls get a JSON `401`.
**Retest:** TC-ITEM-03, TC-SEC-01, TC-SEC-02, TC-SEC-05 – Pass.

---

## BUG-002 – Any user can edit or delete another user's report

| | |
|---|---|
| Severity / Priority | Critical / P1 |
| Module | Item management |
| Found by | Code review of `Item.java` and `ItemController.java` |
| Status | Fixed, retested |

**Steps to reproduce (original build)**
1. User A creates a report.
2. User B sends `DELETE /api/items/{id}` for that report.

**Expected:** `403 Forbidden`; the report stays.
**Actual:** `204 No Content`; the report is deleted. Items did not record who created them, so ownership could not be checked.

**Fix:** `Item` now has an owner (`items.user_id` is a foreign key to `app_users.id`). `ItemService` compares the owner with the logged-in user before every update and delete.
**Retest:** TC-SEC-03, TC-SEC-04 – Pass.

---

## BUG-003 – Database password stored in a file that would be pushed to GitHub

| | |
|---|---|
| Severity / Priority | High / P1 |
| Module | Configuration |
| Found by | Code review of `application.properties` |
| Status | Fixed |

**Expected:** No real password in any file tracked by Git.
**Actual:** `spring.datasource.password` held the real MySQL root password in `application.properties`.

**Fix:** The password moved to `application-local.properties`, which is in `.gitignore`. A template `application-local.properties.example` is committed instead. Environment variables `DB_USERNAME` / `DB_PASSWORD` also work.
**Retest:** Backend starts and connects to MySQL using the local file – Pass.
**Note:** The project had not been pushed to Git yet. If the old file was ever shared, change the MySQL password.

---

## BUG-004 – A report saved with lower-case type is shown as "FOUND ITEM" even when it is lost

| | |
|---|---|
| Severity / Priority | High / P2 |
| Module | Item management |
| Found by | Code review of `Item.java` validation and `App.jsx` |
| Status | Fixed, retested |

**Steps to reproduce (original build)**
1. Send `POST /api/items` with `"itemType": "lost"`.
2. Open the home page.

**Expected:** The value is rejected, or stored as `LOST` and shown as "LOST ITEM".
**Actual:** Validation ignored case and stored `lost` unchanged. The UI checks `itemType === "LOST"`, which is false, so the card shows "FOUND ITEM". The same happened with `status`.

**Fix:** Type and status are now Java enums. Input is converted to upper case before saving, and the category is stored with its official spelling.
**Retest:** TC-ITEM-02 (sends `found` and `keys`, gets back `FOUND` and `Keys`) – Pass.

---

## BUG-005 – Search and filters cannot be combined; search only runs in the browser

| | |
|---|---|
| Severity / Priority | Medium / P2 |
| Module | Search and filtering |
| Found by | Code review of `ItemController.java`, `ItemRepository.java`, `App.jsx` |
| Status | Fixed, retested |

**Expected:** One request can search by keyword and filter by type, category and status together.
**Actual:** `/api/items/search` accepted only a keyword and `/api/items` accepted only filters. The page loaded the filtered list and searched it in JavaScript. There was no status filter on the page.

**Fix:** `GET /api/items` accepts `keyword`, `itemType`, `category` and `status` together and runs one database query. The page calls it after the user stops typing. A status filter was added.
**Retest:** TC-SRCH-01 to TC-SRCH-08, TC-UI-07 – Pass.

---

## BUG-006 – "Item not found" message is missing from the 404 response

| | |
|---|---|
| Severity / Priority | Medium / P3 |
| Module | Error handling |
| Found by | Code review (`ResponseStatusException` with Spring Boot's default error settings) |
| Status | Fixed, retested |

**Expected:** `404` with `"message": "Item not found with ID: 99999999"`.
**Actual:** `404` with Spring Boot's default body, which leaves the message out unless it is switched on.

**Fix:** `ResourceNotFoundException` is handled in `GlobalExceptionHandler`, which always returns the message.
**Retest:** TC-ITEM-10 – Pass.

---

## BUG-007 – Error responses have different shapes

| | |
|---|---|
| Severity / Priority | Medium / P3 |
| Module | Error handling |
| Found by | Code review of `GlobalExceptionHandler.java` and `AuthController.java` |
| Status | Fixed, retested |

**Expected:** Every error has the same JSON structure so the frontend and tests can read it one way.
**Actual:** Validation errors returned `{ "field": "message" }`, login errors returned `{ "message": "..." }`, and malformed JSON returned Spring Boot's default error body.

**Fix:** One `ErrorResponse` format (`status`, `error`, `message`, `path`, `fieldErrors`) for all errors, including 401 and 403 from the security layer.
**Retest:** TC-AUTH-04 to TC-AUTH-07, TC-AUTH-13 – Pass.

---

## BUG-008 – Client can send the whole `Item` entity, including fields it should not control

| | |
|---|---|
| Severity / Priority | Medium / P3 |
| Module | Item management |
| Found by | Code review of `ItemController.java` |
| Status | Fixed, retested |

**Expected:** The API accepts only the fields a user may set.
**Actual:** The database entity was used directly as the request body. Any field added to the entity later (such as the owner) would automatically become settable by the client.

**Fix:** Requests use `ItemRequest` and responses use `ItemResponse`. The id and owner are set by the server only.
**Retest:** TC-ITEM-07 – Pass.

---

## BUG-009 – Running the automated test uses the real MySQL database

| | |
|---|---|
| Severity / Priority | Medium / P3 |
| Module | Tests |
| Found by | Code review of `FinditApplicationTests.java` and test resources |
| Status | Fixed, retested |

**Expected:** Tests run on their own database.
**Actual:** The only test started the application against `findit_db`. Any test that wrote data would have changed real data, and the test failed if MySQL was stopped.

**Fix:** Tests use an in-memory H2 database (`src/test/resources/application.properties`).
**Retest:** `mvnw test` – 49 tests pass.

---

## BUG-010 – Page stays scrolled down after moving to another page

| | |
|---|---|
| Severity / Priority | Low / P3 |
| Module | Frontend |
| Found by | Manual UI testing of the new build |
| Status | Fixed, retested |

**Steps to reproduce**
1. Open the registration page and scroll down to the button.
2. Register successfully.

**Expected:** The dashboard opens at the top.
**Actual:** The dashboard opened scrolled down, with the navigation bar out of view and the success message covering the heading.

**Fix:** Added `ScrollToTop`, and moved the success / error message to the bottom of the screen.
**Retest:** TC-UI-01 – Pass.

---

## BUG-011 – Long email address breaks in the middle of a word on the dashboard

| | |
|---|---|
| Severity / Priority | Low / P4 |
| Module | Frontend |
| Found by | Manual UI testing of the new build |
| Status | Fixed, retested |

**Expected:** The email is shown on one line when there is room.
**Actual:** `asha.ui.test@example.com` was split as `...example.co` / `m` because the profile card was too narrow.

**Fix:** The profile card now takes the full row above the statistics.
**Retest:** TC-UI-10 – Pass.

---

## BUG-012 – Logging out from the dashboard opens the login page instead of the home page

| | |
|---|---|
| Severity / Priority | Medium / P3 |
| Module | Frontend – logout |
| Found by | Automated UI test TC-AUTO-05 (Selenium), first run |
| Status | Fixed, retested |

**Steps to reproduce**
1. Log in and stay on the dashboard.
2. Click **Logout**.

**Expected:** The home page opens with "You have been logged out."
**Actual:** The login page opened with "Please log in to continue.", as if the user had tried to open a protected page. Logging in again as a different user then opened the previous user's last page.

**Cause:** The app logged out first and navigated second. For a moment the user was logged out while still on a protected page, so the protected-page redirect to `/login` ran and won. Manual testing missed it because the manual logout was done from the home page.

**Fix:** `Navbar.jsx` now navigates to the home page first and logs out second.
**Retest:** TC-AUTO-05 and TC-AUTO-13 – Pass in Chrome and Edge.

---

## Open observations

These are known and not fixed. They are listed so the limits of the application are clear.

| ID | Observation | Impact |
|---|---|---|
| OBS-01 | Reports created before BUG-002 was fixed have no owner. | Nobody can edit or delete them in the app. They can be assigned to a user in MySQL with `UPDATE items SET user_id = ? WHERE user_id IS NULL`. |
| OBS-02 | The item list had no pagination. | **Resolved** – the list is paged (TC-PAGE-01 to 05). |
| OBS-03 | Login attempts were not limited. | **Resolved** – 5 wrong passwords lock the email for 15 minutes (TC-LOCK-01 to 07). |
| OBS-05 | The login lock is per email address. | Someone who knows a user's email can lock that account for 15 minutes on purpose. |
| OBS-06 | Photos are stored on the server's disk and login counts in memory. | Fine for one server; not shared between several servers, and the counts reset on restart. |
| OBS-07 | The GitHub Actions workflow has not been run. | It can only run after the project is pushed to GitHub. |
| OBS-04 | The browser console shows `401` for `/api/auth/me` when nobody is logged in. | None. It is the session check working as designed. |

## What was not tested

- Browsers other than Chrome and Edge (for example Firefox and Safari).
- Load and performance.
- The collection inside the Postman desktop application. It was run with Newman, which is Postman's own command-line runner.
