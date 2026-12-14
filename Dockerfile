# ==============================================================================
# Stage 1: Build WAR with Maven + JDK 17 (targeting Java 8 bytecode from pom.xml)
# ==============================================================================
FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /build

# Copy pom.xml first and download dependencies for better Docker layer caching
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Copy application source and package the WAR
COPY src ./src
RUN mvn -B -DskipTests clean package \
    && cp target/*.war /build/app.war

# ==============================================================================
# Stage 2: Run on Apache Tomcat 9 + Temurin JRE 17 (native TLS 1.2/1.3 & CA roots)
# ==============================================================================
FROM tomcat:9-jre17-temurin-jammy

# Deploy application as ROOT.war so it is served at /
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=builder /build/app.war /usr/local/tomcat/webapps/ROOT.war

# Enable ${ENV_VAR:-default} substitution in Tomcat XML configs (server.xml)
# Patch HTTP Connector to bind Render's dynamic $PORT (default 8080 locally)
# Add RemoteIpValve inside <Host> so HTTPS redirects/scheme work behind TLS proxies
RUN printf '\norg.apache.tomcat.util.digester.PROPERTY_SOURCE=org.apache.tomcat.util.digester.EnvironmentPropertySource\n' \
        >> /usr/local/tomcat/conf/catalina.properties \
    && sed -i 's|<Connector port="8080" protocol="HTTP/1.1"|<Connector port="${PORT:-8080}" protocol="HTTP/1.1"|' \
        /usr/local/tomcat/conf/server.xml \
    && sed -i 's|</Host>|        <Valve className="org.apache.catalina.valves.RemoteIpValve" protocolHeader="X-Forwarded-Proto" remoteIpHeader="X-Forwarded-For" />\n      </Host>|' \
        /usr/local/tomcat/conf/server.xml \
    && grep -Fq 'org.apache.tomcat.util.digester.EnvironmentPropertySource' /usr/local/tomcat/conf/catalina.properties \
    && grep -Fq 'port="${PORT:-8080}" protocol="HTTP/1.1"' /usr/local/tomcat/conf/server.xml \
    && grep -Fq 'className="org.apache.catalina.valves.RemoteIpValve"' /usr/local/tomcat/conf/server.xml

# Prepare writable upload directory for resource images
RUN mkdir -p /tmp/campus-lab-uploads && chmod 777 /tmp/campus-lab-uploads

# Container-safe JVM heap limits for 512 MB free-tier instances (e.g., Render Free)
ENV CATALINA_OPTS="-Xms128m -Xmx320m -XX:+UseContainerSupport"
ENV LAB_UPLOAD_DIR="/tmp/campus-lab-uploads"
ENV PORT="8080"

EXPOSE 8080

CMD ["catalina.sh", "run"]
