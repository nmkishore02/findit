# FindIt – Lost and Found Web Application

FindIt lets people report items they have **lost** or **found**, search the reports, and contact the person who made a report.

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Security (session-based login), Spring Data JPA |
| Frontend | React 19, React Router, plain CSS, Vite |
| Database | MySQL 8 |
| API testing | JUnit + MockMvc (72 automated tests), Postman / Newman (77 requests, 136 assertions) |
| UI testing | Selenium WebDriver 4 + JUnit, Page Object Model (18 tests, Chrome and Edge) |
| CI | GitHub Actions |

## Features

- **Accounts** – register, log in, log out, view your profile. Passwords are stored as BCrypt hashes.
- **Reports** – create a lost or found report, view all reports, view one report, edit it, delete it, mark it as claimed.
- **Search and filters** – search by title, description or location, and filter by type, category and status. All of them can be combined.
- **Photos** – add a JPEG, PNG or WebP photo (up to 2 MB) to a report, replace it or remove it.
- **Pagination** – the list is loaded one page at a time, with Previous / Next buttons.
- **Dashboard** – your profile, your counts, and your own reports with Edit / Mark claimed / Delete.
- **Security** – you must be logged in to create a report, and only the person who created a report can edit or delete it. Contact emails are shown only to logged-in users. After 5 wrong passwords an email is locked for 15 minutes.

## Screenshots

The data shown is sample data.

| Browse and search | Item detail (owner view) |
|---|---|
| ![Home page with search, filters and item cards](docs/screenshots/01-home.png) | ![Item detail page with photo and owner actions](docs/screenshots/04-item-detail.png) |

| Dashboard | Report an item |
|---|---|
| ![Dashboard with profile, counters and my reports](docs/screenshots/06-dashboard.png) | ![Report form](docs/screenshots/05-report-form.png) |

| Login | Register | Mobile |
|---|---|---|
| ![Login page](docs/screenshots/02-login.png) | ![Register page](docs/screenshots/03-register.png) | ![Home page on a phone-sized screen](docs/screenshots/07-mobile.png) |

## Project structure

```
findit/
├── pom.xml                         Maven build file (backend dependencies)
├── src/main/java/com/kishore/findit/
│   ├── FinditApplication.java      Starts the backend
│   ├── config/                     SecurityConfig (who can call what), CorsConfig
│   ├── controller/                 REST endpoints + GlobalExceptionHandler (error JSON)
│   ├── service/                    Business rules (UserService, ItemService)
│   ├── repository/                 Database access (Spring Data JPA)
│   ├── model/                      Database tables as Java classes (User, Item)
│   ├── dto/                        Request and response shapes
│   ├── security/                   Login lookup + 401 / 403 JSON responses
│   └── exception/                  Custom exceptions
├── src/main/resources/
│   ├── application.properties              Settings (no passwords)
│   └── application-local.properties.example   Template for your DB password
├── src/test/                       Automated API tests (run on in-memory H2)
├── frontend/                       React app
│   └── src/
│       ├── api/client.js           All calls to the backend
│       ├── context/                AuthContext (who is logged in), FlashContext (messages)
│       ├── components/             Navbar, ItemCard, ItemForm, ConfirmDialog, ...
│       └── pages/                  Home, Login, Register, ItemDetail, Report, Edit, Dashboard
├── ui-tests/                       Selenium UI tests (a separate Maven project)
│   └── src/test/java/.../ui/
│       ├── pages/                  Page objects: one class per screen
│       ├── support/                Browser setup, test data, API helper, screenshots
│       └── tests/                  The test classes
├── postman/                        Postman collection and sample upload files
├── .github/workflows/ci.yml        Runs all tests on every push (GitHub Actions)
├── uploads/                        Item photos (created at run time, not in Git)
└── docs/                           Test cases, bug report, interview guide
```

## Prerequisites

- Java 21 (`java -version`)
- Node.js 20 or newer (`node -v`)
- MySQL 8 running on `localhost:3306`

Maven does not need to be installed; the project includes the Maven wrapper (`mvnw`).

## Setup

### 1. Database password

Copy the example file and put in your own MySQL username and password:

```powershell
Copy-Item src\main\resources\application-local.properties.example src\main\resources\application-local.properties
```

`application-local.properties` is listed in `.gitignore`, so your password is never uploaded to GitHub.
The database `findit_db` and its tables are created automatically the first time the backend starts.

### 2. Run the backend (terminal 1, from the project root)

```powershell
.\mvnw.cmd spring-boot:run
```

The API is ready when you see `Started FinditApplication`. Check it at <http://localhost:8080/api/health>.

### 3. Run the frontend (terminal 2)

```powershell
cd frontend
```

```powershell
npm install
```

```powershell
npm run dev
```

Open <http://localhost:5173>.

## REST API

Base URL: `http://localhost:8080`

| Method | URL | Login needed | Purpose | Success |
|---|---|---|---|---|
| GET | `/api/health` | No | Is the backend running? | 200 |
| POST | `/api/auth/register` | No | Create an account | 201 |
| POST | `/api/auth/login` | No | Log in (sets the `JSESSIONID` cookie) | 200 |
| POST | `/api/auth/logout` | No | Log out | 200 |
| GET | `/api/auth/me` | Yes | Current user's profile | 200 |
| GET | `/api/items` | No | One page of reports. Optional: `keyword`, `itemType`, `category`, `status`, `page` (starts at 0), `size` (1–50, default 12) | 200 |
| GET | `/api/items/search?keyword=` | No | Keyword search only | 200 |
| GET | `/api/items/{id}` | No | One report | 200 |
| GET | `/api/items/stats` | No | Counts for the home page | 200 |
| GET | `/api/items/categories` | No | Allowed categories | 200 |
| GET | `/api/items/mine` | Yes | The logged-in user's reports | 200 |
| POST | `/api/items` | Yes | Create a report | 201 |
| PUT | `/api/items/{id}` | Yes, owner only | Update a report | 200 |
| DELETE | `/api/items/{id}` | Yes, owner only | Delete a report (and its photo) | 204 |
| GET | `/api/items/{id}/image` | No | The report's photo | 200 |
| POST | `/api/items/{id}/image` | Yes, owner only | Upload or replace the photo. Form-data field `file` | 200 |
| DELETE | `/api/items/{id}/image` | Yes, owner only | Remove the photo | 200 |

Allowed values: `itemType` = `LOST`, `FOUND` · `status` = `AVAILABLE`, `CLAIMED` · `category` = `Electronics`, `Accessories`, `Documents`, `Clothing`, `Keys`, `Bags`, `Other`.

### List format

`GET /api/items` returns a page object:

```json
{
  "items": [ { "id": 7, "title": "Black wallet", "imageUrl": "/api/items/7/image?v=3f2a9c1e" } ],
  "page": 0,
  "size": 12,
  "totalItems": 31,
  "totalPages": 3,
  "hasNext": true,
  "hasPrevious": false
}
```

### Error format

Every error uses the same JSON shape:

```json
{
  "timestamp": "2026-12-30T14:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "Title is required",
  "path": "/api/items",
  "fieldErrors": { "title": "Title is required" }
}
```

| Status | Meaning in FindIt |
|---|---|
| 400 | Invalid input (validation failed, bad JSON, bad filter value) |
| 401 | Not logged in, or wrong email / password |
| 403 | Logged in, but the report belongs to someone else |
| 404 | Report or URL does not exist |
| 409 | Email is already registered |
| 413 | Uploaded file is larger than the server accepts |
| 429 | Too many failed logins; the `Retry-After` header says how many seconds to wait |

## Testing

### Automated backend tests (JUnit + MockMvc)

```powershell
.\mvnw.cmd test
```

These use an in-memory H2 database, so MySQL does not have to be running and your real data is never touched.

### Postman

1. Start the backend.
2. In Postman choose **Import** and select `postman/FindIt.postman_collection.json`.
3. Open the collection, click **Run**, keep the order, and run it.

Or from the command line:

```powershell
npx newman run postman/FindIt.postman_collection.json
```

Run it from the project root so the sample photo in `postman/` is found. Each run creates its own users with unique emails and deletes the reports it created. The test users stay in the database.

In the Postman app, file fields do not keep their path after import: open the three upload requests and choose `postman/sample-photo.png` (or `postman/not-an-image.png` for the rejected-file request) in the Body tab.

### UI tests (Selenium)

Start the backend and the frontend first, then from the project root:

```powershell
.\mvnw.cmd -f ui-tests/pom.xml test
```

| Option | Effect |
|---|---|
| `-Dbrowser=edge` | Use Microsoft Edge (default is Chrome) |
| `-Dheadless=false` | Show the browser window while the tests run |
| `-DbaseUrl=...` / `-DapiUrl=...` | Frontend and backend addresses |

The browser driver is downloaded automatically by Selenium. When a test fails, a screenshot is saved in `ui-tests/target/screenshots`. The tests create users and reports in whichever database the backend is using; to keep your own data clean, point the backend at a separate database first:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/findit_test?createDatabaseIfNotExist=true"; .\mvnw.cmd spring-boot:run
```

### Continuous integration

`.github/workflows/ci.yml` runs on every push and pull request: the JUnit tests, the frontend lint and build, then the Postman collection and the Selenium tests against a temporary MySQL. Results are on the repository's **Actions** tab.

### Documents

- [docs/TEST_CASES.md](docs/TEST_CASES.md) – functional test cases with results
- [docs/BUG_REPORT.md](docs/BUG_REPORT.md) – defects found and how they were fixed
- [docs/INTERVIEW_GUIDE.md](docs/INTERVIEW_GUIDE.md) – how the project works, in simple language

## Known limitations

- Reports created before ownership was added have no owner, so nobody can edit or delete them through the app.
- Photos are stored in the `uploads` folder on the server's disk, and failed-login counts are kept in memory. Both suit one server; several servers would need shared storage.
- The login lock is per email, so someone who knows your email can lock your account for 15 minutes by typing wrong passwords.
- CSRF tokens are not used. The API accepts JSON only, CORS allows only the FindIt frontend, and the session cookie is `SameSite=Lax`.
- No password reset or email verification.
- When you are not logged in, the browser console shows one `401` for `/api/auth/me`. That is the session check and is expected.

## Publishing to GitHub

```powershell
git init
```

```powershell
git add .
```

```powershell
git status
```

Check that `application-local.properties` and `node_modules` are **not** in the list, then:

```powershell
git commit -m "FindIt lost and found application"
```

```powershell
git branch -M main
```

Create an empty repository on GitHub, then connect and push (replace the URL with yours):

```powershell
git remote add origin https://github.com/YOUR_USERNAME/findit.git
```

```powershell
git push -u origin main
```
