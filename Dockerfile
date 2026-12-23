FROM maven:3-amazoncorretto-25 AS build
WORKDIR /workspace
COPY .mvn .mvn
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -q -DskipTests package

FROM amazoncorretto:25-alpine
WORKDIR /app
RUN adduser -S -u 10001 app
COPY --from=build /workspace/target/opo-agent-*.jar app.jar
USER app
ENTRYPOINT ["java", "-jar", "app.jar"]
