# STFU-OK Playlistservice in a container (DEC Q305 a): built from the release JAR next to this file.
#   docker build -t stfu-ok-playlistservice .
# The instance folder is the volume /data (access key, settings, tokens, database, logs).
FROM eclipse-temurin:25-jre

RUN groupadd --system stfu-ok-playlistservice \
    && useradd --system --gid stfu-ok-playlistservice --home-dir /data --shell /usr/sbin/nologin stfu-ok-playlistservice \
    && mkdir -p /opt/stfu-ok-playlistservice /data \
    && chown stfu-ok-playlistservice:stfu-ok-playlistservice /data

COPY stfu-ok-playlistservice.jar /opt/stfu-ok-playlistservice/stfu-ok-playlistservice.jar

USER stfu-ok-playlistservice
VOLUME /data
EXPOSE 45892

ENTRYPOINT ["java", "-jar", "/opt/stfu-ok-playlistservice/stfu-ok-playlistservice.jar", "--stfuok.playlistservice.folder=/data", "--stfuok.playlistservice.managed", "--stfuok.playlistservice.server.reachable-from-other-computers=true"]
