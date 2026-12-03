FROM gradle:8.8-jdk17 AS build
WORKDIR /home/gradle/project
COPY --chown=gradle:gradle build.gradle.kts settings.gradle.kts ./
COPY --chown=gradle:gradle src ./src
RUN gradle --no-daemon build

FROM eclipse-temurin:17-jdk-jammy
ENV JBOSS_HOME=/opt/wildfly
WORKDIR /opt
ADD https://repo.maven.apache.org/maven2/org/wildfly/wildfly-dist/42.0.1.Final/wildfly-dist-42.0.1.Final.zip server.zip
ADD https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.15/postgresql-42.7.15.jar postgresql.jar
COPY deploy/database.cli .
RUN jar xf server.zip && mv wildfly-42.0.1.Final wildfly && chmod +x wildfly/bin/*.sh \
    && wildfly/bin/jboss-cli.sh --file=database.cli && rm server.zip postgresql.jar \
    && chown -R 10001:0 wildfly
COPY --from=build --chown=10001:0 /home/gradle/project/build/libs/web3.war wildfly/standalone/deployments/
USER 10001
CMD ["/opt/wildfly/bin/standalone.sh", "-b", "0.0.0.0"]
