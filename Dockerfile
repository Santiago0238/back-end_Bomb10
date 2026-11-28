# Imagen del back-end SIG-SAMA para Render (o cualquier servicio con Docker).
# 1) Compila con Maven  2) Ejecuta solo el .jar con un JRE 17 liviano.

FROM maven:3.9-eclipse-temurin-17 AS compilacion
WORKDIR /app
# Primero el pom: las dependencias quedan en caché si solo cambia el código.
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
# Los tests necesitan una base de datos local; se ejecutan en el PC, no aquí.
# Sin -q: si algo falla, el log de Render muestra el error completo del compilador.
RUN mvn -B package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=compilacion /app/target/*.jar app.jar
# Render asigna el puerto en PORT (application.properties: server.port=${PORT:8080}).
EXPOSE 8080
# Plan gratuito de Render: 512 MB de RAM.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
