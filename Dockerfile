# 1. Start with a lightweight Java runtime image
FROM eclipse-temurin:17-jre-alpine

# 2. Set the working folder inside the container
WORKDIR /app

# 3. Copy your built JAR file from the target folder into the container
COPY target/task-manager-0.0.1-SNAPSHOT.jar app.jar

# 4. Expose the port your Java application runs on
EXPOSE 8080

# 5. Run the Java application
ENTRYPOINT ["java", "-jar", "app.jar"]
