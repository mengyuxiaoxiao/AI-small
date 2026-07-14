FROM maven:3.8.8-amazoncorretto AS builder
WORKDIR /workspace
RUN for mod in common gateway user-service product-service order-service stock-service seckill-service pay-service; do mkdir -p /workspace/$mod && echo '<project><modelVersion>4.0.0</modelVersion><groupId>com.ecommerce</groupId><artifactId>'$mod'</artifactId><version>1.0.0-SNAPSHOT</version></project>' > /workspace/$mod/pom.xml; done
COPY settings.xml .
COPY pom.xml .
COPY product-service/pom.xml ./product-service/
RUN mvn dependency:go-offline -B -s settings.xml -pl product-service -am
COPY . .
RUN mvn clean package -DskipTests -s settings.xml -pl product-service -am
FROM amazoncorretto:17
WORKDIR /app
COPY --from=builder /workspace/product-service/target/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java","-Xms256m","-Xmx256m","-jar","app.jar"]                
