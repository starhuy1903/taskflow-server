# Base image — always be specific about the tag
FROM eclipse-temurin:21-jdk-alpine AS build
# Set working directory inside the container
WORKDIR /app
RUN apk add --no-cache maven

# Copy dependency files FIRST (layer cache optimization)
COPY pom.xml .
# Install deps — this layer is cached as long as package.json doesn't change
RUN mvn dependency:go-offline -q

COPY src ./src
RUN mvn -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
