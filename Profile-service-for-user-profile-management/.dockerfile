# stage 1, build
FROM maven:3.9.4-eclipse-temurin-21 AS builder
WORKDIR /build
COPY . .
RUN mvn clean package -DskipTests

#STAGE 2 run the application
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /build/target/Profile-service-for-user-profile-management-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8011

#env variables
ENV SERVER_PORT=8011
ENV SPRING_PROFILES_ACTIVE=default
ENV EUREKA_INSTANCE_PREFER_IP_ADDRESS=true

#health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=40s --retries=3 \
CMD wget --quiet --tries=1 --spider http://localhost:8011/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
