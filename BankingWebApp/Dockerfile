FROM eclipse-temurin:17-jdk AS build

WORKDIR /app
COPY src ./src
RUN mkdir out && find src/main/java -name "*.java" > sources.txt && javac -d out @sources.txt

FROM eclipse-temurin:17-jre

WORKDIR /app
COPY --from=build /app/out ./out
COPY src/main/resources ./src/main/resources

ENV PORT=8080
ENV DATA_DIR=/app/data
EXPOSE 8080

CMD ["java", "-cp", "out", "com.novabank.App"]
