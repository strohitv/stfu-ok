# STFU-OK Playlistservice: server guide

The STFU-OK Playlistservice adds uploaded videos to their playlists later,
when YouTube lets it, also while stfu-ok is not running. On a desktop
computer, stfu-ok and the control program set it up for you: the question
"Benutzerdienst / Systemdienst" when it starts, and the menu "Dienst" of the
control program. This guide is for every other case: a server, a machine
without a desktop, another init system, FreeBSD or a container.

## What you need

- Java 25 (a JRE is enough), for example `apt install openjdk-25-jre-headless`,
  `apk add openjdk25-jre-headless`, `pkg install openjdk25` or Eclipse
  Temurin.
- `stfu-ok-playlistservice.jar` from the release of stfu-ok you use (both
  always have the same version). The examples keep it in
  `/opt/stfu-ok-playlistservice/`.
- An instance folder the service owns. It holds the settings
  (`playlistservice.properties`), the access key (`access-key`), the
  certificate (`tls/`), the database, the tokens, backups and the logs. The
  examples use `/var/lib/stfu-ok-playlistservice`.

## Running by hand

```sh
java -jar /opt/stfu-ok-playlistservice/stfu-ok-playlistservice.jar \
    --stfuok.playlistservice.folder=/var/lib/stfu-ok-playlistservice
```

The service runs in the foreground until Ctrl+C or SIGTERM. The first start
creates the access key and a self-signed certificate and logs the
certificate's fingerprint. In stfu-ok (or the control program) enter the
address `https://<server>:45892` and the content of the file `access-key`,
and compare the fingerprint when it asks. A refused start ends with exit
code 1 and one line saying why.

Every ready file below adds `--stfuok.playlistservice.managed`: it tells the
service that a service manager started it, so it never asks whether it
should be set up as a service.

## A dedicated account

On a server, run the service as an account of its own that can log in
nowhere and owns only the instance folder:

```sh
useradd --system --home-dir /var/lib/stfu-ok-playlistservice --shell /usr/sbin/nologin stfu-ok-playlistservice
mkdir -p /var/lib/stfu-ok-playlistservice
chown stfu-ok-playlistservice: /var/lib/stfu-ok-playlistservice
chmod 700 /var/lib/stfu-ok-playlistservice
```

(Alpine: `adduser -S -D -H -h /var/lib/stfu-ok-playlistservice -s /sbin/nologin stfu-ok-playlistservice`;
FreeBSD: `pw useradd stfu-ok-playlistservice -d /var/lib/stfu-ok-playlistservice -s /usr/sbin/nologin`.)

Such an account has no secret store of the operating system, so the service
keeps the YouTube tokens in its token file, readable by the account only,
and says so in its log. That is the normal case on a server.

## Service managers

Each file starts the service with the same arguments as the definitions the
setup writes on a desktop, starts it again after a failure where the system
can do that, and runs it as the account `stfu-ok-playlistservice` where it is
a system service. Change the paths if yours differ.

| System | File | Install it as |
|---|---|---|
| systemd, system service | [systemd/system/stfu-ok-playlistservice.service](../packaging/playlistservice/systemd/system/stfu-ok-playlistservice.service) | `/etc/systemd/system/stfu-ok-playlistservice.service`, then `systemctl daemon-reload` and `systemctl enable --now stfu-ok-playlistservice` |
| systemd, user service | [systemd/user/stfu-ok-playlistservice.service](../packaging/playlistservice/systemd/user/stfu-ok-playlistservice.service) | `~/.config/systemd/user/stfu-ok-playlistservice.service`, then `systemctl --user daemon-reload`, `systemctl --user enable --now stfu-ok-playlistservice` and, to run without a login, `loginctl enable-linger` |
| OpenRC (Alpine, Gentoo) | [openrc/stfu-ok-playlistservice](../packaging/playlistservice/openrc/stfu-ok-playlistservice) | `/etc/init.d/stfu-ok-playlistservice`, then `rc-update add stfu-ok-playlistservice default` and `rc-service stfu-ok-playlistservice start` |
| runit (Void) | [runit/run](../packaging/playlistservice/runit/run) | `/etc/sv/stfu-ok-playlistservice/run`, then `ln -s /etc/sv/stfu-ok-playlistservice /var/service/` |
| s6 | [s6/run](../packaging/playlistservice/s6/run) | the `run` file of a service directory `stfu-ok-playlistservice` in your scan directory |
| dinit | [dinit/stfu-ok-playlistservice](../packaging/playlistservice/dinit/stfu-ok-playlistservice) | `/etc/dinit.d/stfu-ok-playlistservice`, then `dinitctl enable stfu-ok-playlistservice` |
| SysV init | [sysv/stfu-ok-playlistservice](../packaging/playlistservice/sysv/stfu-ok-playlistservice) | `/etc/init.d/stfu-ok-playlistservice`, then `update-rc.d stfu-ok-playlistservice defaults` (or your system's tool); SysV init does not start it again after a failure |
| FreeBSD rc.d | [freebsd/stfu_ok_playlistservice](../packaging/playlistservice/freebsd/stfu_ok_playlistservice) | `/usr/local/etc/rc.d/stfu_ok_playlistservice`, then `sysrc stfu_ok_playlistservice_enable=YES` and `service stfu_ok_playlistservice start` |
| macOS, at login | [launchd/agent/ink.stroh.stfu-ok-playlistservice.plist](../packaging/playlistservice/launchd/agent/ink.stroh.stfu-ok-playlistservice.plist) | `~/Library/LaunchAgents/`, then `launchctl bootstrap gui/$(id -u) ~/Library/LaunchAgents/ink.stroh.stfu-ok-playlistservice.plist` |
| macOS, at system start | [launchd/daemon/ink.stroh.stfu-ok-playlistservice.plist](../packaging/playlistservice/launchd/daemon/ink.stroh.stfu-ok-playlistservice.plist) | `/Library/LaunchDaemons/` (owner root), then `sudo launchctl bootstrap system /Library/LaunchDaemons/ink.stroh.stfu-ok-playlistservice.plist` |
| Windows, at system start | [windows/stfu-ok-playlistservice-task.xml](../packaging/playlistservice/windows/stfu-ok-playlistservice-task.xml) | in an administrator prompt: `schtasks /Create /TN "STFU-OK Playlistservice (System)" /XML stfu-ok-playlistservice-task.xml` |

The macOS and Windows files run the service as you: replace `YOUR-NAME`
(Windows: `YOUR-COMPUTER\YOUR-NAME`) and, on Windows, the Java path. The
OpenRC, dinit and SysV files write the console output to
`logs/console.log` in the instance folder; the service's own log is
`logs/playlistservice.log` everywhere.

## Certificates and reverse proxies

The service always speaks HTTPS. Without settings it uses its self-signed
certificate, which the clients trust by its fingerprint. To use a
certificate of your own, for example from Let's Encrypt, set in
`playlistservice.properties`:

```properties
stfuok.playlistservice.tls.certificate=/etc/letsencrypt/live/playlists.example.org/fullchain.pem
stfuok.playlistservice.tls.private-key=/etc/letsencrypt/live/playlists.example.org/privkey.pem
```

(the account must be able to read both files; a PKCS#12 keystore works too
with `stfuok.playlistservice.tls.keystore` and a password file or the variable
`STFUOK_PLAYLISTSERVICE_TLS_KEYSTORE_PASSWORD`). Restart the service after the
certificate was renewed.

Or keep the service on this machine only and put a reverse proxy in front
of it, which handles the certificate. The proxy must forward the
`Authorization` header (it carries the access key):

- nginx: [proxy/nginx.conf](../packaging/playlistservice/proxy/nginx.conf)
- Caddy (gets the certificate itself): [proxy/Caddyfile](../packaging/playlistservice/proxy/Caddyfile)

## Opening the port

By default the service only accepts connections from this machine. For
other computers set in `playlistservice.properties`:

```properties
stfuok.playlistservice.server.reachable-from-other-computers=true
```

and open the port (45892, or `stfuok.playlistservice.server.port`) in the
firewall, for example `ufw allow 45892/tcp` or
`firewall-cmd --permanent --add-port=45892/tcp && firewall-cmd --reload`.
Behind a reverse proxy on the same machine, leave it off and open only the
proxy's port.

## The container

[docker/Dockerfile](../packaging/playlistservice/docker/Dockerfile) builds an
image on Eclipse Temurin 25 (JRE) with the JAR in `/opt` and the instance
folder as the volume `/data`. It runs as a non-root account and is reachable
from other computers inside the container (the published port decides who
gets in). Put the release JAR next to it and build it yourself:

```sh
docker build -t stfu-ok-playlistservice .
docker run -d --restart unless-stopped -p 45892:45892 -v stfu-ok-playlistservice:/data stfu-ok-playlistservice
```

or with [docker/compose.yaml](../packaging/playlistservice/docker/compose.yaml):
`docker compose up -d`. The access key is in the volume:
`docker compose exec playlistservice cat /data/access-key`.

## Updates

The service does not update itself. Replace the JAR with
the one of the new release (or let your package manager do it) and restart
the service. The instance folder stays; the database is migrated at the
first start, with a backup first. For the container, rebuild the image with
the new JAR and recreate the container; the volume stays.
