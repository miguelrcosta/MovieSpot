# MovieSpot

MovieSpot is a full-stack cinema management and booking platform developed as part of the **Software Development Labs (LDS)** academic course.

The project is built using a **multi-layer architecture** and places strong emphasis on **automated testing**, **continuous integration pipelines**, and **reproducible development environments**.  
The backend implementation is feature-complete, while the frontend focuses on a limited set of core functionalities developed within the scope of the course.

---

## Project Purpose

This project was created to design and implement a realistic software system while applying and consolidating key software engineering concepts, including:

- Layered and modular software architecture
- Automated testing at multiple levels
- Continuous integration and validation workflows
- Containerized development environments

Throughout development, greater importance was given to **software quality, validation, and maintainability** rather than full feature completeness.

---

## Features

### Backend

- Cinema, room, and session management
- Booking flow with seat allocation
- Voucher management and pricing logic
- RESTful API with clear separation of concerns
- Comprehensive business logic validation

### Frontend

- Implementation of two essential user-facing features
- Integration with the backend REST API
- End-to-end system testing using Cypress

### Mobile

- Android application developed in **Kotlin** with **Jetpack Compose**
- CI-based lint validation

---

## Project Structure

- Backend/ .NET API + unit & integration tests + Docker
- Frontend/ Angular application + Cypress system tests
- Android-Client/ Android application (Kotlin / Jetpack Compose)
- .gitlab-ci.yml CI pipeline configuration

---

## Testing Strategy

### Backend

- Unit tests
- Integration tests (API + database)

### Frontend

- System / End-to-End tests using Cypress

### Mobile

- Static analysis and lint checks executed in CI
- Support for local unit and instrumentation tests

---

## Docker Support

The backend includes Docker Compose configuration with:

- API container
- PostgreSQL database
- Dedicated database for integration testing

---

## CI/CD Pipeline

The repository contains a GitLab CI pipeline that executes:

- Linting
- Build steps
- Backend unit tests
- Backend integration tests
- Frontend system tests (Cypress)
- Android lint validation

---

## Technologies

### Backend

- .NET 9
- ASP.NET Core
- Entity Framework Core
- PostgreSQL
- Docker / Docker Compose

### Frontend

- Angular
- TypeScript
- Cypress

### Mobile

- Kotlin
- Jetpack Compose
- Gradle

---

## How to Run in Backend

```bash
cd Backend
docker compose up --build
```

## How to Run in Frontend

```bash
cd Frontend
npm install
npm start
```

---

## Academic Context

Developed as part of the Software Development Labs, with emphasis on:

- Clean architecture principles
- Test-driven validation
- CI automation
- Real-world development workflows

---

## Notes

This project prioritizes architecture, testing, and development practices over feature completeness.
The backend is fully implemented, while the frontend reflects the time and scope constraints of the academic context.
