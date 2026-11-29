# first stage: Building class files using maven
FROM maven:3.10.2-eclipse-temurin-25 AS build

WORKDIR /app/demo
COPY demo .
RUN mvn dependency:go-offline --batch-mode
RUN mvn clean package -DskipTests --batch-mode --offline

# second stage: Create runtime image with java 25
FROM eclipse-temurin:25-jre AS package
WORKDIR /app/demo
COPY --from=build /app/demo/target/*.jar app.jar


ENTRYPOINT [ "java", "-jar", "app.jar" ]
