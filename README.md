# ProductHub — Spring Boot Products by Department

[![CI](https://github.com/benedetto597/SpringBoot-ProductByDepartment/actions/workflows/ci.yml/badge.svg)](https://github.com/benedetto597/SpringBoot-ProductByDepartment/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-6DB33F)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1)
![Vue.js](https://img.shields.io/badge/Vue.js-2.7.16-4FC08D)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
[![Live demo](https://img.shields.io/badge/live-demo-2ea44f)](https://producthub-demo.onrender.com)

🔗 **Live demo:** https://producthub-demo.onrender.com

> ⏳ The demo runs on a free instance that sleeps after 15 minutes without traffic. The first visit takes about a minute while Render shows its loading page; later requests are fast.

![ProductHub products page with sample data](docs/assets/demo.jpg)

**ProductHub** is a full-stack web application for managing a department store catalog of **categories**, **products**, and **users**. It runs as a single Docker container backed by PostgreSQL, combining a Spring Boot REST API, Spring Security JWT cookie authentication, Spring Data JPA, and Thymeleaf views enhanced with Vue 2, Axios, and Bootstrap 4.

## History

- **June 2022:** Built individually as a technical assessment to demonstrate layered Java backend architecture, relational modeling, BCrypt/JWT authentication, and AJAX CRUD views. Originally targeted Java 8, MySQL 5.7, and Heroku.
- **2026:** Hardened and modernized into a safe, container-first public demo: upgraded to Java 17 and Spring Boot 2.7.18, migrated from MySQL to PostgreSQL, upgraded JJWT to 0.11.5, enforced route-level and role-based security, added DTO validation, synthetic demo seeding with read-only protection and TTL cleanup, and packaged into a multi-stage Docker image tuned for 512 MB RAM containers. Later moved to Spring Boot 4.2 (Spring Security 7) and JJWT 0.13, switched prices to exact decimals, replaced `ddl-auto` with Flyway migrations and added per-role API tests with CI.

## Architecture

```mermaid
flowchart LR
    UI["Web UI<br/>(Thymeleaf + Vue 2 + Axios)"] --> SEC["Spring Security Filter Chain<br/>(AuthTokenFilter + WebSecurityConfig)"]
    SEC --> AUTH["AuthApi<br/>(signin, signup, signout, guest)"]
    SEC --> REST["RestApi<br/>(product, category, user CRUD)"]
    SEC --> VIEWS["MVC Controllers<br/>(Pages, AuthPages)"]
    AUTH --> SVC["Services & DemoMaintenanceService"]
    REST --> SVC
    SVC --> REPO["Spring Data JPA Repositories"]
    REPO --> DB[("PostgreSQL")]
```

### Data model

- `category` (`id`, `name`, `description`, `seed`, `created_at`)
- `product` (`id`, `name`, `description`, `price` as `numeric(12,2)`, `quantity`, `image`, `category_id`, `seed`, `created_at`)
- `app_user` (`id`, `username`, `name`, `last_name`, `email`, `password`, `seed`, `created_at`)
- `role` (`id`, `name`)
- `user_roles` (`user_id`, `role_id`)

All passwords are stored as BCrypt hashes and are never serialized in API responses. On startup, the three application roles (`ROLE_USER`, `ROLE_MODERATOR`, `ROLE_ADMIN`) are ensured automatically. When `DEMO_MODE=true`, synthetic seed categories and products (`seed=true`) with local SVG placeholders under `/img/` are created idempotently; no seeded user accounts or default passwords exist.

## Endpoints

| Method | Path | Auth Required | Behavior |
|---|---|---|---|
| `GET` | `/` | Public | Login view (includes guest demo login when `DEMO_MODE=true`) |
| `GET` | `/register` | Public | Self-service registration view |
| `GET` | `/img/**` | Public | Static SVG placeholder assets |
| `POST` | `/api/auth/signin` | Public | Authenticates user, sets `HttpOnly` + `SameSite=Strict` JWT cookie (`401` on bad credentials) |
| `POST` | `/api/auth/signup` | Public | Registers a `ROLE_USER` account (ignores any client-supplied roles; respects `MAX_DEMO_USERS` in demo mode) |
| `POST` | `/api/auth/guest` | Public (`DEMO_MODE=true` only, else `404`) | Creates a temporary `ROLE_USER` guest account and sets the JWT cookie |
| `POST` | `/api/auth/signout` | Public | Clears the JWT cookie (`Max-Age=0`) |
| `GET` | `/api/auth/products` | Authenticated (`302` to `/` if anonymous) | Products catalog view |
| `GET` | `/api/auth/categories` | Authenticated (`302` to `/` if anonymous) | Categories management view |
| `GET` | `/api/auth/users` | Authenticated (`302` to `/` if anonymous) | Users view (displays admin-only notice for non-admin users) |
| `GET` | `/api/auth/product/getAllProducts` | Authenticated (`401` if anonymous) | Lists products (purges expired visitor rows first in demo mode) |
| `GET` | `/api/auth/product/getProductById/{id}` | Authenticated (`401` / `404`) | Fetches a product by ID |
| `POST` | `/api/auth/product/createProduct` | Authenticated (`400` / `401` / `429`) | Creates a visitor product (`seed=false`) |
| `PUT` | `/api/auth/product/updateProduct/{id}` | Authenticated (`400` / `401` / `403` / `404`) | Updates a non-seed product (`403` on seed rows) |
| `DELETE` | `/api/auth/product/deleteProduct/{id}` | Authenticated (`401` / `403` / `404`) | Deletes a non-seed product (`403` on seed rows) |
| `GET` | `/api/auth/category/getAllCategories` | Authenticated (`401` if anonymous) | Lists categories (purges expired visitor rows first in demo mode) |
| `GET` | `/api/auth/category/getCategoryById/{id}` | Authenticated (`401` / `404`) | Fetches a category by ID |
| `POST` | `/api/auth/category/createCategory` | Authenticated (`400` / `401` / `429`) | Creates a visitor category (`seed=false`) |
| `PUT` | `/api/auth/category/updateCategory/{id}` | Authenticated (`400` / `401` / `403` / `404`) | Updates a non-seed category (`403` on seed rows) |
| `DELETE` | `/api/auth/category/deleteCategory/{id}` | Authenticated (`401` / `403` / `404` / `409`) | Deletes a non-seed category (`409` if still referenced by products) |
| `GET` | `/api/auth/user/getAllUsers` | `ROLE_ADMIN` (`401` / `403`) | Lists users without passwords |
| `GET` | `/api/auth/user/getUserById/{id}` | `ROLE_ADMIN` (`401` / `403` / `404`) | Fetches a user by ID without password |
| `POST` | `/api/auth/user/createUser` | `ROLE_ADMIN` (`400` / `401` / `403`) | Creates a user with BCrypt password hash |
| `PUT` | `/api/auth/user/updateUser/{id}` | `ROLE_ADMIN` (`400` / `401` / `403` / `404`) | Updates a user |
| `DELETE` | `/api/auth/user/deleteUser/{id}` | `ROLE_ADMIN` (`401` / `403` / `404`) | Deletes a user |

## Configuration

All runtime settings are supplied via environment variables:

| Variable | Default | Description |
|---|---|---|
| `PORT` | `8080` | HTTP port bound by Spring Boot |
| `DATABASE_URL` | *(required unless `SPRING_DATASOURCE_URL` is set)* | PostgreSQL connection URI (`postgres://...`, `postgresql://...`, or `jdbc:postgresql://...`). Credentials are URL-decoded, port defaults to `5432`, `sslmode` is preserved, and unsupported parameters such as `channel_binding` are stripped automatically. |
| `SPRING_DATASOURCE_USERNAME` | *(optional)* | Used when `DATABASE_URL` is a `jdbc:` URL without embedded credentials |
| `SPRING_DATASOURCE_PASSWORD` | *(optional)* | Used when `DATABASE_URL` is a `jdbc:` URL without embedded credentials |
| `JWT_SECRET` | *(ephemeral random key)* | HS512 signing key (must be at least 64 bytes). If unset or shorter, a random key is generated at startup and a warning is logged. |
| `JWT_COOKIE_NAME` | `benedetto` | Name of the `HttpOnly` authentication cookie |
| `COOKIE_SECURE` | `true` | Adds the `Secure` attribute to the auth cookie (`false` for local HTTP) |
| `DEMO_MODE` | `false` | Enables synthetic seed data, `/api/auth/guest`, visitor row caps, and automatic TTL expiration |
| `DEMO_TTL_HOURS` | `24` | Age in hours after which visitor-created (`seed=false`) products, unused categories, and users are purged in demo mode |
| `MAX_DEMO_ROWS` | `50` | Maximum visitor-created rows in demo mode (counted separately for products and categories) |
| `MAX_DEMO_USERS` | `200` | Maximum visitor-created user accounts in demo mode |

## Running locally with Docker Compose

1. Copy `.env.example` to `.env` and set a password for `POSTGRES_PASSWORD`:

   ```bash
   cp .env.example .env
   ```

2. Build and start PostgreSQL and the application:

   ```bash
   docker compose up --build
   ```

3. Open `http://localhost:8080/` in your browser. Click **Probar demo como invitado** to explore immediately, or register a standard account at `/register`.

## Database migrations

Flyway applies `src/main/resources/db/migration` at startup and Hibernate only validates the result (`ddl-auto=validate`). A database created by the earlier `ddl-auto=update` release is baselined at version 1 and only receives the later migrations, keeping its rows. Take a backup (on Neon, create a branch) before the first deploy that migrates an existing database.

## Tests

Only Docker is required. The script starts a throwaway PostgreSQL and runs `mvn verify` inside a Maven container:

```bash
scripts/test.sh
```

The API tests try every data-changing route as anonymous, guest and admin, and check seed protection, cookie flags, exact prices and the upgrade of a database created by the previous release. CI runs the same suite and only then builds the Docker image.

## Deploying on Render (Docker) + Neon (PostgreSQL)

1. **Create a Neon PostgreSQL database** and copy its connection string (`postgresql://user:pass@host/neondb?sslmode=require&channel_binding=require`). The app parses this URI directly via `DATABASE_URL`.
2. **Create a Render Web Service** using the repository's `Dockerfile` (Free tier, 512 MB RAM works with the container's `JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65 -XX:+UseSerialGC"` and Hikari max pool size of 5).
3. **Set environment variables in Render:**
   - `DATABASE_URL`: your Neon connection string
   - `JWT_SECRET`: a random string of at least 64 bytes (e.g., `openssl rand -base64 64`)
   - `COOKIE_SECURE=true`
   - `DEMO_MODE=true` (optional, for public demo mode with guest login and synthetic seed data)
   - `DEMO_TTL_HOURS=24`, `MAX_DEMO_ROWS=50`, `MAX_DEMO_USERS=200` (optional overrides)

Render automatically injects `PORT`, which Spring Boot binds via `server.port=${PORT:8080}`.

## Limitations

- **Shared public demo state:** In `DEMO_MODE`, seed rows are read-only for everyone (`403`), so visitors cannot empty the demo. Visitor-created categories and products are shared (any signed-in visitor can edit or delete them) and purged automatically after `DEMO_TTL_HOURS`. Do not enter real personal or sensitive data.
- **No self-service admin promotion:** `/api/auth/signup` and `/api/auth/guest` always assign `ROLE_USER`. Granting `ROLE_ADMIN` requires updating `user_roles` directly in PostgreSQL; the demo cleanup keeps those accounts.
- **Single-instance memory profile:** Configured for low-memory environments (512 MB RAM, Serial GC, 5 DB connections), not high-concurrency production workloads.
- **Ephemeral JWT key fallback:** If `JWT_SECRET` is omitted, restarting the container invalidates existing browser sessions.

## License

[MIT](LICENSE) © 2022 Edgar Benedetto
