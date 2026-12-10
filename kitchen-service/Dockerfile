# Build from the repository root:  docker build -f kitchen-service/Dockerfile .
# (docker compose does this for you.)
FROM docker.io/library/maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
# The whole source tree is copied because the root pom lists every module and
# Maven needs them all to read the project (.dockerignore keeps build output out).
COPY . .
# Only this service and the shared contracts are compiled and packaged (NFR-1).
RUN mvn -q -B -pl kitchen-service -am package -DskipTests

FROM docker.io/library/eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /src/kitchen-service/target/kitchen-service.jar app.jar
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
