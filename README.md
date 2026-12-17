# MovieFinder

By Melvin Abibula: https://github.com/SwainTime/MovieFinder

---

A movie search web app built as a backend assessment for DEPT®. A Java/Spring Boot backend integrates the [TMDB API](https://developer.themoviedb.org/) and serves a clean REST API; a small React frontend uses it to search and browse movies. All design decisions, with the reasoning and alternatives behind them, are documented in [DECISIONS.md](DECISIONS.md).

## Features

- Search movies by title, with optional release year
- Filter by genre and minimum rating, and sort by rating or release date
- Movie details: runtime, tagline, genres, rating with vote count, IMDb link
- Clean data: TMDB's responses are mapped to the app's own DTOs (full poster URLs, genre names instead of IDs, missing values always `null`)
- Caching of TMDB responses with per-type expiry times (Caffeine)
- Parallel fetching of TMDB pages on virtual threads for filtered and sorted searches
- Consistent error handling: one JSON error format, meaningful status codes, no internal details leaked
- Security: input validation, API key kept server-side, CORS restricted to the frontend, per-IP rate limiting

## Tech stack

- Backend: Java 25, Spring Boot 4, Gradle, Spring `RestClient`, Caffeine, JUnit 5, Mockito
- Frontend: React, Vite, plain JavaScript and CSS 
- Data: [TMDB API](https://developer.themoviedb.org/)

---

## API

| Endpoint | Description |
|---|---|
| `GET /api/movies?query=...` | Search movies. Optional: `page` (1–500), `year`, `genre`, `minRating` (0–10), `sort` (`rating` or `releaseDate`) |
| `GET /api/movies/{id}` | Movie details |

With `genre`, `minRating` or `sort`, the backend filters and sorts the 100 most relevant results; `resultsLimited` in the response shows when TMDB had more.

Errors always use the same JSON format (`status`, `error`, `message`, `path`, `timestamp`) with these status codes: 400 invalid input, 404 unknown movie or path, 429 rate limit (with `Retry-After`), 502/503/504 TMDB unavailable / rate-limited / timed out, 500 unexpected errors.

Example requests are in [http/backend.http](http/backend.http).

---

## Getting Started

### Prerequisites
- JDK 25
- Node.js 20 or newer
- A **TMDB API Read Access Token**: create a free account at [themoviedb.org](https://www.themoviedb.org/), then go to *Settings → API* and request a key

### 1. Set the TMDB token

The backend reads the token from the `TMDB_API_TOKEN` environment variable (see [.env.example](.env.example)). It is never stored in the code or configuration files.

macOS / Linux:

```bash
export TMDB_API_TOKEN=your-read-access-token
```

Windows (PowerShell):

```powershell
$env:TMDB_API_TOKEN="your-read-access-token"
```

In IntelliJ, you can instead add it under *Run → Edit Configurations → Environment variables*.

---

### 2. Run the backend

```bash
cd backend
./gradlew bootRun        # Windows: gradlew.bat bootRun
```

The API runs at `http://localhost:8080`.

### 3. Run the frontend

In a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`. During development, Vite forwards all `/api` requests to the backend.
 
---

## Testing

```bash
cd backend
./gradlew test           # Windows: gradlew.bat test
```

The tests don't call the real TMDB API and don't need a token.

---

## Known limitations and future work

- Filtering and sorting cover the 100 most relevant results, not every match (see DECISIONS.md, entry 09).
- The cache and rate limits are in memory and per instance. Running several instances would call for a shared store such as Redis.
- Behind a reverse proxy, the rate limiter would need forwarded headers to see real client IPs.

---

## Attribution

Movie data and images are provided by [TMDB](https://www.themoviedb.org/). This product uses the TMDB API but is not endorsed or certified by TMDB.


