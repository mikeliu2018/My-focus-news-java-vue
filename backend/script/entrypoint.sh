#!/bin/sh

# Set devtools enabled JVM argument
export SPRING_BOOT_RUN_JVM_ARGUMENTS="-Dspring.devtools.restart.enabled=true"

# Start the Spring Boot application in the background
mvn spring-boot:run &

# Get the PID of the maven process (or the java process it spawns)
# In a simple container entrypoint like this, just waiting might be enough,
# but for robust handling we'll let it run.

# Start watching for file changes
echo "Starting file watcher..."
while true; do
  # Block until a modification is detected in the source directory (Java and Resources)
  inotifywait -r -e modify,create,delete /app/src/main/java /app/src/main/resources

  echo "File change detected. Recompiling..."

  # Run compile and resources:resources to update target directory
  # This triggers Spring Boot DevTools restart (for Java) or LiveReload (for resources)
  mvn compile resources:resources -DskipTests

  echo "Recompilation complete. Spring Boot DevTools should trigger restart."
done
