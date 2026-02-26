FROM eclipse-temurin:17-jre-alpine

WORKDIR /opt/sync-fb

# Install git
RUN apk add --no-cache git

# Copy application
COPY target/fb-sync-*.jar app.jar

# Create cache directory (will be mounted as volume)
RUN mkdir -p /opt/sync-fb/cache

# Entry point
ENTRYPOINT ["java", "-jar", "app.jar"]
CMD ["--help"]