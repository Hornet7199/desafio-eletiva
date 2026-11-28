# ---------- Etapa 1: compilar e testar com Maven + JDK 21 ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
ENV MAVEN_OPTS="-Xmx512m"
COPY pom.xml .
COPY src ./src
# O cache do ~/.m2 evita baixar as dependencias de novo a cada build
RUN --mount=type=cache,target=/root/.m2 mvn -B package

# ---------- Etapa 2: imagem final, so com o JRE ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system smartenergy && useradd --system --gid smartenergy smartenergy
COPY --from=build /app/target/smartenergy-0.0.1-SNAPSHOT.jar app.jar
USER smartenergy
EXPOSE 8080
ENV JAVA_OPTS="-Xms64m -Xmx256m"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
