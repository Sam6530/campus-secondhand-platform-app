FROM node:22-alpine AS web
WORKDIR /src/frontend
COPY frontend/package*.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

FROM node:22-alpine AS frontend
WORKDIR /web
COPY --from=web /src/frontend/dist ./dist
COPY frontend/serve.mjs ./
USER node
CMD ["node","serve.mjs"]

FROM maven:3.9-eclipse-temurin-17 AS java
WORKDIR /src/backend
COPY backend/pom.xml ./
COPY backend/src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre AS backend
WORKDIR /app
COPY --from=java /src/backend/target/campus-resale-backend.jar app.jar
ENV SERVER_ADDRESS=0.0.0.0
EXPOSE 18080
ENTRYPOINT ["java","-Dfile.encoding=UTF-8","-jar","app.jar"]
