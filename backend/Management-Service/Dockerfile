FROM eclipse-temurin:25-jdk AS build

WORKDIR /workspace

COPY Management-Service/.mvn Management-Service/.mvn
COPY Management-Service/mvnw Management-Service/mvnw.cmd Management-Service/pom.xml Management-Service/
COPY engine/pom.xml engine/pom.xml
COPY engine/src engine/src
COPY Management-Service/src Management-Service/src

RUN chmod +x Management-Service/mvnw
RUN ./Management-Service/mvnw -f engine/pom.xml clean install -DskipTests
RUN ./Management-Service/mvnw -f Management-Service/pom.xml clean package -DskipTests

FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /workspace/Management-Service/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
