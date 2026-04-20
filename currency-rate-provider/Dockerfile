# syntax=docker/dockerfile:1.6

FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /build

COPY pom.xml ./
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline

COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q clean package -DskipTests \
 && cp target/*.jar /build/app.jar

FROM eclipse-temurin:17-jre AS runtime
WORKDIR /app

RUN groupadd --system --gid 10001 app \
 && useradd  --system --uid 10001 --gid 10001 --home /app app
USER 10001:10001

COPY --from=builder /build/app.jar /app/app.jar

EXPOSE 8080 9090

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
