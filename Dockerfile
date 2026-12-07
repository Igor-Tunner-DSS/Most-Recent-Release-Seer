# first stage: Building class files using maven
FROM maven:3.10.2-eclipse-temurin-25 AS build

WORKDIR /app/demo/
COPY demo/pom.xml .
# ensures dependencies only install once
RUN --mount=type=cache,target=/root/.m2 \
mvn dependency:go-offline --batch-mode
COPY demo/src ./src
RUN --mount=type=cache,target=/root/.m2 \
    --mount=type=cache,target=/app/target \
    mvn package -DskipTests --batch-mode && \
    cp /app/demo/target/*.jar /app/demo/app.jar

# second stage: Create runtime image with java 25
FROM eclipse-temurin:25-jre AS package
WORKDIR /app/demo
COPY --from=build /app/demo/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT [ "java", "--enable-native-access=ALL-UNNAMED", "-jar", "app.jar" ]
