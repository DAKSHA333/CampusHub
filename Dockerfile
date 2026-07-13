# Production multi-stage Dockerfile for the CampusHub Spring Boot backend.

FROM maven:3.9.11-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline

COPY src ./src
RUN mvn -B -ntp clean package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app

RUN groupadd --system campushub && useradd --system --gid campushub --home-dir /app campushub

COPY --from=build /workspace/target/campushub-1.0.0.jar /app/app.jar

ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080

USER campushub
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
