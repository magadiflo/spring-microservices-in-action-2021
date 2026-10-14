FROM bellsoft/liberica-openjdk-alpine:25-cds AS build
WORKDIR /build
COPY ./mvnw ./
COPY ./.mvn ./.mvn
COPY ./pom.xml ./
RUN sed -i -e 's/\r$//' ./mvnw && ./mvnw dependency:go-offline
COPY ./src ./src
RUN ./mvnw clean package -DskipTests

FROM bellsoft/liberica-openjre-alpine:25-cds AS extract
WORKDIR /extract
COPY --from=build /build/target/*.jar ./app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --destination extracted

FROM bellsoft/liberica-openjre-alpine:25-cds AS runner
WORKDIR /app
COPY --from=extract /extract/extracted/dependencies ./
COPY --from=extract /extract/extracted/spring-boot-loader ./
COPY --from=extract /extract/extracted/snapshot-dependencies ./
COPY --from=extract /extract/extracted/application ./
# 🏋️ Ejecuta el entrenamiento de caché AOT
RUN java -XX:AOTCacheOutput=app.aot -Dspring.context.exit=onRefresh -jar app.jar
EXPOSE 8080
# 🚀 Inicia la aplicación con el caché AOT habilitado.
# Esta estructura es eficiente para el arranque y compatible con el caché AOT.
ENTRYPOINT ["java", "-XX:AOTCache=app.aot", "-jar", "app.jar"]
