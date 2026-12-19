# Build stage
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .
RUN mvn -B -q dependency:go-offline

COPY src src
RUN mvn -B -DskipTests clean package

# Runtime stage
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

RUN groupadd -r salonease && useradd -r -g salonease salonease \
    && mkdir -p /app/uploads \
    && chown -R salonease:salonease /app

COPY --from=build /app/target/salonease-backend-*.jar /app/app.jar
USER salonease

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-Djava.awt.headless=true", "-Djava.security.egd=file:/dev/./urandom", "-jar", "/app/app.jar"]
