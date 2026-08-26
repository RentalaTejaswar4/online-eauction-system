# Online E-Auction System

A full-stack online auction platform built with React and Spring Boot. Buyers can browse approved auction lots and place validated bids, sellers can manage their auctions, and administrators can manage users, categories, and approvals.

## Features

- JWT authentication with BCrypt password hashing
- Role-based access for `ADMIN`, `SELLER`, and `BUYER`
- Auction lifecycle: `UPCOMING`, `ACTIVE`, `ENDED`, and `CANCELLED`
- Auction search, category filtering, status filtering, and sorting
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
     | Axios / REST / JSON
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

Run the backend:

```powershell
mvn -f backend\pom.xml spring-boot:run
```

The API runs at `http://localhost:8080`.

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
- `PUT /api/admin/users/{id}/status`
- `DELETE /api/admin/users/{id}`
- `GET /api/admin/auctions`
- `PUT /api/admin/auctions/{id}/approve`
- `DELETE /api/admin/auctions/{id}`

## Current Test Coverage

The backend includes unit tests for bid placement, minimum increments, seller self-bidding, bids after an auction ends, scheduled auction ending, and winner assignment.

## Screenshots

Add application screenshots here after running the frontend locally. Recommended screenshots include the home page, catalogue filters, auction detail page, login page, and role-specific dashboard.

## Future Enhancements

- Multipart image upload and cloud object storage
- Email notifications for outbid and auction-ending events
- WebSocket live bid updates
- Payment and order settlement workflow
- Watchlist REST endpoints
- Dedicated seller auction creation UI
- Admin statistics and report exports
- Database migrations with Flyway
- CI pipeline and containerized deployment
