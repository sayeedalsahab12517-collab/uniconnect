# Stage 1: build the fat JAR with Maven (dependencies are cached unless pom.xml changes)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -DskipTests package

# Stage 2: slim runtime with only a JRE, running as a non-root user
FROM eclipse-temurin:17-jre
RUN useradd --system --create-home --uid 10001 uniconnect \
    && mkdir -p /app/data \
    && chown -R uniconnect:uniconnect /app
WORKDIR /app
COPY --from=build /build/target/uniconnect.jar /app/uniconnect.jar
USER uniconnect
ENV PORT=8080 \
    UNICONNECT_DB=/app/data/uniconnect.db
VOLUME /app/data
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/uniconnect.jar"]
