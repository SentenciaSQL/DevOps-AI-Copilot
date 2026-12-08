FROM maven:3.10.2-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml /build/pom.xml
COPY core-domain /build/core-domain
COPY security /build/security
COPY integrations /build/integrations
COPY api-service /build/api-service
RUN mvn -pl api-service -am clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/api-service/target/api-service-0.1.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
