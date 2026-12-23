# Stage 1: Build Spring Boot application
FROM maven:3.9.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace

COPY mawdy-backend/pom.xml ./pom.xml
RUN mvn dependency:go-offline -B

COPY mawdy-backend/src ./src
RUN mvn package -DskipTests -B

# Stage 2: Runtime image with Java 21
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN apk add --no-cache netcat-openbsd && mkdir -p /app/mawdy-uploads

COPY --from=build /workspace/target/*.jar /app/app.jar

ENV MAWDY_UPLOAD_DIR=/app/mawdy-uploads
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
