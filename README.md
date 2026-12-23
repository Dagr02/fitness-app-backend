# Fitness App Backend

[![CI](https://github.com/Dagr02/fitness-app-backend/actions/workflows/ci.yml/badge.svg)](https://github.com/Dagr02/fitness-app-backend/actions/workflows/ci.yml)

A REST API for creating training programmes and logging workouts, built with Java 17 and Spring Boot. It is the backend for the [Fitness App mobile client](https://github.com/Dagr02/fitness-app-mobile), which has screenshots and demo videos.

## Features

- Registration with email confirmation, and login with JWT access tokens and refresh tokens
- Create, edit and delete custom training programmes
- Log workouts; the history is kept when an exercise or programme is removed
- Ownership checks, so users can't edit or log workouts on someone else's programme

## Tech stack

Java 17, Spring Boot 3.4, Spring Security, Spring Data JPA, PostgreSQL, JUnit 5, Testcontainers, Docker, GitHub Actions

## Run it locally

You need **JDK 17**, **Docker** and an email account that can send mail through Gmail SMTP (with an [app password](https://support.google.com/accounts/answer/185833)).

1. Clone the repository:

   ```bash
   git clone https://github.com/Dagr02/fitness-app-backend.git
   cd fitness-app-backend
   ```

2. Start a PostgreSQL database:

   ```bash
   docker run -d --name fitness-db -p 5432:5432 -e POSTGRES_DB=fitness -e POSTGRES_USER=fitness -e POSTGRES_PASSWORD=fitness postgres:16-alpine
   ```

3. Set these environment variables, in your terminal or in your IDE's run configuration:

   | Variable | Example |
      |---|---|
   | `DB_URL` | `jdbc:postgresql://localhost:5432/fitness` |
   | `DB_USERNAME` | `fitness` |
   | `DB_PASSWORD` | `fitness` |
   | `EMAIL_ADDRESS` | the Gmail address that sends confirmation emails |
   | `EMAIL_APP_PASSWORD` | the app password for that address |
   | `JWT_SECRET_KEY` | a random Base64 key, for example from `openssl rand -base64 32` |

4. Run the application:

   ```bash
   bash ./mvnw spring-boot:run     # macOS, Linux
   .\mvnw.cmd spring-boot:run      # Windows
   ```

The API is now at `http://localhost:9090`.

## Tests

```bash
bash ./mvnw clean verify     # macOS, Linux
.\mvnw.cmd clean verify      # Windows
```

Docker must be running, because the integration tests start a real PostgreSQL database with Testcontainers. The coverage report is created at `target/site/jacoco/index.html`.

The tests cover login, tokens, email confirmation, programme editing, workout logging and access to other users' data.

## CI/CD

GitHub Actions runs the tests on every pull request. After a merge to `main`, it runs them again and publishes a Docker image to the GitHub Container Registry.

## API

| Method | Path | Description | Login needed |
|---|---|---|---|
| `POST` | `/registration` | Create an account and send a confirmation email | No |
| `GET` | `/registration/confirmation?token=` | Confirm the email address | No |
| `POST` | `/login` | Get an access token and a refresh token | No |
| `POST` | `/refresh-token` | Get a new access token | No |
| `DELETE` | `/logout` | Revoke a refresh token | No |
| `GET` | `/users/program` | Get the current programme | Yes |
| `POST` | `/users/log-workout` | Log completed sets | Yes |
| `POST` | `/api/programs/custom` | Create a programme | Yes |
| `PUT` | `/api/programs/custom/update` | Edit a programme | Yes |
| `DELETE` | `/api/programs/{programId}` | Remove a programme | Yes |
| `GET` | `/api/exercises` | List exercises | Yes |
| `POST` | `/api/exercises` | Create an exercise | Yes |
| `GET` | `/api/exercise-logs/user` | Get the user's workout history | Yes |
| `GET` | `/api/exercise-logs/user/{exerciseId}` | Get the history of one exercise | Yes |

Send the access token as `Authorization: Bearer <token>`.
