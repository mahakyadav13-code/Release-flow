# =========================================================
# ReleaseFlow - multi-stage Dockerfile
# Stage 1: build the fat jar with Maven + JDK 17
# Stage 2: run on a slim JRE image
# =========================================================

# ---------- Build stage ----------------------------------
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /workspace

# Copy POM first so Docker can cache the dependency layer separately
COPY pom.xml ./
RUN mvn -B -q -e -DskipTests dependency:go-offline

# Now copy sources and build
COPY src ./src
RUN mvn -B -q -DskipTests package \
 && cp target/releaseflow.jar /workspace/app.jar

# ---------- Runtime stage --------------------------------
FROM eclipse-temurin:17-jre-jammy AS runtime

# Run as a non-root user
RUN groupadd --system app && useradd --system --gid app --home /app app
WORKDIR /app

COPY --from=build /workspace/app.jar /app/app.jar
RUN chown -R app:app /app
USER app



EXPOSE 8080
ENV SPRING_PROFILES_ACTIVE=prod
ENTRYPOINT java -jar /app/app.jar --server.port=${PORT}
