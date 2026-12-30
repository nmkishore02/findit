# FindIt – Interview Guide

This guide explains the project in simple language so you can talk about it with confidence. Read it next to the code, not instead of it. Interviewers ask follow-up questions, and the best answer is always "let me show you where that is in the code".

## 1. The 30-second introduction

> "FindIt is a lost and found web application I built. Users register and log in, report an item they lost or found, search the reports, and contact the person who posted one. The backend is a REST API in Java 21 and Spring Boot with Spring Security and MySQL. The frontend is React. As a tester I wrote 107 test cases. I automated the API layer with JUnit and MockMvc and with a Postman collection of 136 assertions, and the UI layer with Selenium WebDriver using the Page Object Model, running in Chrome and Edge. A GitHub Actions pipeline runs all of it on every push. I documented 12 defects, including two critical security defects, and one defect that only the UI automation caught."

## 2. How one request travels through the application

Example: the user clicks **Submit report**.

1. **React** (`ItemForm.jsx`) checks the fields in the browser, then calls `api.createItem()` in `api/client.js`.
2. The **browser** sends `POST http://localhost:8080/api/items` with a JSON body and the `JSESSIONID` cookie.
3. **Spring Security** (`SecurityConfig.java`) checks the cookie. No valid session means the request stops here with **401**.
4. **Controller** (`ItemController.java`) receives the JSON as an `ItemRequest`. `@Valid` checks the rules. A broken rule means **400**.
5. **Service** (`ItemService.java`) applies the business rules, for example setting the logged-in user as the owner.
6. **Repository** (`ItemRepository.java`) saves the row. Hibernate writes the SQL `INSERT`.
7. **MySQL** stores the row in the `items` table.
8. The response travels back as JSON with **201 Created**, and React shows the new report.

This is called a **layered architecture**: Controller → Service → Repository → Database. Each layer has one job, so a bug is easier to locate.

## 3. Concepts in plain words

| Concept | Simple meaning | Where in FindIt |
|---|---|---|
| REST API | A set of URLs the frontend calls. The HTTP method says what to do: GET reads, POST creates, PUT updates, DELETE removes. | `ItemController`, `AuthController` |
| JSON | The text format used to send data between frontend and backend. | Every request and response |
| HTTP status code | A number that says how the request went. 2xx worked, 4xx the client made a mistake, 5xx the server failed. | See the table in the README |
| Entity | A Java class that represents one database table. | `User` → `app_users`, `Item` → `items` |
| JPA / Hibernate | The tool that turns Java objects into SQL so you do not write SQL by hand. | `repository` package |
| Relationship | Many items belong to one user. In the table this is the foreign key `items.user_id` pointing to `app_users.id`. | `@ManyToOne` in `Item.java` |
| DTO | A class that defines exactly what the client may send or receive, separate from the entity. It stops a client from setting fields such as the owner. | `ItemRequest`, `ItemResponse` |
| Validation | Rules on incoming data such as "title is required". | Annotations in `ItemRequest`, `RegisterRequest` |
| Authentication | Proving who you are (login). | `AuthController.login` |
| Authorization | Checking what you are allowed to do (only the owner can delete). | `ItemService.requireOwner` |
| Session | After login the server remembers you and gives the browser a `JSESSIONID` cookie. The browser sends it with every request. | Spring Security session |
| BCrypt | A one-way password hash with a random salt. The real password is never stored and cannot be read back. | `PasswordEncoder` in `SecurityConfig` |
| CORS | A browser rule. The page on port 5173 may call the API on port 8080 only because the API says that origin is trusted. | `CorsConfig` |
| React component | A reusable piece of the screen. | `ItemCard`, `ItemForm` |
| State | Data a component remembers, such as the search text. Changing it redraws the screen. | `useState` in `HomePage.jsx` |
| Context | State shared by the whole app, such as the logged-in user. | `AuthContext.jsx` |
| Protected route | A page that sends you to login if you are not logged in. | `ProtectedRoute.jsx` |
| Pagination | Sending a long list in small pages. The client asks for `page=0&size=12`; the server also returns the total so the screen can show "Page 1 of 3". | `PagedResponse`, `ItemService.search` |
| Rate limiting / lockout | Counting failed logins and blocking further tries for a while. It stops a program from guessing thousands of passwords. The status code is 429 Too Many Requests. | `LoginAttemptService` |
| Multipart upload | The request format for sending files. JSON cannot carry a file, so the photo goes in a separate `multipart/form-data` request. | `ItemController.uploadImage` |
| File signature (magic bytes) | The first bytes of a file identify its real type: a PNG always starts with `89 50 4E 47`. The server checks these and ignores the file name, which can be faked. | `ImageStorageService.detectExtension` |

### 401 and 403 are different

- **401 Unauthorized** – "I do not know who you are." You are not logged in.
- **403 Forbidden** – "I know who you are, and you may not do this." User B tries to delete user A's report.

Interviewers ask this often. FindIt has a test for each: TC-SEC-02 (401) and TC-SEC-04 (403).

## 4. Testing concepts, with the FindIt example for each

| Concept | Meaning | FindIt example |
|---|---|---|
| Test case | Steps, test data and an expected result for one check. | `docs/TEST_CASES.md` |
| Positive test | Valid input should work. | TC-AUTH-08 login with correct credentials |
| Negative test | Invalid input should be rejected cleanly. | TC-AUTH-09 wrong password gives 401 |
| Boundary value analysis | Test just inside and just outside a limit. | Title needs 3 characters, so test with 2 (TC-ITEM-06) |
| Equivalence partitioning | Group inputs that behave the same and test one from each group. | Type LOST/FOUND is one valid group; STOLEN represents the invalid group |
| API testing | Testing the backend directly, without the screen. | Postman collection |
| Integration test | Testing several layers together. | `FindItApiTests` goes through security, controller, service and database |
| Regression testing | Re-running old tests after a change to make sure nothing broke. | Run `mvnw test` and the Postman collection after every change |
| Retesting | Running the failed test again after the bug is fixed. | "Retest" line in each bug |
| Severity and priority | Severity is how bad the bug is. Priority is how soon to fix it. | BUG-011 is low severity; BUG-001 is critical |
| Test data independence | Each test creates the data it needs. | Every test registers a user with a unique email |
| Unit test | Testing one class alone, with no server or database. | `LoginAttemptServiceTest` uses a fake clock to "wait" 15 minutes instantly |
| Page Object Model | One class per screen holds its locators and actions; tests call readable methods. | `ui-tests/.../pages/LoginPage.java` |
| Explicit wait | Wait until a condition is true (up to a limit) and never use a fixed sleep. | `WebDriverWait` in `BasePage.java` |
| Locator strategy | How a test finds an element. Dedicated test ids are the most stable. | `[data-testid='login-email']` |
| Test pyramid | Many fast API tests, fewer slow UI tests. | 72 API tests run in about 20 seconds; 18 UI tests take about a minute |
| CI (continuous integration) | A server runs all tests automatically on every push. | `.github/workflows/ci.yml` |

### What makes a good bug report

Every bug in `docs/BUG_REPORT.md` has the same parts: a title that states the problem, severity and priority, steps to reproduce, **expected** result, **actual** result, and the retest. A developer should be able to reproduce the bug without asking you anything.

### How the Postman collection works

- **Variables** – `{{baseUrl}}`, `{{itemId}}`. One request saves the new item's id with `pm.collectionVariables.set("itemId", body.id)` and later requests use it. This is called **request chaining**.
- **Pre-request script** – runs before a request. The first request creates unique emails so the collection can be run again and again.
- **Tests tab** – JavaScript checks such as `pm.response.to.have.status(201)`.
- **Cookies** – Postman keeps the `JSESSIONID` cookie after login, the same way a browser does.
- **Newman** – runs the collection from the command line, which is how it would run in a CI pipeline.

## 5. Questions you are likely to get

**How is the password stored?**
As a BCrypt hash. BCrypt adds a random salt, so two users with the same password get different hashes. At login, BCrypt hashes the typed password with the stored salt and compares the results.

**Why session-based login and not JWT?**
The server keeps the session and the browser only holds a session id in an HttpOnly cookie, so JavaScript cannot read it. Logging out really ends the session on the server. JWT suits mobile apps and several services sharing one login; for one web app, sessions are simpler and safe.

**How do you stop a user from deleting someone else's report?**
Each item stores its owner. Before update or delete, `ItemService` compares the item's owner id with the logged-in user's id and throws an exception that becomes 403. The check is on the server, because anyone can skip the frontend and call the API directly.

**Why validate in both the frontend and the backend?**
The frontend check gives fast feedback. The backend check is the real protection, because requests can be sent with Postman without the frontend. TC-UI-12 shows this: the screen hides the form, and a direct PUT still gets 403.

**What happens with a duplicate email?**
The service checks first and returns 409. The `email` column also has a unique index in MySQL, which protects against two registrations at the same moment.

**How does the search work?**
`GET /api/items` takes `keyword`, `itemType`, `category` and `status`. The service builds one database query from whichever are present, joined with AND. The keyword uses a case-insensitive `LIKE` on title, description and location. The `%` and `_` characters are escaped so they are searched literally.

**Why do the tests use H2 and not MySQL?**
So they run anywhere, run fast, and never change real data. The Postman run then checks the same behaviour on real MySQL.

**What was the most important bug you found?**
BUG-001 and BUG-002. The security configuration allowed every request, and items had no owner, so anyone could delete any report without logging in. I found it by reading the security configuration, wrote tests that expect 401 and 403, and confirmed they pass after the fix.

**Which tests would you automate first?**
Login, create report and the ownership checks, because they are the highest risk and they are stable. That is why the API layer is automated first: API tests are faster and break less often than UI tests.

**How is your Selenium framework structured?**
Three packages. `pages` holds one page object per screen. `support` holds the browser factory (Chrome or Edge, headless or not, chosen with `-Dbrowser` and `-Dheadless`), unique test data, an API helper and a JUnit extension that saves a screenshot when a test fails. `tests` holds the test classes, which all extend `BaseUiTest`: a new browser before each test, closed after it.

**Why do your UI tests call the API?**
For setup only. To test "delete a report" I create the user and the report through the API in milliseconds and use the browser only for the delete screen. The tests are faster and fail for one reason. The screens for registering and creating a report have their own tests.

**How do you handle waits and flaky tests?**
No `Thread.sleep`. Every wait is an explicit wait on a condition, for example "the counter reads 3 items found". One real problem I hit: the site scrolls smoothly, and Selenium clicked while the page was still moving. I fixed it in one place, the `click` helper in `BasePage`, which first brings the element to the middle of the window.

**Did the automation find a real bug?**
Yes, BUG-012. Logging out from the dashboard opened the login page instead of the home page. Manual testing missed it because I had logged out from the home page. The test logs out from the dashboard, which is where a real user would be.

**How does the login lock work, and how did you test a 15-minute wait?**
`LoginAttemptService` counts failures per email. At 5 it stores a "locked until" time, and login returns 429 with a `Retry-After` header until then. I did not wait 15 minutes: the class takes a `Clock`, and the unit test passes a fake clock and moves it forward. The weakness, which I documented, is that someone can lock another person's account on purpose.

**How do you make file upload safe?**
Limit the size to 2 MB, accept only JPEG, PNG and WebP, decide the type from the file's first bytes and not from its name, and save it under a random name. TC-IMG-05 uploads a text file named `virus.png` and expects 400.

**What does your CI pipeline do?**
Three jobs: backend JUnit tests, frontend lint and build, then an end-to-end job that starts MySQL in a container, starts the backend and frontend, and runs Newman and Selenium. On failure it uploads the screenshots and logs.

**What would you improve next?**
Password reset by email, storing photos in cloud storage, running the UI tests in Firefox too, and a test report such as Allure.

## 6. Reading the Selenium code

Open these files in this order:

1. `ui-tests/src/test/java/com/kishore/findit/ui/pages/BasePage.java` – the shared helpers: find by test id, click, type, wait.
2. `pages/LoginPage.java` – a small page object. Notice it has no assertions; it only describes the screen.
3. `tests/AuthenticationUiTest.java` – the tests read almost like the manual test cases.
4. `support/ApiHelper.java` – test data setup through the API.
5. `support/ScreenshotOnFailure.java` – evidence when a test fails.

A test looks like this:

```java
LoginPage loginPage = new LoginPage(driver).open();
loginPage.login(email, "WrongPassword1");

assertThat(loginPage.formError()).isEqualTo("Invalid email or password");
assertThat(loginPage.isLoggedIn()).isFalse();
```

Run them with the browser visible once, so you can watch what each test does:

```powershell
.\mvnw.cmd -f ui-tests/pom.xml test "-Dheadless=false"
```

## 7. Be honest about what you did

If asked, say plainly that you used an AI assistant to help build and review the project. What matters is that you can explain every part: open each file in section 2, run the tests yourself, break something on purpose (for example change `authenticated()` to `permitAll()` in `SecurityConfig`, or rename a `data-testid` in `LoginPage.jsx`) and watch which tests fail. That exercise will teach you more than reading this guide.
