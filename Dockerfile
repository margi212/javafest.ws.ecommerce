FROM eclipse-temurin:25-jdk
WORKDIR /app
RUN groupadd -r appgroup && useradd -r -g appgroup appuser
COPY build/libs/*.jar app.jar
RUN chown appuser:appgroup app.jar
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]