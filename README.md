# FlexCRM

FlexCRM is a multi-company CRM built with Spring Boot, Angular and SQL Server. It provides a platform console for operating customer workspaces and a separate workspace for each company's sales team.

## What is included

- **Platform Console** — onboard companies with their first administrator, manage workspace status, and create platform staff or company employee accounts.
- **Company workspace** — overview, campaigns, leads, companies, contacts, deals, tasks, and team and role management.
- **Sales workflow** — record lead activities and feedback, convert a lead to a contact, create a deal from a contact, track deal stages, and mark deals won or lost. A lost deal can return its source lead to the appropriate queue when selected.
- **Lead data** — create fresh leads or cold calls, associate them with campaigns, and import or export CSV from the lead page.
- **Access** — company roles and record ownership control the data and actions available to employees. Platform staff have separately assigned platform permissions.

## Project layout

```text
FlexCRM-backend/     Spring Boot API, SQL Server integration and Flyway migrations
FlexCRM-frontend/    Angular application and local API proxy
```

## Prerequisites

- Java 21 and Maven, or the included Maven wrapper
- Node.js and npm compatible with the Angular version in `package.json`
- A running SQL Server instance and an empty database for a new installation

## Run locally

### 1. Start the backend

Set the database connection variables in your terminal. Replace the example values with your local database details. Keep real credentials outside the repository.

```powershell
cd FlexCRM-backend
$env:FLEXCRM_DB_URL = 'jdbc:sqlserver://localhost:1433;databaseName=FlexCRM;encrypt=true;trustServerCertificate=true'
$env:FLEXCRM_DB_USERNAME = '<database-user>'
$env:FLEXCRM_DB_PASSWORD = '<database-password>'
.\mvnw.cmd spring-boot:run
```

Flyway runs the database migrations on startup. The API defaults to port `8080`.

For a new database, the first Platform Owner can be created by setting the following variables **before** starting the backend. Bootstrap is disabled by default and creates an owner only when none exists. Remove the bootstrap variables after the first successful startup.

```powershell
$env:FLEXCRM_PLATFORM_BOOTSTRAP_ENABLED = 'true'
$env:FLEXCRM_PLATFORM_OWNER_FIRST_NAME = '<first-name>'
$env:FLEXCRM_PLATFORM_OWNER_LAST_NAME = '<last-name>'
$env:FLEXCRM_PLATFORM_OWNER_EMAIL = '<email>'
$env:FLEXCRM_PLATFORM_OWNER_PASSWORD = '<password-at-least-12-characters>'
```

### 2. Start the frontend

In a second terminal from the repository root:

```powershell
cd FlexCRM-frontend
npm ci
npm start
```

Open [http://localhost:4200](http://localhost:4200). The Angular development proxy forwards `/api` requests to `http://localhost:8080`.

### 3. Try the workflow

1. Sign in as the Platform Owner with the workspace field blank.
2. In the Platform Console, implement a company and its first administrator.
3. Sign out, then sign in with the company workspace address and administrator credentials.
4. Create employees and roles in **Team & access**. Add a campaign and leads, then record activity or convert a lead to a contact.
5. Create a deal from a contact, update its stage, and close it as won or lost. For a lost deal originating from a lead, the close form can return the lead to its source queue.

## Build and test

```powershell
cd FlexCRM-frontend
npm run build
```

```powershell
cd FlexCRM-backend
.\mvnw.cmd test
```

Backend integration tests require a separate SQL Server test database. Set `FLEXCRM_TEST_DB_URL` and the database username and password variables before running tests. Use a disposable test database.

## Notes

- Database migrations live in `FlexCRM-backend/src/main/resources/db/migration`.
- Local environment files, build outputs and IDE settings are excluded from Git.
- This repository contains the current implementation. External advertising integrations and AI features are not included in the workflows described above.
