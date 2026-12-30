# Une seule recette pour les six services. L'argument SERVICE choisit le module à déployer.

# 1. Compilation de tous les modules (étape partagée, exécutée une seule fois)
FROM maven:3.9-eclipse-temurin-21 AS compilation
WORKDIR /projet
COPY . .
RUN mvn -q -B -DskipTests package

# Le pilote PostgreSQL, à part pour rester en cache quand le code change
FROM maven:3.9-eclipse-temurin-21 AS pilote
RUN mvn -q -B dependency:copy -Dartifact=org.postgresql:postgresql:42.7.15 \
    -DoutputDirectory=/pilote -Dmdep.stripVersion=true

# 2. WildFly avec le pilote PostgreSQL et la source de données
FROM eclipse-temurin:21-jdk AS serveur
ADD --checksum=sha256:c481c58b9e090fa34e3e06ebe5fea56b8dd2793fc7afc76757818b5e01a6cdc5 \
    https://github.com/wildfly/wildfly/releases/download/42.0.1.Final/wildfly-42.0.1.Final.tar.gz /tmp/wildfly.tar.gz
COPY --from=pilote /pilote/postgresql.jar /tmp/postgresql.jar
COPY docker/configurer.cli /tmp/configurer.cli
RUN useradd --system --create-home --home-dir /opt/wildfly wildfly \
 && tar xzf /tmp/wildfly.tar.gz -C /opt/wildfly --strip-components=1 \
 && /opt/wildfly/bin/jboss-cli.sh --file=/tmp/configurer.cli \
 && rm -rf /tmp/* /opt/wildfly/standalone/configuration/standalone_xml_history \
 && chown -R wildfly /opt/wildfly

# 3. Un service
FROM eclipse-temurin:21-jdk
ARG SERVICE
RUN useradd --system --home-dir /opt/wildfly wildfly
COPY --from=serveur --chown=wildfly /opt/wildfly /opt/wildfly
COPY --from=compilation --chown=wildfly /projet/${SERVICE}/target/${SERVICE}.war /opt/wildfly/standalone/deployments/
USER wildfly
EXPOSE 8080
CMD ["/opt/wildfly/bin/standalone.sh", "-b", "0.0.0.0"]
