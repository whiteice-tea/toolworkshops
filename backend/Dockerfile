FROM m.daocloud.io/docker.io/library/maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /build

COPY pom.xml ./
COPY src ./src

RUN mvn -q -DskipTests package

FROM m.daocloud.io/docker.io/library/eclipse-temurin:17-jre-jammy

ENV LANG=zh_CN.UTF-8 \
    LC_ALL=zh_CN.UTF-8

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
       libreoffice \
       ffmpeg \
       python3 \
       python3-pip \
       fontconfig \
       locales \
       fonts-noto-cjk \
       fonts-wqy-zenhei \
       fonts-wqy-microhei \
       fonts-arphic-uming \
       fonts-arphic-ukai \
       fonts-dejavu-core \
    && python3 -m pip install --no-cache-dir pdf2docx \
    && locale-gen zh_CN.UTF-8 \
    && fc-cache -fv \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY --from=build /build/target/toolworkshop-backend-0.1.0.jar /app/app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
