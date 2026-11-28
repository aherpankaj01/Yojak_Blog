FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

ENV MVN_FLAGS="-B -Daether.connector.http.retryHandler.count=8 -Daether.connector.http.retryHandler.interval=10000 -Daether.connector.http.retryHandler.intervalMax=60000"

COPY pom.xml .
RUN set -e; n=0; until mvn $MVN_FLAGS dependency:go-offline; do n=$((n+1)); [ $n -ge 5 ] && exit 1; echo "Maven download failed, retry $n in 30s"; sleep 30; done

COPY src ./src
RUN mvn $MVN_FLAGS clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/backend-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-Xmx1024m", "-jar", "app.jar"]