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
- polyrepo: more separation, but harder to review, run together and keep in sync for a project this small.

---

## 05 - API key management: environment variable

**Why:**
- The TMDB API key is a secret and must never end up in the repository.
- The backend reads the key from an environment variable, so it is never stored in the code or in configuration files.
- A .env.example file with a placeholder shows which variables are needed to run the project.
- .env files are listed in .gitignore, so a local file with the real key cannot be committed by accident.

**Trade-offs:**
- Anyone running the project has to set the environment variable first (see README).

**Alternatives:**
- Hardcoding the key in application.properties: not an option since it would end up in the Git history, where it stays even after being deleted.
- A secrets manager like AWS Secrets Manager: the right choice for a bigger application, but too much setup for a local demo project.
- Calling TMDB directly from the frontend: not an option, because the key would be visible to anyone in the browser.

---

## 06 - Missing values from TMDB

**Why:**
- TMDB is inconsistent: a missing overview or release_date is an empty string, while a missing poster_path is null.
- My DTOs normalize all missing values to null, so the frontend has one consistent way to identify missing values.
- It prevents bugs in the backend; bugs such as parsing an empty release_date as a date or building a poster URL from a null path.

**Trade-offs:**
- The frontend has to handle nulls and figure out what to show instead.

**Alternatives:**
- Passing the values of TMDB unchanged: the frontend would have to check for both null and empty string and would depend on TMDB's quirks.