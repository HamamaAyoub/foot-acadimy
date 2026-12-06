# Chniti Foot Academy — Réservation de terrains

A responsive football club reservation app built with Angular, Spring Boot, Spring Data JPA, PostgreSQL, and Flyway. Includes customer accounts, flexible bookings, weekly availability, customer cancellation, and an admin dashboard.

## Requirements

- Docker Engine in WSL (Compose is optional)

## Run the full stack in WSL Docker

Copy `.env.example` to `.env.dev`, set local secrets, then run from the repository root:

    docker compose --env-file .env.dev up --build -d

Open `http://localhost:4200` for the app and `http://localhost:8080` for the API. Flyway creates the schema; sample data includes two pitches open daily from 08:00 to 22:00. The first startup provisions the admin account from `ADMIN_EMAIL` and `ADMIN_PASSWORD`.

Stop the stack while retaining database data with:

    docker compose --env-file .env.dev down

`.env.dev` is local-only and ignored by Git. Do not use development credentials or secrets in a public deployment. Docker Compose reads the file for variable substitution; secrets are passed only to the services that need them.

## Free online test deployment

The `render.yaml` Blueprint creates the API, static Angular site, and PostgreSQL database in Render's Frankfurt region. Connect the private GitHub repository to Render, choose this Blueprint, and enter a test admin password when prompted. Render generates the JWT secret and database credentials. The frontend receives the backend hostname at build time, and the backend allows requests from the frontend's Render URL.

Render's free web service sleeps after 15 minutes without traffic, so the first API request after idle may take about a minute. Its free PostgreSQL database is limited to 1 GB, has no backups, and expires after 30 days. Use this deployment only with test data; export any data you want to keep before expiry.

## Run without Docker

Run PostgreSQL with the local credentials shown in `docker-compose.yml`, then start `mvn spring-boot:run` from `backend` and `npm install && npm start` from `frontend`. Set `ADMIN_PASSWORD` in the backend environment to provision the initial admin.

## Configuration

Set these environment variables for the backend:

| Variable | Default | Purpose |
| --- | --- | --- |
| `DATABASE_HOST` / `DATABASE_PORT` / `DATABASE_NAME` | `localhost` / `5432` / `pitch_booking` | PostgreSQL server address and database |
| `DATABASE_USER` / `DATABASE_PASSWORD` | `pitch` / `pitch` | Database credentials |
| `JWT_SECRET` | Local development key | Replace with a long random secret in deployment |
| `CLUB_TIMEZONE` | `Europe/Berlin` | Zone used for club dates and opening hours |
| `CANCELLATION_HOURS` | `12` | Minimum notice before a customer can cancel |
| `ADMIN_EMAIL` | `admin@club.local` | Initial admin email |
| `ADMIN_PASSWORD` | Empty | Set on first launch to provision an admin |

The migration enables PostgreSQL `btree_gist` and adds an exclusion constraint over each pitch's confirmed reservation time range. The API validates that bookings fit one opening period and satisfy the configured duration increment and limits. Cancellation changes status to `CANCELLED`, freeing the period.
| `FRONTEND_API_URL` | `http://localhost:8080/api` | API URL embedded into frontend runtime config |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200` | Comma-separated browser origins allowed by the API |

API routes: `POST /api/auth/register`, `POST /api/auth/login`; `GET /api/pitches`, `GET /api/pitches/{id}/availability?date=YYYY-MM-DD`; `POST /api/reservations`, `GET /api/reservations`, `DELETE /api/reservations/{id}`; admin-only routes under `/api/admin/` for pitches, opening periods, rules, and schedules.

## Connect an MCP agent

The backend exposes a Streamable HTTP MCP server at `http://localhost:8080/mcp` (or `https://<your-api-host>/mcp` when deployed). The MCP endpoint requires an app JWT: sign in with `POST /api/auth/login`, then configure your MCP client to send `Authorization: Bearer <token>` with requests. For example, an MCP client configuration that supports HTTP headers can use:

```json
{
  "mcpServers": {
    "foot-academy": {
      "url": "http://localhost:8080/mcp",
      "headers": {
        "Authorization": "Bearer YOUR_APP_JWT"
      }
    }
  }
}
```

The server currently exposes two read-only tools: `list_pitches` and `get_pitch_availability` (arguments: `pitchId`, `date` as `YYYY-MM-DD`). Availability results include opening periods, confirmed reservations, the club timezone, and booking duration rules. If the app JWT is revoked or becomes invalid, sign in again and update the MCP client configuration. Do not put a real token in a committed config file.
