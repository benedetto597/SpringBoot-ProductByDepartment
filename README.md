# Spring Boot Products by Department

![Java](https://img.shields.io/badge/Java-8-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.7.1-6DB33F)
![MySQL](https://img.shields.io/badge/MySQL-5.7-4479A1)
![Vue.js](https://img.shields.io/badge/Vue.js-2.5-4FC08D)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)

A layered full-stack web application for managing a department store catalog of **categories**, **products**, and **users**. Built with a **Spring Boot REST API**, **Spring Security JWT cookies**, **Spring Data JPA**, and **MySQL**, paired with **Thymeleaf** views powered by **Vue 2**, **Axios**, and **Bootstrap 4**.

> Technical assessment (June 2022) — built individually to demonstrate layered Java backend architecture, relational modeling, encrypted authentication, and AJAX-driven CRUD interfaces. Originally deployed to Heroku with ClearDB MySQL; the live demo is offline since Heroku discontinued its free tier in November 2022.

## Overview

The application implements the core back-office modules for a products-by-department store:

- **Account authentication**: self-service user registration with BCrypt password hashing, role assignment (`ROLE_USER`, `ROLE_MODERATOR`, `ROLE_ADMIN`), and stateless JWT sign-in/sign-out via `HttpOnly` cookies.
- **Category management**: create, list, edit, and delete product departments.
- **Product catalog**: create, update, inspect, and delete products linked to a category, with client-side filtering by category and live search by product description.
- **User management**: administrative table and collapsible form for managing user records via AJAX.

The codebase follows a classic layered Spring architecture (web views & REST controllers → security filter chain → service layer → JPA repositories → MySQL) and ships with a Docker Compose setup and SQL dump (`backup.sql`) for local reproduction.

## Features

- **Layered Spring Boot backend**: clear separation across `controller`, `service`, `repository`, `model`, and `security` packages.
- **Stateless JWT cookie authentication**: `AuthApi` issues HS512-signed JWTs (`io.jsonwebtoken:jjwt`) stored in an `HttpOnly` cookie scoped to `/api`, validated on incoming requests by `AuthTokenFilter`.
- **BCrypt password encoding & role model**: passwords are hashed with `BCryptPasswordEncoder` on `/api/auth/signup`, with a many-to-many `USER`–`ROLE` mapping (`ERole`).
- **Full CRUD REST API**: JSON endpoints in `RestApi` for products, categories, and users.
- **Interactive web UI**: five Thymeleaf templates (`login`, `register`, `categories`, `products`, `users`) using Vue 2 and Axios for asynchronous CRUD operations, expandable product detail cards, category filtering, description search, and a Bootstrap sign-out confirmation modal.
- **Dockerized MySQL & SQL backup**: `docker-compose.yml` spins up MySQL 5.7 with an external persistent volume, accompanied by `backup.sql` containing schema definitions and sample data.

## Architecture

### Request flow

```mermaid
flowchart LR
    FE["Web UI<br/>(Thymeleaf + Vue 2 + Axios)"] --> SEC["Spring Security Filter Chain<br/>(AuthTokenFilter + WebSecurityConfig)"]
    SEC --> AUTH["AuthApi<br/>(/api/auth/signin, signup, signout)"]
    SEC --> REST["RestApi<br/>(/api/auth/product, category, user)"]
    SEC --> VIEWS["MVC Controllers<br/>(Pages, AuthPages)"]
    AUTH --> UDS["ServUserDetail &<br/>JwtUtils / BCrypt"]
    REST --> SVC["Service Layer<br/>(ServProduct, ServCategory, ServUser)"]
    UDS --> REPO["Spring Data JPA<br/>(RepoUser, RepoRole)"]
    SVC --> REPO2["Spring Data JPA<br/>(RepoProduct, RepoCategory, RepoUser)"]
    REPO --> DB[("MySQL 5.7<br/>productsApp")]
    REPO2 --> DB
```

| Layer | Responsibility |
|---|---|
| **Views (`templates/*.html`)** | Server-rendered Thymeleaf pages hydrated with Vue 2, Axios, and Bootstrap 4 for forms, tables, filtering, and modals. |
| **Security (`security/`)** | `WebSecurityConfig` configures stateless sessions and CORS; `AuthTokenFilter` parses and validates the JWT cookie via `JwtUtils` and `ServUserDetail`; `AuthEntryPointJwt` returns JSON `401` errors. |
| **Controllers (`controller/`)** | `Pages` and `AuthPages` serve HTML views; `AuthApi` handles sign-in, sign-up, and sign-out; `RestApi` exposes CRUD JSON endpoints. |
| **Services (`service/`)** | `ServProduct`, `ServCategory`, and `ServUser` mediate business operations; `ServUserDetail` implements `UserDetailsService`. |
| **Persistence (`repository/`, `model/`)** | Spring Data JPA repositories backed by Hibernate ORM and MySQL 5.7 (`PhysicalNamingStrategyStandardImpl` preserves uppercase table names). |

### Data model

```mermaid
erDiagram
    CATEGORY {
        int id PK
        varchar name
        varchar description
    }
    PRODUCT {
        int id PK
        varchar name
        varchar description
        double price
        int quantity
        varchar image
        int category_id FK
    }
    USER {
        int id PK
        varchar username UK
        varchar name
        varchar last_name
        varchar email UK
        varchar password
    }
    ROLE {
        int id PK
        varchar name
    }
    USER_ROLES {
        int user_id FK
        int role_id FK
    }

    CATEGORY ||--o{ PRODUCT : "contains"
    USER ||--o{ USER_ROLES : "has"
    ROLE ||--o{ USER_ROLES : "assigned to"
```

### Endpoints

> **Security note:** `WebSecurityConfig` currently sets `permitAll()` on `/api/auth/**`, `/`, `/register`, and `/login`, while requiring authentication on all other routes. Because `RestApi` and `AuthPages` are mapped under `/api/auth`, their routes are currently permitted by the matcher even though `AuthTokenFilter` still validates the JWT cookie and populates `SecurityContextHolder` when present.

| Method | Path | Controller | Auth (`WebSecurityConfig`) | Purpose |
|---|---|---|---|---|
| `GET` | `/` | `Pages` | Public (`permitAll`) | Render login page (`login.html`) |
| `GET` | `/register` | `Pages` | Public (`permitAll`) | Render registration page (`register.html`) |
| `GET` | `/api/auth/categories` | `AuthPages` | `permitAll` (`/api/auth/**`) | Render category management view |
| `GET` | `/api/auth/products` | `AuthPages` | `permitAll` (`/api/auth/**`) | Render product catalog & CRUD view |
| `GET` | `/api/auth/users` | `AuthPages` | `permitAll` (`/api/auth/**`) | Render user management view |
| `POST` | `/api/auth/signin` | `AuthApi` | Public (`permitAll`) | Authenticate user; set `HttpOnly` JWT cookie and return user info + roles |
| `POST` | `/api/auth/signup` | `AuthApi` | Public (`permitAll`) | Register user with BCrypt password hash and role assignment |
| `POST` | `/api/auth/signout` | `AuthApi` | Public (`permitAll`) | Clear JWT cookie |
| `GET` | `/api/auth/product/getAllProducts` | `RestApi` | `permitAll` (`/api/auth/**`) | List all products with their category |
| `GET` | `/api/auth/product/getProductById/{id}` | `RestApi` | `permitAll` (`/api/auth/**`) | Fetch a single product by ID |
| `POST` | `/api/auth/product/createProduct` | `RestApi` | `permitAll` (`/api/auth/**`) | Create a product |
| `PUT` | `/api/auth/product/updateProduct/{id}` | `RestApi` | `permitAll` (`/api/auth/**`) | Update a product by ID |
| `DELETE` | `/api/auth/product/deleteProduct/{id}` | `RestApi` | `permitAll` (`/api/auth/**`) | Delete a product by ID |
| `GET` | `/api/auth/category/getAllCategories` | `RestApi` | `permitAll` (`/api/auth/**`) | List all categories |
| `GET` | `/api/auth/category/getCategoryById/{id}` | `RestApi` | `permitAll` (`/api/auth/**`) | Fetch a single category by ID |
| `POST` | `/api/auth/category/createCategory` | `RestApi` | `permitAll` (`/api/auth/**`) | Create a category |
| `PUT` | `/api/auth/category/updateCategory/{id}` | `RestApi` | `permitAll` (`/api/auth/**`) | Update a category by ID |
| `DELETE` | `/api/auth/category/deleteCategory/{id}` | `RestApi` | `permitAll` (`/api/auth/**`) | Delete a category by ID |
| `GET` | `/api/auth/user/getAllUsers` | `RestApi` | `permitAll` (`/api/auth/**`) | List all users |
| `GET` | `/api/auth/user/getUserById/{id}` | `RestApi` | `permitAll` (`/api/auth/**`) | Fetch a single user by ID |
| `POST` | `/api/auth/user/createUser` | `RestApi` | `permitAll` (`/api/auth/**`) | Create a user record |
| `PUT` | `/api/auth/user/updateUser/{id}` | `RestApi` | `permitAll` (`/api/auth/**`) | Update a user record by ID |
| `DELETE` | `/api/auth/user/deleteUser/{id}` | `RestApi` | `permitAll` (`/api/auth/**`) | Delete a user record by ID |

## Tech stack

| Layer | Technology |
|---|---|
| Language & Runtime | Java 8 |
| Backend Framework | Spring Boot 2.7.1 (Spring Web, Spring Web Services, Bean Validation) |
| Security & Auth | Spring Security, BCrypt, JWT (`io.jsonwebtoken:jjwt` 0.9.1) |
| Persistence | Spring Data JPA, Hibernate ORM, MySQL Connector/J |
| Database | MySQL 5.7.25 (via Docker Compose) |
| Frontend | Thymeleaf, Vue.js 2.5.16, Axios, Bootstrap 4.5.2 (with jQuery & Popper.js) |
| Build & Tooling | Apache Maven (Maven Wrapper `mvnw` / `mvnw.cmd`), Project Lombok 1.18.24, Docker Compose |

## Getting started

### Prerequisites

- **JDK 8+** (project compiles against Java 1.8)
- **Docker** and **Docker Compose** (or a local MySQL 5.7+ instance)
- Maven is optional — the repository includes the Maven Wrapper (`./mvnw` / `.\mvnw.cmd`)

### 1. Start MySQL with Docker Compose

Create the external volume expected by `docker-compose.yml` and start the MySQL container:

```bash
docker volume create --name=mysql-volume
docker-compose up -d
```

Restore the schema and sample data from `backup.sql`, and seed the `ROLE` table required by `/api/auth/signup`:

```bash
# Restore schema and initial data
docker exec -i ProductsApp mysql -u <db-user> -p<db-password> productsApp < backup.sql

# Seed application roles (required for /api/auth/signup)
docker exec -i ProductsApp mysql -u <db-user> -p<db-password> productsApp -e \
  "INSERT INTO ROLE (name) VALUES ('ROLE_USER'), ('ROLE_MODERATOR'), ('ROLE_ADMIN');"
```

> **Windows (PowerShell):** replace `< backup.sql` with `Get-Content backup.sql | docker exec -i ProductsApp mysql -u <db-user> -p<db-password> productsApp`.

### 2. Configure and run the application

Update `src/main/resources/application.properties` (or override values with Spring Boot environment variables) with your local database credentials and JWT secret, then start the server:

```bash
# Linux / macOS
./mvnw spring-boot:run

# Windows (PowerShell / cmd)
.\mvnw.cmd spring-boot:run
```

Open `http://localhost:8080/` in a browser. Available pages:

- `/` — Login
- `/register` — Register a new account
- `/api/auth/categories` — Categories management
- `/api/auth/products` — Products catalog & CRUD
- `/api/auth/users` — Users management

### Database backup and restore

```bash
# Backup
docker exec ProductsApp /usr/bin/mysqldump -u <db-user> -p<db-password> productsApp > backup.sql

# Restore (bash)
docker exec -i ProductsApp /usr/bin/mysql -u <db-user> -p<db-password> productsApp < backup.sql
```

## Configuration

Settings live in [src/main/resources/application.properties](src/main/resources/application.properties) and can be overridden via environment variables or command-line arguments:

| Property | Example / Placeholder | Purpose |
|---|---|---|
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/productsApp?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true` | MySQL JDBC connection URL |
| `spring.datasource.username` | `<db-user>` | MySQL database username |
| `spring.datasource.password` | `<db-password>` | MySQL database password |
| `spring.datasource.driver-class-name` | `com.mysql.cj.jdbc.Driver` | JDBC driver class |
| `spring.jpa.hibernate.ddl-auto` | `update` | Hibernate DDL generation mode |
| `spring.jpa.hibernate.naming.physical-strategy` | `org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl` | Keeps uppercase physical table names (`CATEGORY`, `PRODUCT`, `USER`, `ROLE`, `USER_ROLES`) |
| `spring.jpa.properties.hibernate.dialect` | `org.hibernate.dialect.MySQLDialect` | Hibernate SQL dialect |
| `spring.jpa.show-sql` | `true` | Log generated SQL statements |
| `benedetto.app.jwtCookieName` | `<jwt-cookie-name>` | Name of the `HttpOnly` cookie holding the JWT |
| `benedetto.app.jwtSecret` | `<jwt-secret>` | Secret key used to sign/verify HS512 JWTs |
| `benedetto.app.jwtExpirationMs` | `86400000` | JWT expiration time in milliseconds (24 hours) |

## Project structure

```text
SpringBoot-ProductByDepartment/
├── src/main/java/io/benedetto/springboottoheroku/
│   ├── SpringboottoherokuApplication.java   Spring Boot entry point
│   ├── controller/
│   │   ├── AuthApi.java                     JWT signin, signup, signout endpoints
│   │   ├── RestApi.java                     CRUD REST endpoints for products, categories, users
│   │   ├── Pages.java                       Public Thymeleaf views (login, register)
│   │   └── AuthPages.java                   Management Thymeleaf views (categories, products, users)
│   ├── model/                               JPA entities (Category, Product, User, Role, ERole)
│   ├── repository/                          Spring Data JPA repositories
│   ├── service/                             Service layer & UserDetailsService implementation
│   └── security/
│       ├── WebSecurityConfig.java           Filter chain, CORS, BCrypt password encoder
│       ├── UserDetailImpl.java              Spring Security UserDetails adapter
│       ├── jwt/                             JwtUtils, AuthTokenFilter, AuthEntryPointJwt
│       └── payload/                         Auth request/response DTOs
├── src/main/resources/
│   ├── application.properties               Datasource, JPA, and JWT configuration
│   └── templates/                           Thymeleaf + Vue 2 + Bootstrap 4 HTML views
├── backup.sql                               MySQL 5.7 schema dump and sample data
├── docker-compose.yml                       Local MySQL 5.7 container definition
├── pom.xml                                  Maven build & dependency manifest
├── mvnw / mvnw.cmd                          Maven Wrapper scripts
└── LICENSE                                  MIT license
```

## Roadmap

What I would improve if revisiting this project today:

- **Enforce route-level authorization**: move CRUD resource endpoints out of `/api/auth/**` (e.g., to `/api/products`, `/api/categories`, `/api/users`) so `WebSecurityConfig` protects them behind JWT authentication and role-based `@PreAuthorize` checks, and wire the login form submit handler to `/api/auth/signin` with error feedback.
- **Externalize secrets & database migrations**: replace hardcoded dev values in `application.properties` and `docker-compose.yml` with environment variables, and manage schema changes plus role seeding with Flyway or Liquibase (including `ON DELETE CASCADE` on `PRODUCT.category_id`).
- **Complete product image handling**: add multipart file upload and static file serving so product detail cards render stored images cleanly.
- **Add automated tests and CI**: build JUnit 5 + MockMvc tests covering JWT authentication and CRUD endpoints, and run them on GitHub Actions.

## License

[MIT](LICENSE) © 2022 Edgar Benedetto
