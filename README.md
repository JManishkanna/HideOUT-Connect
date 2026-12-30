# HideOUT-connect

Your world. Your person. Your HideOUT.

HideOUT-connect is an invite-only private space for exactly two people. The initial milestone establishes the Midnight Sanctuary design system and the secure account, session, and invitation foundation.

## Implemented

- React/Vite responsive shell, landing, sign-in, first-account setup, invite acceptance, and connected-space home.
- Spring Boot API with PostgreSQL/Flyway, BCrypt passwords, short-lived JWT access tokens, rotating opaque refresh tokens in HttpOnly cookies, and one-time expiring invitations.
- Registration is restricted: only the first account can create a space; the second account must use its invitation. Each space is capped at two members.
- Private text chat and voice notes, couple-visible profile photos, and one shared chat wallpaper. Chat updates use authenticated REST polling rather than WebSockets.
- Cupid game/chat assistance and locally applied generated themes.

Games, memories, location, Google Meet, and the remaining product areas are not implemented yet.

## Requirements

- Java 21+, Maven 3.9+, PostgreSQL 16+
- Node.js 20.19+ or 22.12+, npm

## Local development

1. Copy `backend/.env.example` to `backend/.env` and set a long random `JWT_SECRET` (at least 32 bytes). Export the variables from that file in your shell or configure them in your IDE; Spring Boot does not load `.env` files automatically. Configure Cloudinary credentials to enable profile photos, voice notes, and wallpapers.
2. Start PostgreSQL with `docker compose up -d postgres`.
3. Start the API: `cd backend && mvn spring-boot:run`.
4. Copy `frontend/.env.example` to `frontend/.env`, then run `cd frontend && npm install && npm run dev`.

The API listens on `http://localhost:8080`; the web client listens on `http://localhost:5173`. Flyway applies migrations on API startup. The first user registers from the landing page and can then generate a private invitation from the home screen.

## Configuration

See `backend/.env.example` and `frontend/.env.example`. The API refuses to start without a sufficiently long signing secret. Set `CUPID_API_KEY` on the backend to enable Cupid; the key is never sent to or stored in the browser. `CUPID_MODEL`, `CUPID_BASE_URL`, and `CUPID_TIMEOUT` configure an OpenAI-compatible chat-completions provider. Without a key, Cupid shows a setup response instead of a fake answer. Cupid only receives the text the user explicitly submits, does not read chat/game state, and does not persist prompts.

Set `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, and `CLOUDINARY_API_SECRET` on the backend to enable private chat media. Profile images, shared wallpapers, and voice notes are uploaded as authenticated Cloudinary assets. The API returns signed private download links that expire after one hour, and all media records are scoped to the user's couple. No Cloudinary credential is sent to the browser. Images are limited to JPEG/PNG and 8 MiB; voice notes are limited to 20 MiB and three minutes.

The private chat persists text and voice messages in PostgreSQL. The client refreshes messages and couple-wide profile/wallpaper settings every few seconds. Signed-in, visible app sessions send an authenticated presence heartbeat every 15 seconds; members appear online for 45 seconds after their latest heartbeat, then the couple-only profile response shows their last-seen time. Background tabs stop heartbeating and become offline after that window. Voice recording requires microphone permission and a secure browser context (HTTPS outside localhost). Production deployments must use HTTPS and a secure cookie domain; `REFRESH_COOKIE_SECURE` defaults to `true`.

## Vercel frontend deployment

The repository root contains `vercel.json` for deploying the Vite frontend from `frontend/`. Import `JManishkanna/HideOUT-Connect` into Vercel and set the project environment variable `VITE_API_URL` to the HTTPS URL of the deployed backend followed by `/api/v1` (for example, `https://api.example.com/api/v1`). Configure the backend's `APP_CORS_ORIGINS` with the exact Vercel site origin and `APP_FRONTEND_URL` with the Vercel site URL. The frontend is not fully integrated until the backend is deployed and these origins are configured.

## API

- `POST /api/v1/auth/register` — create the first account and private space.
- `POST /api/v1/auth/login` — authenticate.
- `POST /api/v1/auth/refresh` — rotate the refresh cookie and issue a new access token.
- `POST /api/v1/auth/logout` — revoke the refresh token.
- `POST /api/v1/invitations/accept` — create the invited second account.
- `POST /api/v1/invitations` — create a single-use invitation (authenticated).
- `GET /api/v1/couple` — retrieve the authenticated member's own space.
- `POST /api/v1/cupid/assist` — request game guidance, a chat draft, or a theme palette (authenticated).
- `GET /api/v1/chat/messages` and `POST /api/v1/chat/messages` — read and send private text messages.
- `POST /api/v1/chat/messages/voice` — upload a private voice note with duration metadata.
- `GET`, `PUT`, and `DELETE /api/v1/chat/wallpaper` — read/change/remove the couple-shared chat wallpaper.
- `GET /api/v1/profile/members`, `PUT /api/v1/profile/me/photo`, and `DELETE /api/v1/profile/me/photo` — view both couple profiles and manage the caller's photo.
- `POST /api/v1/presence/heartbeat` — update the authenticated member's last-seen time; `/profile/members` includes `online` and `lastSeenAt` for the two members.
- `GET /actuator/health` — health check.

All shared-resource authorization is derived from the authenticated user; clients cannot choose a couple ID for these APIs.
