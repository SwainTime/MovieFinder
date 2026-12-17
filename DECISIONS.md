# Decision log

This is where I write down the decisions I made while building MovieFinder: what I picked, why, what it costs, and what else I considered. Entries are in the order I made them, so some later ones replace earlier ones.
 
---

## 01 - Backend: Java + Spring Boot

I went with Java and Spring Boot mostly because it's what I know best. I used Spring Boot before in FoodPal, a team project at university, and Java is one of my strongest languages. Spring Boot also already has REST endpoints, validation and caching built in, which covers everything the assignment asks for, including the bonus parts.

**Trade-offs:** more boilerplate and a slower startup than something like a Node server.

**Alternatives:**
- Node.js/Express: lighter, but I've used it much less.
- C#/.NET: pretty much the same feature set, and I know it less well.

---

## 02 - External API: TMDB

I compared TMDB and OMDb. TMDB won mainly because its search results already contain almost everything I need for the results list: plot, release date, rating, genre IDs and poster. With OMDb, a search only gives you the title, year and IMDb ID, so I'd need an extra call for every movie just to show a plot. OMDb's free tier is also capped at 1,000 requests a day, while TMDB has no daily quota.

TMDB also has endpoints for details, credits, recommendations and where to stream a movie in each country, which I might use later. The documentation is clear, which made integrating it easier.

**Trade-offs:**
- If TMDB is slow or down, so is my app, so error handling matters.
- No IMDb or Rotten Tomatoes ratings, only TMDB's own.

**Alternatives:** OMDB which I have already talked about. IMDb doesn't have a free official API that's easy to get.
 
---

## 03 - Frontend: a small React client that only talks to my backend

The assignment is about the backend, so the frontend just has to be simple. I picked React because I've used it before.

The frontend never calls TMDB directly. Everything goes through my backend, for two reasons: the API key stays on the server, and the backend decides what the data looks like. If TMDB changes something, only the backend has to change.

**Trade-offs:** two apps to run instead of one.

**Alternatives:**
- JavaFX: I've used it, but it's for desktop apps and the assignment asks for a website.
- Plain HTML/JS: would work, but gets messy as features are added.
- React calling TMDB directly: not an option, since it would expose the key and skip the backend completely.

---

## 04 - Monorepo

Backend and frontend are in one repo. When I change the API, I can update both sides in one commit, and the history shows how the whole thing was built. For a project this small, two repos would just make it harder to run and review.

The downside is that both parts share one history, so I try to make commit messages say which part they touch.
 
---

## 05 - API key in an environment variable

The TMDB key must never end up in the repo. The backend reads it from an environment variable, `.env` is in `.gitignore`, and `.env.example` shows which variables you need (setup is in the README).

I didn't put it in `application.properties`, because once a key is committed it stays in the Git history even if you delete it later. A secrets manager like AWS Secrets Manager would be the proper solution in production, but it's way too much setup for a local demo.
 
---

## 06 - Missing values from TMDB

TMDB isn't consistent about missing data: a missing `overview` or `release_date` comes back as an empty string, but a missing `poster_path` is `null`.

I noticed this through exploring the TMDB API through GET requests

My DTOs turn all missing values into `null`, so the frontend only has one case to check. It also prevents bugs in the backend itself, like trying to parse `""` as a date or building a poster URL from `null`.

The frontend still has to decide what to show when something is `null`, but that's a UI decision anyway.
 
---

## 07 - Search endpoint: `GET /api/movies?query=...`

I treated `movies` as a collection and the search options as filters on it, which matches `GET /api/movies/{id}` for a single movie. New filters (`page`, `year`, and later `genre` etc.) are just more query parameters, no new paths.

One thing I had to decide: what happens without a `query`? The URL kind of looks like it should list all movies. TMDB returns the same empty result for a blank query as for one with no matches, so passing it through would be confusing. Instead I return a 400 with a clear message.

I also considered `/api/movies/search?query=...`, which is more explicit but less consistent. Showing popular movies when there's no query would be nice for a home page, so maybe later.
 
---

## 08 - DTO design

I return my own DTOs instead of TMDB's raw JSON:
- `MovieSummary` for one search result
- `MovieSearchResponse` for a page of results
- `MovieDetails` for a single movie

Search results and details are separate because TMDB's search results don't include things like `runtime`, and the list only needs a light version of each movie anyway.

The search response is an object (`results`, `page`, `totalPages`, `totalResults`) and not a plain list, so the frontend can paginate and I can add fields later without breaking anything.

The backend does the display prep: full poster URLs instead of paths, genre names instead of IDs, ratings rounded to one decimal. A movie with zero votes gets a `null` rating instead of 0, because 0 would look like a terrible movie. I also include `voteCount`, since a 9.0 from 3 votes means a lot less than a 9.0 from 30,000. Dates are full ISO dates (`2022-03-04`) and the frontend formats them.

The DTOs are Java records. I thought about Lombok, but it mostly helps with mutable classes like JPA entities, and I don't have any. Records already remove the boilerplate.

**Trade-offs:** genre names need TMDB's genre list, which is an extra call, and the mapping code has to be updated whenever I start using a new TMDB field.

---

## 09 - Filtering and sorting in the backend

TMDB's search endpoint only takes a text query, page and year. It can't filter by genre or rating. `/discover` can filter, but can't search by text. So there's no TMDB endpoint that does both.

I built it in steps. First plain search. Then filtering and sorting on a single page of 20, which didn't work well: filtering one page gives you pages with 3 results or 0, and "sort by rating" only sorts those 20 movies, not the actual best-rated matches.

So now:
- Without filters or sorting, TMDB's pagination is passed through as-is: one call, accurate totals.
- With filters or sorting, the backend fetches up to 5 TMDB pages (the 100 most relevant results), filters and sorts those, and paginates the result itself.

Fetching every page would be complete, but for a broad query that's up to 500 calls per request, which isn't reasonable.

**Trade-offs:** filtered results only cover the top 100 matches. This is in the README and in the response. Also up to 5 TMDB calls instead of 1, but caching and parallel fetching make that cheap.
 
---

## 10 - Error handling

All errors use the same JSON format (`status`, `error`, `message`, `path`, `timestamp`), so the frontend can handle them in one place. They're all produced in one `@RestControllerAdvice`.

Messages are safe to show to users. Stack traces and TMDB's raw errors only go to the logs.

Status codes:
- 400: invalid input (blank query, page outside 1-500, bad filters or id). Checked before calling TMDB, so it doesn't cost a call.
- 404: the movie doesn't exist
- 429: a client is sending too many requests (see 23)
- 502: TMDB failed, 503: TMDB is rate-limiting me, 504: TMDB took too long
- 500: TMDB rejected my API key. That's my own config mistake, not the user's fault.

A search with no matches isn't an error, it's a 200 with an empty `results` list.

I didn't want to just pass TMDB's errors through. Besides leaking internals, it would mix up client and server errors. For example, TMDB's 401 would tell the user *they* aren't authenticated, when actually my key is wrong.

The cost is extra mapping code, and new TMDB error cases have to be added by hand.
 
---

## 11 - Packages by feature

The code is split by feature, not by layer:
- `tmdb`: config, TMDB response records and the client
- `movie`: my endpoints, service and DTOs
- `common`: error handling and shared config

The main reason is that everything TMDB-specific is in one place, so swapping TMDB for another API would mostly touch one package. Related classes are also next to each other, which is easier to navigate than jumping between `controller/`, `service/` and `dto/`.

The downside is that you can't see the layers from the folders, so class names have to make them clear.

The base package `io.github.swaintime.moviefinder` is the usual reversed domain, using my GitHub.
 
---

## 12 - TMDB client: a concrete class returning TMDB records

`TmdbClient` only makes HTTP calls and returns records that mirror TMDB's JSON. The service maps them to my DTOs. The `RestClient` is configured once (base URL, auth header, timeouts), so each method only describes its own request.

User input goes in as a URI variable, not glued into the URL, so something like `fast & furious` gets encoded properly.

I considered a `MovieProvider` interface that returns my own types, with TMDB as one implementation, so like an adapter around TMDB. That's what I'd do if I needed multiple providers, but with just one it's extra code for nothing. The cost is that the service knows TMDB's record types, so switching APIs would mean changing the mapping too.
 
---

## 13 - HTTP client: Spring RestClient

`RestClient` is Spring's newer synchronous client, with a simple fluent API. It runs on Java's built-in `HttpClient`, so no extra library is needed. I set connect and read timeouts, so a hanging TMDB can't block my server threads forever.

Requests are blocking, which is fine here. When I needed parallel calls later, I used virtual threads.

---

## 14 - A separate, pure mapper

All conversion from TMDB records to DTOs is in `MovieMapper`. It doesn't call TMDB itself: the genre names are passed in, so I can test it without HTTP or mocks.

Some rules it follows:
- One broken field shouldn't break the whole search. A malformed date becomes `null` instead of throwing, and unknown genre IDs are skipped.
- Lists are never `null`, only empty, so the frontend can always loop over them. They're stored with `List.copyOf`, so the DTOs are fully immutable.
- An empty search returns `totalPages: 0`. TMDB says `1`, but there aren't any pages.

The only real cost is that the service has to pass the genre map into every mapping call. Mapping inside the service would mean fewer classes, but it would be harder to test.
 
---

## 15 - Genre names: lazy in-memory lookup (replaced by 19)

Search results only have genre IDs, so I fetch TMDB's genre list once and keep an ID-to-name map in `TmdbGenreLookup`.

It loads on the first search, not at startup, so the app still starts if TMDB is down. Loading uses `volatile` + `synchronized`, so several first requests at the same time don't all call TMDB. If loading fails, searches still work, just without genre names, and the next request tries again.

This version never refreshed the list until a restart. Genres almost never change, but in 19 I replaced it with a proper cache with an expiry time.
 
---

## 16 - Input validation in the controller

Parameters are validated with Bean Validation annotations on the controller method: `query` is required, not blank and at most 100 characters; `page` is 1-500 (TMDB's limit), default 1; `year` is optional, 1874-2100. Invalid input gets a 400 before anything else runs.

The service trims the query, so `"  batman  "` and `"batman"` are the same search.

The limits are hardcoded in the annotations, so they're not configurable.
 
---

## 17 - Movie details

`GET /api/movies/{id}` returns `MovieDetails`. I made it a flat record instead of nesting `MovieSummary`, so the JSON is simpler for the frontend. It follows the same mapping rules as search, genre names come straight from TMDB's details response, and a runtime of 0 becomes `null`.

The downside is that `MovieDetails` repeats most of `MovieSummary`'s fields, so a shared field has to be added to both.
 
---

## 18 - TmdbException

`TmdbClient` turns every `RestClient` failure into one `TmdbException` with a reason: `TIMEOUT`, `RATE_LIMITED`, `AUTHENTICATION_FAILED` or `UNAVAILABLE`. The translation is in one shared `execute` helper, and the original exception is kept as the cause for the logs.

This way the rest of the app only knows "TMDB failed, and why", not which HTTP library I use.

Timeouts and connection failures are separated (504 vs 502). An invalid token is logged as an error, because I need to fix something, while temporary TMDB problems are only warnings.

I also added handlers for unknown paths (404) and wrong HTTP methods (405), because otherwise the catch-all handler would turn them into 500s.

I went with one exception with a reason instead of four separate classes, since it's really one thing ("TMDB failed") with different causes. Adding a new failure type means updating both the client and the handler.
 
---

## 19 - Caching with Caffeine

TMDB responses are cached in memory with `@Cacheable` and Caffeine, mainly because Caffeine has expiry times and size limits. Spring's default `ConcurrentHashMap` cache has neither, so it would grow forever and serve stale data.

I cache at the client, not the service. The cache stores TMDB's raw responses (query + page + year for search, ID for details), so changing filters or sorting reuses the same TMDB pages. If I cached the final DTOs, every filter and sort combination would need its own entry.

Expiry depends on how often the data changes: genres 24 hours, details 1 hour, search 10 minutes. Each cache has a max size.

Some details:
- Failures aren't cached, so a TMDB outage is retried on the next request.
- "Not found" isn't cached either, so newly added movies show up right away.
- The query is trimmed and lowercased first, so "Batman" and "batman" share an entry. TMDB's search is case-insensitive anyway.

This also replaced the lookup from 15: the genre list is now just another cached TMDB response, and `TmdbGenreLookup` only builds the map. If loading fails, searches still work without genre names, same as before.

The cache is lost on restart and isn't shared between servers. If the app ever ran on several instances, I'd switch to Redis.
 
---

## 20 - Filtering and sorting: implementation

The new parameters (`genre`, `minRating`, `sort`) are validated in the controller like the rest, then bundled with the search parameters into a `SearchCriteria` record. Otherwise the service would take six arguments, which are easy to pass in the wrong order.

Binding them straight into a request object would be cleaner, but then binding and validation errors come out as different exception types than the ones my error handler covers.

Some choices:
- `sort` is an enum (`RATING`, `RELEASE_DATE`) with a converter, so the URL can say `sort=releaseDate` in any case, and an unknown value is a 400.
- `genre` is matched by name, case-insensitively (`genre=action`). Nicer than numeric IDs, but it depends on TMDB's English names. An unknown genre just gives no results.
- `minRating` excludes unrated movies, since they can't meet a minimum.
- Sorting by rating puts unrated movies last and breaks ties by vote count. Sorting by date puts movies without a date last. Sorting is stable, so ties keep TMDB's relevance order.
- When pooling pages, the same movie can show up on two pages if TMDB's order shifts between requests, so I remove duplicates and keep the first one.
- The response has `resultsLimited: true` when filtering or sorting only covered the first 5 pages and there were more.

The logic itself is in `MovieFilter`, which only works on my DTOs, so I can test it without TMDB.
 
---

## 21 - Fetching pages in parallel with virtual threads

When pooling, I fetch page 1 first to see how many pages there are, then the rest in parallel. An uncached filtered search now takes about two TMDB round trips instead of five.

Each page request runs on its own virtual thread. Virtual threads are cheap, so I could keep the simple blocking `RestClient` code instead of switching to a reactive client.

- The executor is in a try-with-resources block, so every thread is done before the method returns.
- Results are collected in page order, so relevance order is kept even if page 4 finishes before page 2.
- Exceptions from the threads are unwrapped, so a `TmdbException` still gets the right status code instead of a generic 500.

That's up to 4 TMDB calls at once per uncached filtered search, far below TMDB's rate limit. One small downside: if one page fails, the others still finish before the error is returned.
 
---

## 22 - CORS as the first filter

Only the frontend's origin can read API responses in a browser; other origins get a 403. Only `GET` is allowed, since the API only reads data, and browsers can cache the preflight for an hour.

The usual setup is `WebMvcConfigurer.addCorsMappings`, but that adds the CORS headers inside Spring MVC, so responses from earlier filters don't get them. That matters for the rate limiter (23): a 429 without CORS headers shows up in the browser as a CORS error, and the frontend can't read the actual error. So CORS runs as a servlet filter before everything else.

Allowing all origins (`*`) would be simpler, but then any website could use my API from its visitors' browsers.
 
---

## 23 - Rate limiting per IP with a token bucket

Each IP gets 30 requests per minute, with bursts of up to 30. Normal searching and paging never get close, but a script hammering the API gets stopped before it can use up my TMDB rate limit.

I used a token bucket because it allows short bursts but limits the average rate. A fixed window (a counter that resets every minute) is simpler, but allows up to twice the limit around the reset.

How it works:
- Tokens are refilled lazily when a request comes in, so there are no background threads.
- Over the limit, you get a 429 with the usual error JSON and a `Retry-After` header.
- It's a servlet filter right after CORS, so rejected requests never reach the controllers or TMDB.
- Buckets live in a Caffeine cache. Idle IPs are dropped after one refill period, and the total is capped, so lots of different IPs can't fill up memory.
- CORS preflight requests don't count, since the browser sends them on its own.

Bucket4j does the same thing and is well tested, and I'd use it for limits shared across servers. For one server, my version is around 30 lines and doesn't need a dependency. The downside is that the limits are per instance and kept in memory.