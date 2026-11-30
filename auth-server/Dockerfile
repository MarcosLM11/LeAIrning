FROM maven:3-eclipse-temurin-27 AS build
WORKDIR /src
COPY pom.xml .
COPY src src
RUN --mount=type=cache,target=/root/.m2 mvn -q -B package -DskipTests

FROM eclipse-temurin:27-jre
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && useradd --system --uid 1001 leairning
WORKDIR /app
COPY --from=build /src/target/*.jar app.jar
USER leairning
EXPOSE 9000
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
