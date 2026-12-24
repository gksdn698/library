# 1) 빌드: JDK 11 + Maven
FROM maven:3.9-eclipse-temurin-11 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -Dmaven.test.skip=true package

# 2) 실행: Tomcat 9 (javax 패키지를 쓰므로 10 이상은 안 됨)
FROM tomcat:9.0-jdk11-temurin
COPY --from=build /app/target/*.war webapps/library.war
# 샘플 도서 표지
COPY docker/sample-files /storage
