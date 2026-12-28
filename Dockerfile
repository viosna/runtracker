#Etap 1: zbudowanie aplikacji (backend razem z plikami frontendu)
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY backend/pom.xml backend/
COPY backend/src backend/src
COPY frontend frontend
RUN mvn -B -ntp -f backend/pom.xml package -DskipTests

#Etap 2: lekki obraz, który tylko uruchamia gotową aplikację
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/backend/target/runtracker-1.0.0.jar app.jar

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-Duser.timezone=Europe/Warsaw", "-jar", "app.jar"]