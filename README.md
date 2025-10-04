# Feature Flags & Movie Search

Demo showing a small Feature Flag management service and a Movie Search consumer service whose behavior (maintenance mode, dark mode, etc.) is dynamically driven by flags propagated in real‑time via Redis pub/sub + Server‑Sent Events (SSE). Two Vue 3 frontends sit in front of the Spring Boot backends and are served in containers through Nginx with path based proxying.

## Architecture Overview
Components:
1. feature-flags-service (Java, Spring Boot)
   - CRUD for feature flags persisted in Postgres (JPA/Hibernate)
   - Publishes flag change events to Redis channel `feature-flags:updates`
   - Exposes REST endpoints: `/flags`, `/flags/{key}`, enable/disable helpers
   - Actuator health endpoint used for container health checks
2. movie-search-service (Java, Spring Boot)
   - Bootstraps initial flags from feature-flags-service at startup
   - Subscribes to Redis channel; maintains in‑memory `FlagRegistry`
   - Provides `/search?title=...` which proxies to OMDb API (needs `OMDB_API_KEY`)
   - Provides `/flags` (snapshot) and `/flags/stream` (SSE) for UI consumption
3. feature-flags-ui (Vue 3 + Vite)
   - Manages flags (create/update/toggle/delete)
   - Uses Nginx to proxy `/api/*` to feature-flags-service
4. movie-search-ui (Vue 3 + Vite)
   - Performs movie searches via movie-search-service
   - Streams live flag updates via SSE (maintenance mode, dark mode)
5. Infrastructure
   - Postgres (flags persistence)
   - Redis (flag change event bus + SSE fan‑out trigger)

Communication & Async Flag Flow:
1. UI performs CRUD on flags service -> DB write -> service publishes JSON event to Redis
2. Movie service Redis subscriber updates local registry and broadcasts snapshot to SSE clients
3. Movie UI updates reactive state immediately; maintenance flag can short‑circuit search

## Project Structure
```
.
├── docker-compose.yml
├── feature-flags-service/        # Spring Boot flags API + Redis publisher
├── movie-search-service/         # Spring Boot movie API + Redis subscriber + SSE
├── feature-flags-ui/             # Vue 3 admin UI (flags CRUD)
├── movie-search-ui/              # Vue 3 search UI (reacts to flags)
└── e2e-tests/                    # Cross-service integration tests (Testcontainers)
```

## Key Design Decisions
| Decision | Rationale |
|----------|-----------|
| Redis pub/sub for propagation | Lightweight, no schema registry, adequate for simple flag events |
| SSE instead of WebSockets | One‑way server push of low-frequency updates; simpler operationally |
| Snapshot broadcast (full map) | Simplifies client reconciliation vs. applying diffs incrementally |
| Bootstrap via HTTP on startup | Ensures late subscribers get consistent initial state even if they missed early events |
| Postgres + JPA | Reliable persistence with minimal boilerplate for CRUD |
| Explicit enable/disable endpoints | UX convenience and semantic clarity over generic update |
| Nginx path proxy (`/api/*`) | Avoids CORS complexity in containerized demo |
| Vite + Vue 3 | Fast DX for small reactive frontends |
| OMDb external API | Realistic external dependency demonstrating feature gating |

## Requirements Coverage
| Exercise Requirement | Implementation |
|----------------------|----------------|
| Feature Flag CRUD API (boolean) | `feature-flags-service` `/flags` endpoints (create/update/delete/enable/disable) |
| Store flags in SQL | Postgres + JPA entity `FeatureFlag` |
| Async notifications | Redis pub/sub channel `feature-flags:updates` |
| Frontend for flags mgmt | `feature-flags-ui` Vue app (list/add/edit/enable/disable/delete) |
| Movie search REST API | `/search` calling OMDb with API key |
| Consume flag updates backend | `movie-search-service` `RedisFlagSubscriber` bootstraps + subscribes |
| Movie frontend search UI | `movie-search-ui` components + fetch logic |
| Respect dark_mode | Toggles dark theme in movie UI (CSS class controlled via flag) |
| Respect maintenance_mode | Movie backend returns 503 & UI shows maintenance state |
| Dockerization | `docker-compose.yml` builds & runs all services + dependencies |
| Testing (unit/integration) | Service module tests + `e2e-tests` module (Testcontainers) |
| README with instructions | This document |


## Event Schema
Redis channel: `feature-flags:updates`
```jsonc
{
  "key": "dark_mode",
  "enabled": true,
  "operation": "UPSERT",   // UPSERT | TOGGLE | DELETE
  "at": "2025-10-03T08:12:45.123Z"
}
```
SSE event name: `flags`
Payload: full map snapshot (idempotent)
```jsonc
{
  "dark_mode": true,
  "maintenance_mode": false
}
```

## Prerequisites
Required:
- Docker + Docker Compose
- (For backend testing) Java 21 JDK, Maven 3.9+


## Quick Start (All Containers)
```bash
docker compose build
docker compose up
```
Services:
- Feature Flags UI: http://localhost:3001
- Movie Search UI: http://localhost:3002
- Feature Flags API: http://localhost:8081/flags
- Movie Search API: http://localhost:8082/search?title=Inception


## Backend Testing
| Layer | Tools | Focus |
|-------|-------|-------|
| Unit (services) | Spring Boot + JUnit | Service logic, repository interactions |
| Integration | Spring context + Testcontainers (Postgres/Redis) | Persistence + pub/sub behavior |
| Cross-service E2E | `e2e-tests` module + Testcontainers | End-to-end flag propagation & search flow |

Run examples:
```bash
# Service unit/integration tests
(cd feature-flags-service && mvn test)
(cd movie-search-service && mvn test)

# Cross-service E2E
(cd e2e-tests && mvn test)
```


## License
Demo code for evaluation purposes.