# Decision log

This file will include every decision that I have made for the project. Every point will have what was decided, why, trade-offs and other alternatives that I have considered.
 
---

## 01 - Backend: Java + Spring Boot

**Why:**
- Java is one of my strongest languages and I have worked with Java and Spring Boot before in FoodPal, a university project.
- Spring Boot has built-in support for REST endpoints, input validation and caching, which covers the basic and bonus requirements without extra frameworks.

**Trade-offs:**
- More boilerplate code and a slower startup than other options like a Node server.

**Alternatives:**
- Node.js/Express: lightweight, but I am less experienced with it.
- C#/.NET: similar features, but I have less experience.

---

## 02 - External API: TMDB

**Why:**
- TMDB is free for non-commercial use and only requires an API key.
- Its search results already include the plot summary, release date, rating, genres and poster, so one call is enough to show a useful results list.
- It also offers movie details, credits, recommendations and on what services to watch based on country.
- It has clear documentation, which makes integrating it easier.
- No daily request quota.

**Trade-offs:**
- The free API key only allows non-commercial use, a commercial product would need a separate agreement with TMDB. It also requires crediting TMDB in the app.
- The app depends on an external service, so it needs proper error handling for when TMDB is slow or unavailable.
- TMDB does not provide IMDb or Rotten Tomatoes ratings, because it uses its own rating system.

**Alternatives:**
- OMDb: search results only contain the title, year and IMDb ID, so showing plots or ratings needs an extra call per movie, and the free tier is limited to 1,000 requests per day.
- IMDb: no easily accessible free official API.

---

## 03 - Frontend: minimal React client, API calls go through the backend

**Why:**
- I have experience with React from previous projects.
- The assignment focuses on back-end skills, so the frontend only needs to be simple.
- All calls to TMDB go through my backend, so the API key never reaches the browser.
- The backend decides the format of the data the frontend receives, so the frontend does not depend on TMDB's response format and gets clean, ready-to-display data.

**Trade-offs:**
- Two applications to run instead of one.

**Alternatives:**
- JavaFX desktop client: I have used it before, but it is meant for desktop apps, while the assignment asks for a website.
- Plain HTML/JavaScript: possible, but harder to keep clean as features grow.
- React calling TMDB directly: not an option, because it would expose the API key and skip the backend.

---

## 04 - Repository structure: monorepo

**Why:**
- Changes to the API can update the backend and frontend in the same commit, so they never get out of sync.
- One commit history shows how the whole project was built.

**Trade-offs:**
- Both parts share one history, so commits need clear messages to show which part they change.

**Alternatives:**
- Polyrepo: more separation, but harder to review, run together and keep in sync for a project this small.

---

## 05 - API key management: environment variable

**Why:**
- The TMDB API key is a secret and must never end up in the repository.
- The backend reads the key from an environment variable, so it is never stored in the code or in configuration files.
- A `.env.example` file with a placeholder shows which variables are needed to run the project.
- `.env` files are listed in `.gitignore`, so a local file with the real key cannot be committed by accident.

**Trade-offs:**
- Anyone running the project has to set the environment variable first (see README).

**Alternatives:**
- Hardcoding the key in `application.properties`: not an option since it would end up in the Git history, where it stays even after being deleted.
- A secrets manager like AWS Secrets Manager: the right choice for a bigger application, but too much setup for a local demo project.
- Calling TMDB directly from the frontend: not an option, because the key would be visible to anyone in the browser.

---

## 06 - Missing values from TMDB

**Why:**
- TMDB is inconsistent: a missing `overview` or `release_date` is an empty string, while a missing `poster_path` is `null`.
- My DTOs normalize all missing values to `null`, so the frontend has one consistent way to identify missing values.
- It prevents bugs in the backend; bugs such as parsing an empty `release_date` as a date or building a poster URL from a `null` path.

**Trade-offs:**
- The frontend has to handle `null` values and figure out what to show instead.

**Alternatives:**
- Passing the values of TMDB unchanged: the frontend would have to check for both `null` and empty string and would depend on TMDB's quirks.

---

## 07 - Search endpoint: `GET /api/movies?query=...`

**Why:**
- `movies` is the collection, and query parameters filter it. This follows common REST conventions and keeps the URL structure consistent with `GET /api/movies/{id}`.
- All search options (`query`, `page`, `year` and later filters) are query parameters on the same endpoint, so adding a new filter does not need a new path.
- If `query` is missing or blank, the backend returns a 400 with a clear message instead of calling TMDB, since TMDB returns the same empty result for a blank query as for a query with no matches.

**Trade-offs:**
- Without a query, the URL looks like it should list all movies, so this behaviour has to be clearly defined and documented.

**Alternatives:**
- `GET /api/movies/search?query=...`: makes the text search more explicit, but is less consistent with treating movies as a collection.
- Returning popular movies when no query is given: a natural fit for this URL and useful for a home page, but not needed for the assignment. A possible later extension.

---

## 08 - DTO design

**Why:**
- The backend returns its own DTOs instead of TMDB's raw JSON: `MovieSummary` for search results, `MovieSearchResponse` for a page of results, and `MovieDetails` for a single movie.
- Search results and details use separate DTOs, because TMDB's search results do not contain fields like `runtime`, and the results list only needs a lightweight version of each movie.
- The search response is an object with `results`, `page`, `totalPages` and `totalResults` instead of a plain list, so the frontend can paginate and new fields can be added later without breaking it.
- The backend prepares the data for display: full poster URLs instead of paths, genre names instead of IDs, and ratings rounded to one decimal.
- The rating is `null` when a movie has no votes, so "no rating" is not shown as a rating of 0. `voteCount` is included so the frontend can tell how reliable a rating is.
- Release dates are returned as full ISO dates (`2022-03-04`); the frontend decides how to format them.
- DTOs are Java records: immutable, short, and built into the language.

**Trade-offs:**
- Showing genre names requires TMDB's genre list, which is an extra call (cached, since it rarely changes).
- Mapping TMDB's responses to my own DTOs means extra code that must be kept in sync when I use new TMDB fields.

**Alternatives:**
- Returning TMDB's JSON directly: less code, but the frontend would depend on TMDB's format and quirks.
- Lombok for the DTOs: mainly useful for mutable classes like JPA entities, which this project does not have. For immutable DTOs, records already remove the boilerplate without an extra dependency.
- Returning only the release year: simpler, but loses information that the frontend might need.

---

## 09 - Filtering and sorting in the backend

**Why:**
- TMDB's search endpoint only supports a text query, page and year. It cannot filter by genre or rating, and `/discover` can filter but cannot search by text.
- The backend therefore supports its own filters (`genre`, `minRating`) and sorting (`sort=rating` or `sort=releaseDate`) on top of TMDB's search results.
- Without filters or sorting, TMDB's pagination is passed through unchanged: one TMDB call, accurate totals.
- With filters or sorting, the backend fetches up to 5 TMDB pages (the 100 most relevant results), filters and sorts them, and paginates the result itself. Filtering a single page of 20 would give uneven or empty pages, and sorting a single page would only sort those 20 movies.
- I will first start small with a plain search, then filtering and sorting on a single page, then pooling multiple pages, fetched in parallel and cached.

**Trade-offs:**
- Filtering and sorting only cover the 100 most relevant results, not every match. This is documented in the README and visible in the response.
- Up to 5 TMDB calls per filtered request instead of 1. Caching TMDB pages and fetching them in parallel keeps this cheap and fast.

**Alternatives:**
- Filtering within a single TMDB page: simplest, but gives uneven pages and misleading sorting.
- Using `/discover` for filtering: correct pagination, but it cannot be combined with a text search.
- Fetching all result pages: complete, but up to 500 calls per request, which is far too slow and wasteful.

---

## 10 - Error handling

**Why:**
- Every error is returned in the same JSON format (`status`, `error`, `message`, `path`, `timestamp`), so the frontend can handle all errors in one way.
- Messages are safe to show to users: stack traces, TMDB's raw errors and internal details are never returned, only logged.
- A search with no matches is not an error: it returns 200 with an empty `results` list.
- Input is validated before calling TMDB, so invalid requests return a 400 without costing an external call.
- Status codes separate client errors from server errors:
  - 400 for invalid input (blank query, page outside 1-500, invalid filters or id)
  - 404 when a specific movie does not exist
  - 429 when a client sends too many requests to my API
  - 502 when TMDB fails, 503 when TMDB rate-limits me, 504 when TMDB does not respond in time
  - 500 when TMDB rejects my API key, because that is my own misconfiguration and not the user's fault
- All errors are handled in one central place (`@RestControllerAdvice`) instead of in every controller.

**Trade-offs:**
- Mapping every TMDB error to my own status codes is extra code, and new TMDB error cases need to be added explicitly.

**Alternatives:**
- Passing TMDB's errors through: less code, but it leaks internal details and confuses client and server errors (e.g. TMDB's 401 would tell the user they are not authenticated).

---

## 11 - Package structure: by feature

**Why:**
- Code is grouped by feature instead of by layer: `tmdb` (configuration, TMDB response records and client), `movie` (my endpoints, service and DTOs) and `common` (error handling and shared configuration).
- Everything related to TMDB is in one package, so replacing TMDB with another movie API would mainly affect that package.
- Related classes are next to each other, which makes the code easier to navigate.
- The base package `io.github.swaintime.moviefinder` follows the Java convention of a reversed domain, using my GitHub domain.

**Trade-offs:**
- The layers (controller, service, client) are less visible from the folder structure, so class names have to make them clear.

**Alternatives:**
- Package by layer (`controller`, `service`, `client`, `dto`): common in small projects, but spreads one feature over many packages and mixes TMDB's classes with my own.

---

## 12 - TMDB client: concrete class returning TMDB records

**Why:**
- `TmdbClient` is a concrete class that only makes HTTP calls to TMDB and returns records mirroring TMDB's JSON. The service in the `movie` package maps them to my own DTOs.
- This keeps the client small and focused, and it is enough for an app that uses a single movie API.
- The `RestClient` is configured once (base URL, authorization header, timeouts), so the client methods only describe the request itself.
- User input is passed as a URI variable (`{query}`) instead of directly into the URL template or by string concatenation, so input like `fast & furious` is fully encoded.

**Trade-offs:**
- The service depends on TMDB's records, so switching to another movie API would mean changing both the client and the mapping, not only the client.

**Alternatives:**
- An interface like `MovieProvider` that returns my own types, with a TMDB implementation that maps internally: truly swappable, but more code and not needed while there is only one provider. This is how I would design it if multiple providers were required.

---

## 13 - HTTP client: Spring RestClient

**Why:**
- `RestClient` is Spring's modern synchronous HTTP client with a simple, fluent API.
- It uses Java's built-in `HttpClient` underneath (via `JdkClientHttpRequestFactory`), so no extra HTTP library is needed.
- Connect and read timeouts are configurable, so a slow or unresponsive TMDB cannot block my server threads indefinitely.

**Trade-offs:**
- Requests are blocking: each request waits for TMDB's response. This is fine for this app, and parallel calls can still be made later with virtual threads.

**Alternatives:**
- `RestTemplate`: the older Spring HTTP client, now in maintenance mode.

---

## 14 - Mapping: a dedicated, pure mapper

**Why:**
- All conversion from TMDB records to my DTOs happens in one class, `MovieMapper`, so the data-processing rules live in one place.
- The mapper is pure: it does not call TMDB itself. The genre names are passed in as a parameter, so it can be tested without any HTTP or mocking.
- One broken field does not break a whole search: a malformed release date becomes `null` instead of throwing, and unknown genre IDs are skipped.
- Lists are never `null`: missing genres or results become empty lists, so the frontend can always loop over them. The DTOs store unmodifiable copies (`List.copyOf`), so they are fully immutable.
- An empty search returns `totalPages: 0` instead of TMDB's `1`, since there are no pages of results.

**Trade-offs:**
- The genre map has to be passed through by the caller (the service), which adds a parameter to each mapping method.

**Alternatives:**
- Mapping inside the service: fewer classes, but mixes data conversion with business logic and is harder to test in isolation.

---

## 15 - Genre names: lazy in-memory lookup

**Why:**
- TMDB's search results only contain genre IDs, so the genre list is fetched once and kept in memory as an ID-to-name map (`TmdbGenreLookup`).
- It is loaded on the first search instead of at startup, so the app can still start when TMDB is unavailable.
- Loading is thread-safe (`volatile` + `synchronized`), so concurrent first requests do not call TMDB multiple times.
- If loading fails, searches still work without genre names, the failure is logged, and the next request tries again.

**Trade-offs:**
- The genre list is never refreshed until the app restarts. TMDB's genres almost never change, and this will be replaced by a cache with an expiry time.

**Alternatives:**
- Loading genres at startup: simpler, but TMDB being down would prevent the app from starting.
- Fetching genres on every search: always up to date, but doubles the number of TMDB calls.

---

## 16 - Input validation in the controller

**Why:**
- Request parameters are validated with Bean Validation annotations directly on the controller method: `query` is required, not blank and at most 100 characters; `page` is between 1 and 500 (TMDB's limit) with a default of 1; `year` is optional and between 1874 and 2100.
- Invalid input returns a 400 before the service or TMDB is called.
- Spring MVC's built-in method validation is used, without `@Validated` on the class, because that would switch to a mechanism that turns validation errors into a 500.
- The service trims the query, so `"  batman  "` and `"batman"` are the same search (and later the same cache entry).

**Trade-offs:**
- The validation rules sit in annotations, so the limits (like 100 characters) are hardcoded rather than configurable.

**Alternatives:**
- Manual checks in the controller or service: more flexible, but repetitive and easy to forget for new parameters.
- A request object with validated fields: cleaner when there are many parameters; a good option once filters and sorting are added.

---

## 17 - Movie details endpoint and "not found" handling

**Why:**
- `GET /api/movies/{id}` returns a `MovieDetails` DTO. It is a separate, flat record instead of nesting `MovieSummary`, so the JSON stays simple for the frontend.
- The details mapping reuses the same rules as search. Genre names come directly from TMDB's details response, so no genre lookup is needed. A runtime of 0 means "unknown" and becomes `null`.
- "Not found" is handled in three layers, each with one responsibility:
  - `TmdbClient` returns `Optional.empty()` when TMDB responds with 404, because "no movie with this ID" is a normal answer, not an error.
  - `MovieService` turns an empty result into a `MovieNotFoundException`, since "movie not found" is a concept of my app, not of TMDB.
  - The exception results in a 404 for the client.
- Only TMDB's 404 is caught; other errors (like an invalid token) still throw, so they are never mistaken for "not found".
- Invalid IDs (`0`, negative numbers, non-numbers) return a 400 before TMDB is called.

**Trade-offs:**
- `MovieDetails` repeats most fields of `MovieSummary`, so a field shown in both places has to be added to both records.
- The not-found case passes through three layers, which is more code to follow than handling it in one place, although each step is simple.

**Alternatives:**
- Letting TMDB's 404 exception reach the controller: it would be returned as a 500, which is wrong, since the movie simply does not exist.
- Throwing `MovieNotFoundException` directly in the client: fewer steps, but it would make the TMDB package depend on my app's concepts which should be avoided since it would create a circular dependency.
- Returning `null` from the client: works, but `Optional` makes the "may be missing" case visible in the method signature, so callers are forced to deal with it.

---

## 18 - Translating TMDB failures into TmdbException

**Why:**
- `TmdbClient` translates every failure from `RestClient` into one exception, `TmdbException`, with a reason: `TIMEOUT`, `RATE_LIMITED`, `AUTHENTICATION_FAILED` or `UNAVAILABLE`.
- The rest of the app only knows that "TMDB failed, and why", not which HTTP library is used. Changing the HTTP client would only affect the `tmdb` package.
- The translation is written once (a shared `execute` helper), not repeated in every client method. The original exception is kept as the cause, so the logs still show all details.
- Timeouts and network failures are told apart: a timeout becomes a 504, a connection failure a 502.
- The central handler maps each reason to a status code and a safe, generic message. An invalid token is logged as an error, since it needs a fix, while temporary TMDB problems are logged as warnings.
- Unknown paths (404) and unsupported HTTP methods (405) have their own handlers, so the catch-all handler does not turn them into 500s.

**Trade-offs:**
- A new kind of TMDB failure has to be added to both the translation and the handler.

**Alternatives:**
- Handling `RestClient` exceptions directly in the central handler: less code, but the whole app would depend on the HTTP library used for TMDB.
- A separate exception class per failure type: more explicit, but four classes for what is one concept with different reasons.

---

## 19 - Caching TMDB responses with Caffeine

**Why:**
- TMDB responses are cached in memory with `@Cacheable` and Caffeine, which adds expiry times and size limits.
- Caching happens at the TMDB client, not the service: the cache stores TMDB's responses per request (query, page and year for search; the ID for details). This way, changing filters or sorting later can reuse the same cached TMDB pages instead of calling TMDB again.
- Each type of data has its own expiry time, based on how often it changes: genres 24 hours, movie details 1 hour, search results 10 minutes. Each cache is limited to a maximum number of entries, so memory use stays bounded.
- Failures are never cached, so a TMDB outage is retried on the next request. "Movie not found" is not cached either, so newly added movies appear immediately.
- `sync = true` ensures that when many users request the same uncached data at the same time, only one request goes to TMDB.
- The query is trimmed and lowercased before searching, so "Batman" and "batman" share one cache entry; TMDB's search is case-insensitive anyway.
- This replaces the manual in-memory genre lookup from entry 15: the genre list is now cached like other TMDB data, and the lookup only builds the ID-to-name map. Graceful degradation stays the same.

**Trade-offs:**
- The cache is in memory, so it is lost on restart and not shared if the app runs on several servers.

**Alternatives:**
- Spring's default cache (`ConcurrentHashMap`): no setup, but no expiry and no size limit, so it would grow forever and serve stale data.
- Redis: a shared cache that survives restarts and works across multiple servers, but needs a separate service to run. The right choice once the app runs on more than one instance.
- Caching the service's final DTOs: would need a separate entry for every filter and sort combination of the same TMDB data.

---

## 20 - Filtering and sorting: implementation

**Why:**
- The filter and sort parameters (`genre`, `minRating`, `sort`) are validated in the controller like the other parameters and bundled with the search parameters into a `SearchCriteria` record, so the service does not take six separate arguments that are easy to mix up.
- `sort` is an enum (`RATING`, `RELEASE_DATE`) with a converter, so the URL can use friendly, case-insensitive values (`sort=releaseDate`) and an unknown value returns a 400 through the existing error handling.
- Genres are filtered by name, case-insensitively (`genre=action`), which is friendlier than TMDB's numeric IDs. An unknown genre returns empty results, like any search without matches.
- `minRating` excludes unrated movies, since they cannot meet a minimum rating.
- Sorting by rating puts unrated movies last and breaks ties by vote count, so a rating based on many votes ranks above the same rating based on a few. Sorting by release date puts movies without a date last.
- Sorting is stable, so ties keep TMDB's relevance order.
- The filtering and sorting logic is a separate, class `MovieFilter` working on my own DTOs, so it can be tested without TMDB.
- When pooling pages, duplicate movies (which can appear on two TMDB pages when the ordering shifts) are removed, keeping the first occurrence.
- The response includes `resultsLimited`, which is `true` when filters or sorting only covered the first 5 TMDB pages while more results exist.

**Trade-offs:**
- Filtered and sorted results only cover the 100 most relevant TMDB results.
- Genre filtering by name depends on TMDB's English genre names.

**Alternatives:**
- Binding the parameters directly into a request object: cleaner, but binding and validation errors would use different exception types than the error handling covers.
- Using `/discover` when only filters are given: correct pagination over all results, but a second code path with different behaviour.

---

## 21 - Parallel fetching of TMDB pages with virtual threads

**Why:**
- When pooling, page 1 is fetched first (to learn how many pages exist), then the remaining pages are fetched in parallel, so an uncached filtered search takes about two TMDB round trips instead of five.
- Each page request runs on its own virtual thread. Virtual threads are cheap, so blocking code with `RestClient` stays simple and efficient without switching to a reactive client.
- The executor is used with try-with-resources, so all threads are finished before the method returns and none can leak.
- Results are collected in page order, so TMDB's relevance order is kept even when a later page finishes first.
- Exceptions from the threads are unwrapped, so a `TmdbException` (e.g. a timeout) still results in the right status code.

**Trade-offs:**
- Up to 4 TMDB calls run at the same time per uncached filtered search; still far below TMDB's rate limit, and cached pages cost nothing.
- If one page fails, the other requests still finish before the error is returned.

**Alternatives:**
- Fetching pages one after another: simpler, but about five times slower for uncached filtered searches.

---

## 22 - CORS as the first servlet filter

**Why:**
- Only the frontend's origin may read API responses in a browser. Other origins are rejected with a 403.
- Only `GET` is allowed, since the API only reads data. Browsers may cache the preflight answer for an hour.
- CORS runs as a servlet filter before everything else, including the rate limiter. This way, even a 429 from the rate limiter carries the CORS headers, so the frontend can read it instead of seeing a CORS error.

**Trade-offs:**

**Alternatives:**
- `WebMvcConfigurer.addCorsMappings`: the common setup, but it adds the CORS headers inside Spring MVC, so responses from earlier filters (like a 429) would not have them.
- Allowing all origins (`*`): simplest, but any website could then use the API from its visitors' browsers.

---

## 23 - Rate limiting per IP with a token bucket

**Why:**
- Each IP address may make 30 requests per minute, with bursts up to 30. This protects my server and my TMDB quota from scripts hammering the API, while normal searching and paging are not affected.
- The token bucket algorithm allows short bursts but limits the average rate. Tokens are refilled lazily when a request arrives, so there are no background threads.
- Over the limit, the API returns a 429 with the usual error JSON and a `Retry-After` header saying how many seconds to wait.
- It runs as a servlet filter after CORS, so rejected requests never reach the controllers, services or TMDB.
- Buckets are stored in a Caffeine cache: buckets of idle IPs are removed after one refill period, and the number of buckets is capped, so many different IPs cannot fill the memory.
- CORS preflight requests are not counted, since browsers send them automatically.
- Time is measured with `System.nanoTime()`, which only moves forward, unlike the wall clock. It is passed in from outside, so the tests can control time without sleeping.

**Trade-offs:**
- Limits are per server instance and kept in memory; with several instances, each would have its own limits.

**Alternatives:**
- Bucket4j: a well-tested library with the same algorithm, and the better choice for limits shared across multiple servers. For a single server, my own implementation is about 30 lines and needs no extra dependency.
- A fixed window (e.g. a counter reset every minute): simpler, but allows twice the limit around the window boundary.
 
