
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests


FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/wms-1.0-SNAPSHOT.jar app.jar
COPY --from=build /app/target/lib ./lib
ENV PORT=8080
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]