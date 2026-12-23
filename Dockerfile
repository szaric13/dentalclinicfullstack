# Builds the deployable image: the Spring Boot application with the React frontend inside.

FROM node:22-alpine AS frontend
WORKDIR /frontend
COPY dentafront/dental-clinic-app/package.json dentafront/dental-clinic-app/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY dentafront/dental-clinic-app/ ./
# Relative, because the API is served from the same origin.
RUN VITE_API_BASE_URL=/api npm run build

FROM maven:3.9-eclipse-temurin-21 AS backend
WORKDIR /app
COPY dental-clinic/dental-clinic/pom.xml .
RUN mvn -B -q dependency:go-offline
COPY dental-clinic/dental-clinic/src ./src
COPY --from=frontend /frontend/dist/ ./src/main/resources/static/
# Tests need Docker and run in CI before this image is built.
RUN mvn -B -q package -Dmaven.test.skip=true && mv target/dental-clinic-*.jar app.jar \
    && java -Djarmode=tools -jar app.jar extract --layers --launcher --destination extracted

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 --no-create-home app
# Least to most frequently changed, so that a code change replaces only the last layer.
COPY --from=backend /app/extracted/dependencies/ ./
COPY --from=backend /app/extracted/spring-boot-loader/ ./
COPY --from=backend /app/extracted/snapshot-dependencies/ ./
COPY --from=backend /app/extracted/application/ ./
USER app
# Technical timestamps are UTC; appointment times use CLINIC_TIME_ZONE.
ENV TZ=UTC JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=90s --retries=4 \
    CMD ["sh", "-c", "curl -fsS http://localhost:${PORT:-8080}/actuator/health/readiness || exit 1"]
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
