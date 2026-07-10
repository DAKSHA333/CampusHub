# CampusHub Backend Foundation

<!--
  This repository contains the backend skeleton for CampusHub using a modular monolith structure.
  The project intentionally stops at infrastructure and shared foundation code.
-->

## Purpose

CampusHub is an AI-powered smart campus platform. This repository currently provides the production-grade backend foundation only, using Java 21, Spring Boot 3.x, Maven, PostgreSQL, Redis, Flyway, Spring Security, Swagger, Actuator, Docker, and GitHub Actions.

## Package Structure

The codebase is organized as a modular monolith with clean separation of shared infrastructure and business modules.

- `com.campushub.auth`
- `com.campushub.user`
- `com.campushub.professor`
- `com.campushub.course`
- `com.campushub.review`
- `com.campushub.placement`
- `com.campushub.community`
- `com.campushub.notes`
- `com.campushub.events`
- `com.campushub.marketplace`
- `com.campushub.notification`
- `com.campushub.admin`
- `com.campushub.common`
- `com.campushub.config`
- `com.campushub.repository`
- `com.campushub.service`
- `com.campushub.security`
- `com.campushub.exception`
- `com.campushub.validation`
- `com.campushub.audit`
- `com.campushub.util`
- `com.campushub.dto`
- `com.campushub.mapper`

## Included Foundation

- Spring Boot application bootstrap
- Shared API response wrapper
- Base audited JPA entity
- Global exception handling
- Base repository and service contracts
- Security skeleton without authentication logic
- Swagger/OpenAPI configuration
- Auditing configuration
- Logging configuration
- Validation and utility packages
- Flyway migration directory
- Docker and Docker Compose setup
- Environment variable template
- GitHub Actions workflow for build and tests

## Run Locally

1. Set the environment variables from `.env.example`.
2. Start PostgreSQL and Redis with Docker Compose.
3. Run `mvn clean test` or `mvn clean package`.

## What Remains

- Authentication and refresh token implementation
- User and role domain modeling
- Feature module implementations for auth, user, professor, course, review, placement, community, notes, events, marketplace, notification, and admin
- Business services, repositories, controllers, and DTOs for each module
- Production observability tuning and hardening