FROM maven:3.9.6-eclipse-temurin-21

WORKDIR /app

# Copy only what's needed to build/run the app
COPY pom.xml .
COPY src ./src
COPY web ./web
COPY schema.sql .
COPY stock_db.db .

EXPOSE 8080

CMD ["mvn", "jetty:run"]
