# ── Stage 1: build with Maven (JDK 17) ──
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline || true
COPY src ./src
RUN mvn -B clean package -DskipTests

# ── Stage 2: runtime (JRE 17) ──
FROM eclipse-temurin:17-jre
ENV PARAMS=""
ENV TZ=PRC
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone
COPY --from=builder /build/target/vshop-mall.jar /vshop-mall.jar
EXPOSE 8091
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /vshop-mall.jar $PARAMS"]
