# Online E-Auction System

A full-stack online auction platform built with React and Spring Boot. Buyers can browse approved auction lots and place validated bids, sellers can manage their auctions, and administrators can manage users, categories, and approvals.

## Features

- JWT authentication with BCrypt password hashing and email verification before first sign-in
- Role-based access for `ADMIN`, `SELLER`, and `BUYER`
- Auction lifecycle: `UPCOMING`, `ACTIVE`, `ENDED`, and `CANCELLED`
- Auction search, category filtering, status filtering, and sorting
- Seller image and supporting-document uploads for auction listings
- Minimum bid increment validation
- Seller self-bid prevention
- Pessimistic locking for concurrent bids
- Scheduled auction activation and ending
- Winner assignment from the highest valid bid
- User profile and password management
- Buyer, seller, and admin dashboards
- Responsive React interface
- Consistent JSON API error responses

## Technology Stack

- Frontend: React 19, Vite 8, JavaScript, Axios, React Router
- Backend: Java 17 target, Spring Boot 3.5, Spring Web, Spring Data JPA, Hibernate, Bean Validation, Spring Security
- Authentication: JWT and BCrypt
- Database: MySQL 8
- Build tools: Maven and npm

## Architecture

```text
React frontend
     |
     | Axios / REST / JSON and multipart uploads
     v
Spring Boot controllers
     v
Service layer and validation
     v
Spring Data JPA repositories
     v
MySQL database
```

The backend uses a layered structure under `backend/src/main/java/com/eauction`: controllers, services, repositories, entities, DTOs, security, configuration, and exceptions.

## Database Setup

Create the database with the MySQL client:

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < database\01-create-database.sql
```

The script creates `eauction_db` with UTF-8 support. The backend can also create it automatically through the JDBC URL when the configured MySQL account has permission.

## Backend Setup

Set environment variables in the backend terminal. Do not commit passwords or production JWT secrets:

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
$env:JWT_SECRET="a-long-random-secret-at-least-32-characters"
```

Verification and password-reset links can be sent to Gmail, Outlook, company, school, or other valid email addresses. The backend uses one configurable SMTP sender; recipients are not restricted to the sender's provider. Gmail is the default sender; set the account credentials in the backend terminal before starting the backend:

```powershell
$env:SMTP_HOST="smtp.gmail.com"
$env:SMTP_PORT="587"
$env:SMTP_USERNAME="your_sender_email@gmail.com"
$env:SMTP_PASSWORD="your_provider_app_password"
$env:MAIL_FROM="your_sender_email@gmail.com"
$env:FRONTEND_URL="http://localhost:5173"
```

To send from Gmail, enable 2-Step Verification and create an App Password for this application. Use that App Password as `SMTP_PASSWORD`, not your regular Google password. To send from another provider, override `SMTP_HOST` and `SMTP_PORT` with its SMTP settings. Common hosts:

| Provider | SMTP host | Port |
| --- | --- | --- |
| Gmail | `smtp.gmail.com` | `587` |
| Personal Outlook.com | `smtp-mail.outlook.com` | `587` |
| Microsoft 365 | `smtp.office365.com` | `587` |
| Organization | Use the SMTP host supplied by your mail administrator | Usually `587` |

Port `587` uses STARTTLS by default. For a provider that requires implicit TLS on port `465`, set `$env:SMTP_PORT="465"`, `$env:SMTP_STARTTLS="false"`, and `$env:SMTP_SSL="true"`. Use an app password where required, and ensure SMTP AUTH is enabled. Some organization accounts require OAuth2 or a mail relay instead of username/password SMTP; those require provider-specific credentials/configuration. Keep credentials in environment variables and never commit them. Email verification links expire after 24 hours; password-reset links expire after 30 minutes.

Google and GitHub sign-up/sign-in are enabled by setting `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`, and/or `GITHUB_CLIENT_ID` and `GITHUB_CLIENT_SECRET`. Set each provider's OAuth callback URL to `http://localhost:8080/login/oauth2/code/google` or `http://localhost:8080/login/oauth2/code/github` locally; in production, replace the origin with the public backend URL. Also set `FRONTEND_URL` and `CORS_ALLOWED_ORIGINS` to the public frontend origin. New social accounts receive the Buyer role. An existing non-administrator account is linked only when the provider supplies the same verified email address; administrator accounts continue to use administrator sign-in.

For local development, provide the OAuth app values in the backend environment before starting the server:

```powershell
$env:GOOGLE_CLIENT_ID="your_google_client_id"
$env:GOOGLE_CLIENT_SECRET="your_google_client_secret"
$env:GITHUB_CLIENT_ID="your_github_client_id"
$env:GITHUB_CLIENT_SECRET="your_github_client_secret"
```

Run the backend:

```powershell
mvn -f backend\pom.xml spring-boot:run
```

The API runs at `http://localhost:8080`.

Auction listings can include one JPG, PNG, or GIF image and one PDF, DOC, or DOCX document (each up to 10 MB). Files are stored in the backend process's `uploads` directory by default; set `AUCTION_UPLOAD_DIR` to use a persistent volume in deployment.

## Frontend Setup

```powershell
cd frontend
npm install
npm run dev
```

The frontend runs at `http://localhost:5173` and uses `VITE_API_URL` from `.env` or defaults to `http://localhost:8080/api`.

## Validation and Tests

Backend compilation and tests:

```powershell
mvn -f backend\pom.xml test
```

Frontend checks:

```powershell
cd frontend
npm run lint
npm run build
```

## API Endpoints

### Authentication

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/auth/oauth/providers`
- `POST /api/auth/verify-email`
- `POST /api/auth/forgot-password`
- `POST /api/auth/reset-password`

### Users

- `GET /api/users/profile`
- `PUT /api/users/profile`
- `PUT /api/users/change-password`

### Auctions

- `GET /api/auctions`
- `GET /api/auctions/{id}`
- `GET /api/auctions/mine`
- `POST /api/auctions`
- `PUT /api/auctions/{id}`
- `DELETE /api/auctions/{id}`
- `GET /api/auction-files/{filename}`

### Bids

- `POST /api/auctions/{auctionId}/bids`
- `GET /api/auctions/{auctionId}/bids`
- `GET /api/bids/my-bids`

### Categories

- `GET /api/categories`
- `POST /api/categories`
- `PUT /api/categories/{id}`
- `DELETE /api/categories/{id}`

### Administration

- `GET /api/admin/users`
- `PUT /api/admin/users/{id}` — update name, email, and roles; changed email addresses require verification
- `PUT /api/admin/users/{id}/status`
- `POST /api/admin/users/{id}/password-reset`
- `DELETE /api/admin/users/{id}`
- `GET /api/admin/auctions`
- `PUT /api/admin/auctions/{id}/approve`
- `DELETE /api/admin/auctions/{id}`

Admin user actions are restricted to administrators. The last administrator cannot be removed or deactivated, admins cannot disable or delete their own account, and accounts with auction or bid history must be deactivated rather than permanently deleted.

## Current Test Coverage

The backend includes unit tests for bid placement, minimum increments, seller self-bidding, bids after an auction ends, scheduled auction ending, winner assignment, email verification, and password reset tokens.

## Screenshots

Add application screenshots here after running the frontend locally. Recommended screenshots include the home page, catalogue filters, auction detail page, login page, and role-specific dashboard.

## Future Enhancements

- Cloud object storage for auction uploads
- Email notifications for outbid and auction-ending events
- WebSocket live bid updates
- Payment and order settlement workflow
- Watchlist REST endpoints
- Dedicated seller auction creation UI
- Admin statistics and report exports
- Database migrations with Flyway
- CI pipeline and containerized deployment
