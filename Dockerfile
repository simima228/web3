FROM gradle:8.8-jdk17 AS build

WORKDIR /home/gradle/project
COPY --chown=gradle:gradle build.gradle.kts settings.gradle.kts ./
COPY --chown=gradle:gradle libs ./libs
COPY --chown=gradle:gradle src ./src
RUN gradle --offline --no-daemon jar

FROM eclipse-temurin:17-jre-jammy

WORKDIR /app
COPY --from=build /home/gradle/project/build/libs/fcgi-server.jar ./fcgi-server.jar
USER 10001:10001
EXPOSE 9000
ENTRYPOINT ["java", "-DFCGI_PORT=9000", "-jar", "/app/fcgi-server.jar"]
