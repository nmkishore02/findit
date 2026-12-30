# FindIt – Functional Test Cases

| | |
|---|---|
| Project | FindIt – Lost and Found Web Application |
| Executed on | 30 December 2026 |
| Environment | Windows 11, Java 21, Spring Boot 4.0.9, MySQL 8.0.46, React 19, Chromium-based browser |
| Backend URL | `http://localhost:8080` |
| Frontend URL | `http://localhost:5173` |

## Result summary

| Area | Cases | Pass | Fail |
|---|---|---|---|
| General | 1 | 1 | 0 |
| Authentication (API) | 14 | 14 | 0 |
| Item management (API) | 15 | 15 | 0 |
| Unauthorized access (API) | 6 | 6 | 0 |
| Search and filtering (API) | 12 | 12 | 0 |
| Pagination (API) | 5 | 5 | 0 |
| Login attempt limit (API and unit) | 7 | 7 | 0 |
| Item photos (API) | 11 | 11 | 0 |
| User interface – manual | 18 | 18 | 0 |
| User interface – automated (Selenium) | 18 | 18 | 0 |
| **Total** | **107** | **107** | **0** |

## How the cases were executed

| Method | What it covers | How to repeat it |
|---|---|---|
| **JUnit** | All 71 API and unit cases, in `FindItApiTests.java` and `LoginAttemptServiceTest.java` under `src/test/java/com/kishore/findit/`. Each test's display name starts with the case ID. Runs on an in-memory H2 database. | `.\mvnw.cmd test` |
| **Postman** | 77 requests with 136 checks against the running backend and real MySQL. | Import `postman/FindIt.postman_collection.json` and run it, or `npx newman run postman/FindIt.postman_collection.json` |
| **Manual UI** | The 18 manual UI cases, executed once in the browser. | Follow the steps in section 9 |
| **Selenium** | The 18 automated UI cases in `ui-tests/`, run in headless Chrome and in Edge. | `.\mvnw.cmd -f ui-tests/pom.xml test` (backend and frontend must be running) |

## Test data

| Name | Value |
|---|---|
| Valid password | `Password@123` |
| Short password | `short` |
| Wrong password | `WrongPassword1` |
| Invalid email | `not-an-email` |
| User A | Asha Rao, a unique email per run |
| User B | Ravi Kumar, a unique email per run |
| Valid item | Title `Black wallet`, description `Leather wallet with college ID`, category `Accessories`, location `College library`, type `LOST`, status `AVAILABLE` |

---

## 1. General

| ID | Test case | Steps | Expected result | Status |
|---|---|---|---|---|
| TC-GEN-01 | Health endpoint is public | `GET /api/health` without logging in | 200, `status` = `UP` | Pass |

## 2. Authentication (API)

| ID | Test case | Steps | Expected result | Status |
|---|---|---|---|---|
| TC-AUTH-01 | Register with valid data | `POST /api/auth/register` with name, new email, valid password | 201, message `Registration successful`, user id and email returned, no `password` field | Pass |
| TC-AUTH-02 | Duplicate email | Register, then register again with the same email | 409, message `Email is already registered` | Pass |
| TC-AUTH-03 | Duplicate email in different case | Register `user@example.com`, then `USER@EXAMPLE.COM` | 409 | Pass |
| TC-AUTH-04 | Invalid email format | Register with email `not-an-email` | 400, `fieldErrors.email` present | Pass |
| TC-AUTH-05 | Password too short | Register with password `short` (5 characters; minimum is 8) | 400, `fieldErrors.password` present | Pass |
| TC-AUTH-06 | Empty body | Register with `{}` | 400, `fieldErrors` lists `name`, `email`, `password` | Pass |
| TC-AUTH-07 | Malformed JSON | Register with body `{ this is not json` | 400 (not 500), `message` present | Pass |
| TC-AUTH-08 | Login with valid credentials | Register, then `POST /api/auth/login` | 200, message `Login successful`, name returned, no `password` field | Pass |
| TC-AUTH-09 | Wrong password | Login with the right email and `WrongPassword1` | 401, message `Invalid email or password` | Pass |
| TC-AUTH-10 | Unknown email | Login with an email that has no account | 401, same message as TC-AUTH-09 (does not reveal whether the email exists) | Pass |
| TC-AUTH-11 | Email case does not matter at login | Register in lower case, login in upper case | 200 | Pass |
| TC-AUTH-12 | Profile when logged in | Login, then `GET /api/auth/me` | 200, correct name and email, no `password` field | Pass |
| TC-AUTH-13 | Profile when not logged in | `GET /api/auth/me` with no session | 401, message `You must be logged in to do this` | Pass |
| TC-AUTH-14 | Logout ends the session | Login, `POST /api/auth/logout`, then `GET /api/auth/me` with the old session | Logout 200; profile 401 | Pass |

## 3. Item management (API)

Precondition for all: user A is registered and logged in, unless the case says otherwise.

| ID | Test case | Steps | Expected result | Status |
|---|---|---|---|---|
| TC-ITEM-01 | Create a LOST report | `POST /api/items` with the valid item | 201, id returned, `itemType` LOST, `status` AVAILABLE, `reporterName` Asha Rao, `ownedByCurrentUser` true, `createdAt` set | Pass |
| TC-ITEM-02 | Create a FOUND report without a status | `POST /api/items` with `itemType` `found`, `category` `keys`, no `status` | 201, `itemType` FOUND, `category` Keys, `status` AVAILABLE | Pass |
| TC-ITEM-03 | Create without login | `POST /api/items` with no session | 401 | Pass |
| TC-ITEM-04 | Missing required fields | `POST /api/items` with `{}` | 400, `fieldErrors` lists title, description, category, location, itemType | Pass |
| TC-ITEM-05 | Values outside the allowed lists | Type `STOLEN`, status `MISSING`, category `Spaceships` | 400, a field error for each of the three | Pass |
| TC-ITEM-06 | Title boundary | Title `ab` (2 characters; minimum is 3) | 400, `fieldErrors.title` present | Pass |
| TC-ITEM-07 | Client cannot choose id or owner | Send `id: 999999` and another user's name with a valid item | 201, a different id, `reporterName` is the logged-in user | Pass |
| TC-ITEM-08 | View list and one item without login | Create an item, then `GET /api/items` and `GET /api/items/{id}` with no session | Both 200, the item is present | Pass |
| TC-ITEM-09 | Contact email visibility | View the item with no session, then as user B | No session: `contactEmail` null. User B: `contactEmail` shown, `ownedByCurrentUser` false | Pass |
| TC-ITEM-10 | Unknown id | `GET /api/items/99999999` | 404, message `Item not found with ID: 99999999` | Pass |
| TC-ITEM-11 | Id is not a number | `GET /api/items/abc` | 400 | Pass |
| TC-ITEM-12 | Owner updates own report | `PUT /api/items/{id}` with a new title, location and status `CLAIMED`; then GET | 200 with the new values; GET shows status CLAIMED | Pass |
| TC-ITEM-13 | Update with invalid data | `PUT /api/items/{id}` with an empty title; then GET | 400; GET still shows the old title | Pass |
| TC-ITEM-14 | Owner deletes own report | `DELETE /api/items/{id}`; then GET | 204; GET returns 404 | Pass |
| TC-ITEM-15 | My reports | Users A and B each create one item; A calls `GET /api/items/mine` | 200, exactly A's one item | Pass |

## 4. Unauthorized access (API)

Precondition: user A has created a report.

| ID | Test case | Steps | Expected result | Status |
|---|---|---|---|---|
| TC-SEC-01 | Update without login | `PUT /api/items/{id}` with no session | 401 | Pass |
| TC-SEC-02 | Delete without login | `DELETE /api/items/{id}` with no session; then GET | 401; the item still exists | Pass |
| TC-SEC-03 | Another user updates the report | Login as user B, `PUT /api/items/{id}`; then GET | 403, message `You can only edit items that you reported`; title unchanged | Pass |
| TC-SEC-04 | Another user deletes the report | Login as user B, `DELETE /api/items/{id}`; then GET | 403; the item still exists | Pass |
| TC-SEC-05 | My reports without login | `GET /api/items/mine` with no session | 401 | Pass |
| TC-SEC-06 | CORS | Preflight `OPTIONS /api/items` from `http://localhost:5173`, then from `http://evil.example.com` | Frontend origin: 200 with allow-origin and allow-credentials headers. Other origin: 403 | Pass |

## 5. Search and filtering (API)

| ID | Test case | Steps | Expected result | Status |
|---|---|---|---|---|
| TC-SRCH-01 | Search by title | Create `Zebrawood Guitar`; `GET /api/items?keyword=zebraWOOD` | 200, exactly that item (partial match, case ignored) | Pass |
| TC-SRCH-02 | Search by description | Create an item whose description contains `quokkasticker`; search for it | Exactly that item | Pass |
| TC-SRCH-03 | Search by location | Create an item at `Xylophone Auditorium`; search `xylophone audit` | Exactly that item | Pass |
| TC-SRCH-04 | No match | Search for `no-such-item-qwertyuiop` | 200, empty list | Pass |
| TC-SRCH-05 | Filter by type | `GET /api/items?itemType=FOUND` | Every item returned has type FOUND | Pass |
| TC-SRCH-06 | Filter by category | `GET /api/items?category=documents` | Every item returned has category Documents | Pass |
| TC-SRCH-07 | Filter by status | `GET /api/items?status=CLAIMED` | Every item returned has status CLAIMED | Pass |
| TC-SRCH-08 | Keyword and all filters together | Create three similar items that differ in type and category; search with keyword + type + category + status | Exactly the one item that matches all four | Pass |
| TC-SRCH-09 | Invalid filter value | `GET /api/items?itemType=STOLEN` | 400, message `Item type must be LOST or FOUND` | Pass |
| TC-SRCH-10 | `%` is not a wildcard | `GET /api/items?keyword=%` when no item contains `%` | 200, empty list | Pass |
| TC-SRCH-11 | Older search URL | `GET /api/items/search?keyword=...` | 200, the matching item | Pass |
| TC-SRCH-12 | Statistics | `GET /api/items/stats` | 200 with numeric total, lost, found, available, claimed | Pass |

## 6. Pagination (API)

Precondition: five items containing the same made-up word exist, so the totals are exact.

| ID | Test case | Steps | Expected result | Status |
|---|---|---|---|---|
| TC-PAGE-01 | First page | `GET /api/items?keyword=...&page=0&size=2` | 200, 2 items, `totalItems` 5, `totalPages` 3, `hasNext` true, `hasPrevious` false, newest item first | Pass |
| TC-PAGE-02 | Last page | Same search with `page=2` | 1 item (the oldest), `hasNext` false, `hasPrevious` true | Pass |
| TC-PAGE-03 | Page beyond the end | Same search with `page=9` | 200, empty `items`, `totalItems` still 5 | Pass |
| TC-PAGE-04 | Defaults | `GET /api/items` with no parameters | `page` 0, `size` 12 | Pass |
| TC-PAGE-05 | Boundary values | `size=0`, `size=51`, `size=50`, `page=-1`, `page=abc` | 400, 400, 200, 400, 400 with clear messages | Pass |

## 7. Login attempt limit

| ID | Test case | Steps | Expected result | Status |
|---|---|---|---|---|
| TC-LOCK-01 | Lock after 5 failures | Log in 5 times with a wrong password, then once with the correct one | Five 401s, then 429 with a `Retry-After` header and "Too many failed login attempts..." | Pass |
| TC-LOCK-02 | 4 failures do not lock | 4 wrong passwords, then the correct one | 200 | Pass |
| TC-LOCK-03 | Success resets the count | 4 wrong, 1 correct, 4 wrong, 1 correct | The last login returns 200 | Pass |
| TC-LOCK-04 | Lock is per email | Lock user A, then log in as user B | User B gets 200 | Pass |
| TC-LOCK-05 | Lock expires (unit test with a fake clock) | Lock, move the clock 14 min 59 s, then 2 s more | Still locked, then unlocked | Pass |
| TC-LOCK-06 | Old failures are forgotten (unit) | 4 failures, wait 16 minutes, 4 more failures | Not locked | Pass |
| TC-LOCK-07 | Email case is ignored (unit) | 4 failures in lower case, 1 in upper case | Locked; message says "15 minutes" | Pass |

## 8. Item photos (API)

Precondition: user A is logged in and owns an item.

| ID | Test case | Steps | Expected result | Status |
|---|---|---|---|---|
| TC-IMG-01 | Upload and download | `POST /api/items/{id}/image` with a PNG; then `GET` the image with no session | 200 with `imageUrl`; download is 200, `image/png`, identical bytes | Pass |
| TC-IMG-02 | Item without a photo | View the item; `GET` its image | `imageUrl` null; 404 "This item has no photo" | Pass |
| TC-IMG-03 | Upload without login | Upload with no session | 401 | Pass |
| TC-IMG-04 | Another user changes the photo | User B uploads, then deletes, on A's item | 403 both times; A's photo still downloads | Pass |
| TC-IMG-05 | Fake image | Upload a text file named `virus.png` with content type `image/png` | 400 "Only JPEG, PNG or WebP images are allowed" | Pass |
| TC-IMG-06 | Empty file | Upload a 0-byte file | 400 "Please choose an image file" | Pass |
| TC-IMG-07 | Size boundary | Upload exactly 2 MB, then 2 MB + 1 byte | 200, then 400 "Image must be 2 MB or smaller" | Pass |
| TC-IMG-08 | Replace the photo | Upload twice | `imageUrl` changes; the number of stored files does not grow | Pass |
| TC-IMG-09 | Remove the photo | `DELETE /api/items/{id}/image`; then `GET` the image | `imageUrl` null; 404; the file is deleted from disk | Pass |
| TC-IMG-10 | Deleting the item deletes the file | Upload, then `DELETE /api/items/{id}` | 204; one file fewer on disk | Pass |
| TC-IMG-11 | No file in the request | Multipart request without a `file` part | 400 | Pass |

## 9. User interface (manual)

| ID | Test case | Steps | Expected result | Status |
|---|---|---|---|---|
| TC-UI-01 | Register | Open `/register`, enter name, new email, password twice, click **Create account** | Dashboard opens at the top of the page with "Account created. Welcome, Asha!" and the navigation bar shows "Hi, Asha" | Pass |
| TC-UI-02 | Register form validation | Click **Create account** with empty fields; then enter two different passwords | "Name is required", "Email is required", "Password is required"; then "Passwords do not match". Nothing is sent to the server | Pass |
| TC-UI-03 | Register with an existing email | Register with an email that already has an account, typed in capitals | "Email is already registered" is shown; the page stays on `/register` | Pass |
| TC-UI-04 | Login with wrong password | Open `/login`, enter a registered email and a wrong password | "Invalid email or password"; the page stays on `/login` | Pass |
| TC-UI-05 | Protected pages need login | While logged out, open `/report` and `/dashboard` | Redirected to `/login` with "Please log in to continue." | Pass |
| TC-UI-06 | Create a report | Open `/report`; submit empty; then fill every field and submit | Empty: "Title is required", "Description is required", "Location is required". Filled: the detail page of the new report opens with "Report submitted successfully!" | Pass |
| TC-UI-07 | Search and filters on the home page | With one LOST and one FOUND report: type `BUS`; clear; choose **Lost items**; choose **Open**; click **Reset**; click the **Keys** chip | Each step shows only matching cards; the counter says "1 item found"; a filter with no match shows "No matching items"; Reset shows everything | Pass |
| TC-UI-08 | Edit a report | Open your report, **Edit report**, change the location, set status to Claimed, **Save changes** | Detail page shows the new location and "Claimed" with "Report updated successfully." | Pass |
| TC-UI-09 | Detail page for each kind of visitor | Open the same report logged out, as another user, and as the owner | Logged out: reporter name and **Log in to contact**, no email. Other user: the email and an **Email** button, no Edit/Delete. Owner: Edit, Mark as claimed, Delete | Pass |
| TC-UI-10 | Dashboard | Log in and open `/dashboard`; click **Mark claimed** on a report | Profile shows name, email on one line, member-since date; counts match the list; the Claimed count goes up by one | Pass |
| TC-UI-11 | Delete with confirmation | On the dashboard click **Delete**, then **Cancel**; click **Delete** again, then **Delete report** | Cancel: the report stays. Confirm: the report disappears, the total goes down, "Report deleted." | Pass |
| TC-UI-12 | Edit page of someone else's report | As user B open `/items/{A's id}/edit` | "Not your report" is shown; there is no form. A direct PUT and DELETE from the same session both return 403 | Pass |
| TC-UI-13 | Logout | Click **Logout** | Home page opens with "You have been logged out."; the navigation bar shows **Login** and **Sign up** | Pass |
| TC-UI-14 | Session survives a reload | Log in, then reload the page | Still logged in | Pass |
| TC-UI-15 | Unknown report and unknown page | Open `/items/999` and `/nope` | "Report not found – Item not found with ID: 999"; "Page not found" | Pass |
| TC-UI-16 | Mobile layout | Set the browser width to 375 px and open the dashboard and a detail page | Content stacks in one column; there is no sideways scrolling | Pass |
| TC-UI-17 | Existing data after the upgrade | Start the new backend on the original `findit_db` and open the home page | The two reports that existed before are listed with the correct type and status; reporter shows "Unknown reporter" | Pass |
| TC-UI-18 | New page starts at the top | Scroll down on the home page and click a report card | The detail page opens scrolled to the top | Pass |

## 10. User interface (automated with Selenium)

Executed in headless Chrome and in Microsoft Edge. Test data is created through the API; each test uses its own new user.

| ID | Test case | Expected result | Status |
|---|---|---|---|
| TC-AUTO-01 | Register a new user | Dashboard opens with the welcome message, name, email and empty list | Pass |
| TC-AUTO-02 | Registration form validation | A message under each empty or invalid field; stays on the page | Pass |
| TC-AUTO-03 | Register with an existing email | "Email is already registered" | Pass |
| TC-AUTO-04 | Login with a wrong password | "Invalid email or password"; not logged in | Pass |
| TC-AUTO-05 | Login, reload, logout | Still logged in after reload; logout opens the home page | Pass |
| TC-AUTO-06 | Protected page | `/report` sends a visitor to login, then back to `/report` after login | Pass |
| TC-AUTO-07 | Account lock | After 5 wrong passwords the correct one shows "Too many failed login attempts. Try again in 15 minutes." | Pass |
| TC-AUTO-08 | Create a FOUND report with a photo | Detail page shows every value and the photo is really loaded | Pass |
| TC-AUTO-09 | Report form validation | Required-field messages; title of 2 characters is rejected | Pass |
| TC-AUTO-10 | Edit a report | New title, location and "Claimed" status are shown | Pass |
| TC-AUTO-11 | Delete with confirmation | Cancel keeps the report; Delete removes it and lowers the count | Pass |
| TC-AUTO-12 | Mark claimed on the dashboard | Claimed counter goes from 0 to 1 | Pass |
| TC-AUTO-13 | Detail page by role | Visitor: login button, no email. Other user: email, no owner buttons, edit URL blocked. Owner: owner buttons | Pass |
| TC-AUTO-14 | Search by keyword | Exactly the 3 matching reports (title, description, location), newest first | Pass |
| TC-AUTO-15 | Filters | Type, category and status narrow 3 → 2 → 1 → 0; Reset restores 3 | Pass |
| TC-AUTO-16 | Open a card | The matching detail page opens | Pass |
| TC-AUTO-17 | Pagination | 11 results: page 1 has 9, page 2 has 2; Previous / Next are enabled and disabled correctly | Pass |
| TC-AUTO-18 | One page only | No page buttons for a single result | Pass |

## Test design techniques used

| Technique | Where |
|---|---|
| Positive and negative testing | Every feature has a valid case and invalid cases (for example TC-AUTH-08 against TC-AUTH-09) |
| Boundary value analysis | Password length 5 against a minimum of 8 (TC-AUTH-05); title length 2 against a minimum of 3 (TC-ITEM-06); page size 0, 50, 51 (TC-PAGE-05); 4 and 5 failed logins (TC-LOCK-01, 02); 2 MB and 2 MB + 1 byte (TC-IMG-07) |
| Equivalence partitioning | Item type: valid group {LOST, FOUND}, invalid group {STOLEN} (TC-ITEM-05, TC-SRCH-09) |
| Role-based testing | The same action as anonymous visitor, another user and the owner (TC-SEC-01 to TC-SEC-04, TC-UI-09) |
| State checking after a rejected request | After a blocked update or delete, the data is read again to confirm it did not change (TC-SEC-02, TC-SEC-03, TC-ITEM-13) |
