FROM node:22-bookworm-slim AS frontend
WORKDIR /app/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:21-jdk AS backend
WORKDIR /app
COPY gradlew gradle.properties settings.gradle.kts build.gradle.kts ./
COPY gradle/ gradle/
COPY src/ src/
COPY --from=frontend /app/frontend/dist/ frontend/dist/
RUN sh gradlew --no-daemon test installDist

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=backend /app/build/install/plazma-online-test-project/ ./
USER 10001
EXPOSE 8080
ENTRYPOINT ["bin/plazma-online-test-project"]
