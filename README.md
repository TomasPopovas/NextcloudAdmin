<div align="center">

<img src="docs/orbit-icon.svg" width="112" alt="Orbit icon">

# Orbit

**Nextcloud administration in your pocket**

[![Build](https://github.com/TomasPopovas/orbit-nextcloud-admin/actions/workflows/build.yml/badge.svg)](https://github.com/TomasPopovas/orbit-nextcloud-admin/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/TomasPopovas/orbit-nextcloud-admin?label=release)](https://github.com/TomasPopovas/orbit-nextcloud-admin/releases/latest)
![Nextcloud 33+](https://img.shields.io/badge/Nextcloud-33%2B-0082c9)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3ddc84)
[![License: AGPL-3.0](https://img.shields.io/badge/license-AGPL--3.0-blue)](LICENSE)

[English](#english) · [Deutsch](#deutsch) · [Русский](#русский)

<br>

<img src="docs/screenshots/phone-overview.png" width="170" alt="Overview">&nbsp;
<img src="docs/screenshots/phone-users.png" width="170" alt="People">&nbsp;
<img src="docs/screenshots/phone-user.png" width="170" alt="User profile">&nbsp;
<img src="docs/screenshots/phone-servers.png" width="170" alt="Servers">

</div>

---

## English

Orbit is an Android app for Nextcloud administrators. Check how a server is doing, manage people and groups, and change server settings from your phone, tablet or foldable — without opening the web admin panel.

### Why Orbit exists, and how it's made

I look after several Nextcloud servers, and admin requests often reach me on the road: there's no laptop at hand, or getting it out, connecting and finding the right page takes longer than the task itself. Orbit is the tool I was missing — everyday admin tasks from the phone in seconds.

Orbit is built with substantial help from an AI coding assistant (Claude). The idea, the design decisions, testing and maintenance are mine, and I use Orbit on my own production servers. The full source code of the app and the server companion is open, so you can check exactly what it does.

### Features

- **Overview** — server status, number of users, users active in the last 24 hours, free space, accounts that ran out of quota or are disabled. Also available as a **home-screen widget**.
- **People** — search and filters, full profile, quota and storage use, group and group-admin membership; create, edit, disable, delete, reset password, send the welcome e-mail.
- **Groups** — members and group admins; create, rename, delete, add and remove members.
- **Server settings** — sharing, password policy and enforced 2FA, federation, default quota and background jobs, theming, apps on/off, and `config.php` values (mail server, logging, sessions, previews…).
- **Several servers** — switch between them in one tap, with a live reachability check.
- **Safe by design** — settings that could cut the phone off from the server (`maintenance`, `trusted_domains`) are read-only and can be changed on the server only; core apps cannot be disabled from the app.
- **Liquid-glass interface** — dark and light theme; a sidebar and list + details layout on tablets and unfolded foldables.
- **English, German and Russian** — follows the system language (or the per-app language on Android 13+).
- **Demo mode** — try everything with sample data, no server needed.

### Screenshots

<p>
<img src="docs/screenshots/phone-overview-light.png" width="180" alt="Overview, light">&nbsp;
<img src="docs/screenshots/phone-groups.png" width="180" alt="Groups">&nbsp;
<img src="docs/screenshots/phone-settings.png" width="180" alt="Server settings">&nbsp;
<img src="docs/screenshots/phone-system.png" width="180" alt="config.php">
</p>
<p>
<img src="docs/screenshots/tablet-user.png" width="420" alt="Tablet: people">&nbsp;
<img src="docs/screenshots/tablet-overview.png" width="420" alt="Tablet: overview">
</p>

### Requirements

- Android 8.0 or newer
- Nextcloud **33 or newer**, reachable over HTTPS
- An account in the `admin` group
- Optional but recommended: the **ncadmin_api** companion app on the server (see below). Without it everything is read-only, because Nextcloud requires password confirmation for every change and an app password cannot provide it.

### Install the app

1. Download `Orbit-<version>.apk` from the [latest release](https://github.com/TomasPopovas/orbit-nextcloud-admin/releases/latest).
2. Open it on the phone and allow installing apps from this source.
3. Enter your server address and sign in in the browser (Login Flow v2). Works with 2FA and SSO.

If an earlier test build (“NC Admin”, `build-N`) is installed, uninstall it first — it was signed with a different key.

### Install the companion app (server)

Run on the Nextcloud server; replace `/var/www/nextcloud` with your Nextcloud directory and `www-data` with the web-server user.

```bash
cd /var/www/nextcloud
curl -fL -o /tmp/ncadmin_api.tar.gz \
  https://github.com/TomasPopovas/orbit-nextcloud-admin/releases/latest/download/ncadmin_api.tar.gz
sudo tar -xzf /tmp/ncadmin_api.tar.gz -C apps        # or custom_apps, if you use it
sudo chown -R www-data:www-data apps/ncadmin_api
sudo -u www-data php occ app:enable ncadmin_api
```

Rollback (removes the companion, the app goes back to read-only):

```bash
sudo -u www-data php occ app:disable ncadmin_api
sudo rm -rf /var/www/nextcloud/apps/ncadmin_api
```

Update: repeat the installation (the folder is overwritten), then `occ app:disable ncadmin_api && occ app:enable ncadmin_api`. Do not use `occ upgrade` for this — it also updates every other app from the store. Details and API: [server-app/README.md](server-app/README.md).

### Security and privacy

- Sign-in uses **Login Flow v2**: the app receives an app password and never sees the admin password. You can revoke it any time in *Personal settings → Security*.
- App passwords are stored only on the device, encrypted (AES-256-GCM, key in the Android Keystore).
- HTTPS only. No analytics, no ads, no third-party services — the app talks only to your servers.
- The companion app does not weaken authentication: only a signed-in administrator can use it, and its `config.php` allow-list contains no database credentials, secrets or paths.

### Build from source

JDK 17 and the Android SDK (API 35) are required.

```bash
./gradlew assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

Every push is built by GitHub Actions. Releases are created from tags `vX.Y.Z` (or via *Actions → Build → Run workflow* with a version); the release gets the APK, `ncadmin_api.tar.gz` and the notes from `docs/releases/`. Screenshots are produced by the *Screenshots* workflow in demo mode.

Tech: Kotlin, Jetpack Compose, OkHttp, kotlinx.serialization; no Google Play Services.

### License

Orbit and the ncadmin_api companion are free software under the [GNU Affero General Public License v3.0](LICENSE) — the same licence as Nextcloud.

---

## Deutsch

Orbit ist eine Android-App für Nextcloud-Administratoren. Behalten Sie den Zustand des Servers im Blick, verwalten Sie Benutzer und Gruppen und ändern Sie Servereinstellungen auf Smartphone, Tablet oder Foldable — ohne die Web-Administration zu öffnen.

### Warum es Orbit gibt und wie es entsteht

Ich betreue mehrere Nextcloud-Server, und Admin-Anfragen erreichen mich oft unterwegs: Es ist kein Laptop zur Hand, oder ihn auszupacken, sich zu verbinden und die richtige Seite zu finden dauert länger als die Aufgabe selbst. Orbit ist das Werkzeug, das mir gefehlt hat — alltägliche Admin-Aufgaben in Sekunden vom Telefon aus.

Orbit entsteht mit umfangreicher Hilfe eines KI-Programmierassistenten (Claude). Die Idee, die Designentscheidungen, das Testen und die Pflege liegen bei mir, und ich nutze Orbit auf meinen eigenen Produktivservern. Der vollständige Quellcode der App und der Server-Begleit-App ist offen, sodass Sie genau prüfen können, was sie tut.

### Funktionen

- **Übersicht** — Serverstatus, Anzahl der Benutzer, aktive Benutzer der letzten 24 Stunden, freier Speicher, Konten mit vollem Kontingent oder deaktivierte Konten. Auch als **Widget für den Startbildschirm**.
- **Personen** — Suche und Filter, vollständiges Profil, Kontingent und Speichernutzung, Gruppen- und Gruppenadmin-Mitgliedschaften; anlegen, bearbeiten, deaktivieren, löschen, Passwort zurücksetzen, Willkommens-E-Mail senden.
- **Gruppen** — Mitglieder und Gruppenadmins; anlegen, umbenennen, löschen, Mitglieder hinzufügen und entfernen.
- **Servereinstellungen** — Freigabe, Passwortrichtlinie und erzwungene 2FA, Federation, Standard-Kontingent und Hintergrundjobs, Design, Apps ein/aus sowie `config.php`-Werte (Mailserver, Logging, Sitzungen, Vorschauen…).
- **Mehrere Server** — Wechsel mit einem Tipp, mit Live-Erreichbarkeitsprüfung.
- **Sicher konzipiert** — Einstellungen, die das Telefon vom Server aussperren könnten (`maintenance`, `trusted_domains`), sind schreibgeschützt und nur auf dem Server änderbar; Kern-Apps lassen sich in der App nicht deaktivieren.
- **Liquid-Glass-Oberfläche** — helles und dunkles Design; Seitenleiste und Liste + Details auf Tablets und aufgeklappten Foldables.
- **Englisch, Deutsch und Russisch** — folgt der Systemsprache (oder der App-Sprache ab Android 13).
- **Demo-Modus** — alles mit Beispieldaten ausprobieren, ohne Server.

### Voraussetzungen

- Android 8.0 oder neuer
- Nextcloud **33 oder neuer**, per HTTPS erreichbar
- Ein Konto in der Gruppe `admin`
- Optional, aber empfohlen: die Begleit-App **ncadmin_api** auf dem Server (siehe unten). Ohne sie ist alles schreibgeschützt, weil Nextcloud für jede Änderung eine Passwortbestätigung verlangt, die ein App-Passwort nicht liefern kann.

### App installieren

1. `Orbit-<Version>.apk` aus dem [neuesten Release](https://github.com/TomasPopovas/orbit-nextcloud-admin/releases/latest) herunterladen.
2. Auf dem Telefon öffnen und die Installation aus dieser Quelle erlauben.
3. Serveradresse eingeben und im Browser anmelden (Login Flow v2). Funktioniert mit 2FA und SSO.

Ist ein früherer Test-Build („NC Admin“, `build-N`) installiert, diesen zuerst deinstallieren — er wurde mit einem anderen Schlüssel signiert.

### Begleit-App installieren (Server)

Auf dem Nextcloud-Server ausführen; `/var/www/nextcloud` durch Ihr Nextcloud-Verzeichnis und `www-data` durch den Webserver-Benutzer ersetzen.

```bash
cd /var/www/nextcloud
curl -fL -o /tmp/ncadmin_api.tar.gz \
  https://github.com/TomasPopovas/orbit-nextcloud-admin/releases/latest/download/ncadmin_api.tar.gz
sudo tar -xzf /tmp/ncadmin_api.tar.gz -C apps        # oder custom_apps, falls verwendet
sudo chown -R www-data:www-data apps/ncadmin_api
sudo -u www-data php occ app:enable ncadmin_api
```

Rückgängig machen (entfernt die Begleit-App, die App ist danach wieder schreibgeschützt):

```bash
sudo -u www-data php occ app:disable ncadmin_api
sudo rm -rf /var/www/nextcloud/apps/ncadmin_api
```

Aktualisieren: Installation wiederholen (der Ordner wird überschrieben), dann `occ app:disable ncadmin_api && occ app:enable ncadmin_api`. Bitte nicht `occ upgrade` verwenden — das aktualisiert auch alle anderen Apps aus dem Store. Details und API: [server-app/README.md](server-app/README.md).

### Sicherheit und Datenschutz

- Die Anmeldung nutzt **Login Flow v2**: Die App erhält ein App-Passwort und sieht das Admin-Passwort nie. Es lässt sich jederzeit unter *Persönliche Einstellungen → Sicherheit* widerrufen.
- App-Passwörter werden nur auf dem Gerät gespeichert, verschlüsselt (AES-256-GCM, Schlüssel im Android Keystore).
- Nur HTTPS. Keine Analyse, keine Werbung, keine Drittanbieter — die App spricht nur mit Ihren Servern.
- Die Begleit-App schwächt die Authentifizierung nicht: Nutzen kann sie nur ein angemeldeter Administrator, und ihre `config.php`-Freigabeliste enthält keine Datenbankzugänge, Geheimnisse oder Pfade.

### Aus dem Quellcode bauen

Benötigt werden JDK 17 und das Android SDK (API 35).

```bash
./gradlew assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

Jeder Push wird von GitHub Actions gebaut. Releases entstehen aus Tags `vX.Y.Z` (oder über *Actions → Build → Run workflow* mit einer Version) und enthalten die APK, `ncadmin_api.tar.gz` und die Notizen aus `docs/releases/`. Die Screenshots erzeugt der Workflow *Screenshots* im Demo-Modus.

Technik: Kotlin, Jetpack Compose, OkHttp, kotlinx.serialization; ohne Google Play Services.

### Lizenz

Orbit und die Begleit-App ncadmin_api sind freie Software unter der [GNU Affero General Public License v3.0](LICENSE) — derselben Lizenz wie Nextcloud.

---

## Русский

Orbit — Android-приложение для администраторов Nextcloud. Следите за состоянием сервера, управляйте пользователями и группами и меняйте параметры сервера с телефона, планшета или складного смартфона — без веб-панели администратора.

### Зачем появился Orbit и как он сделан

Я администрирую несколько серверов Nextcloud, и заявки на админские действия часто приходят, когда я в дороге: ноутбука под рукой нет, а даже если есть — достать его, подключиться и найти нужную страницу дольше, чем выполнить саму задачу. Orbit — инструмент, которого мне не хватало: повседневные задачи администратора с телефона за секунды.

Orbit создаётся с активной помощью ИИ-ассистента для программирования (Claude). Идея, решения по устройству приложения, тестирование и сопровождение — мои, и я сам пользуюсь Orbit на своих рабочих серверах. Исходный код приложения и серверного companion полностью открыт, так что можно проверить, что именно он делает.

### Возможности

- **Обзор** — состояние сервера, число пользователей, активные за последние сутки, свободное место, учётные записи с заполненной квотой и заблокированные. Есть **виджет для рабочего стола**.
- **Люди** — поиск и фильтры, полный профиль, квота и занятое место, группы и администрирование групп; создание, редактирование, блокировка, удаление, смена пароля, приветственное письмо.
- **Группы** — участники и администраторы групп; создание, переименование, удаление, добавление и удаление участников.
- **Параметры сервера** — общий доступ, политика паролей и обязательная 2FA, федерация, квота по умолчанию и фоновые задания, оформление, включение и выключение приложений, параметры `config.php` (почта, логирование, сессии, превью…).
- **Несколько серверов** — переключение в одно касание, с проверкой доступности.
- **Безопасность по умолчанию** — параметры, которые могут отрезать телефон от сервера (`maintenance`, `trusted_domains`), доступны только для чтения и меняются только на сервере; системные приложения из Orbit выключить нельзя.
- **Интерфейс Liquid Glass** — тёмная и светлая тема; боковая панель и режим «список + карточка» на планшетах и раскрытых складных смартфонах.
- **Английский, немецкий и русский** — по языку системы (или языку приложения в Android 13+).
- **Демо-режим** — всё можно попробовать на примере данных, без сервера.

### Требования

- Android 8.0 или новее
- Nextcloud **33 или новее**, доступный по HTTPS
- Учётная запись в группе `admin`
- Желательно: companion-приложение **ncadmin_api** на сервере (см. ниже). Без него всё доступно только для чтения: Nextcloud требует подтверждения пароля для любых изменений, а app-пароль его дать не может.

### Установка приложения

1. Скачайте `Orbit-<версия>.apk` из [последнего релиза](https://github.com/TomasPopovas/orbit-nextcloud-admin/releases/latest).
2. Откройте файл на телефоне и разрешите установку из этого источника.
3. Введите адрес сервера и войдите через браузер (Login Flow v2). Работает с 2FA и SSO.

Если установлена тестовая сборка («NC Admin», `build-N`), сначала удалите её — она подписана другим ключом.

### Установка companion-приложения (сервер)

Выполняется на сервере Nextcloud; замените `/var/www/nextcloud` на каталог вашего Nextcloud, а `www-data` — на пользователя веб-сервера.

```bash
cd /var/www/nextcloud
curl -fL -o /tmp/ncadmin_api.tar.gz \
  https://github.com/TomasPopovas/orbit-nextcloud-admin/releases/latest/download/ncadmin_api.tar.gz
sudo tar -xzf /tmp/ncadmin_api.tar.gz -C apps        # или custom_apps, если используется
sudo chown -R www-data:www-data apps/ncadmin_api
sudo -u www-data php occ app:enable ncadmin_api
```

Откат (companion удаляется, приложение снова работает только на чтение):

```bash
sudo -u www-data php occ app:disable ncadmin_api
sudo rm -rf /var/www/nextcloud/apps/ncadmin_api
```

Обновление: повторите установку (папка перезапишется), затем `occ app:disable ncadmin_api && occ app:enable ncadmin_api`. Не используйте для этого `occ upgrade` — он заодно обновит все остальные приложения из магазина. Подробности и API: [server-app/README.md](server-app/README.md).

### Безопасность и приватность

- Вход по **Login Flow v2**: приложение получает app-пароль и никогда не видит пароль администратора. Его можно отозвать в любой момент в «Личные настройки → Безопасность».
- App-пароли хранятся только на устройстве в зашифрованном виде (AES-256-GCM, ключ в Android Keystore).
- Только HTTPS. Никакой аналитики, рекламы и сторонних сервисов — приложение обращается только к вашим серверам.
- Companion не ослабляет аутентификацию: им может пользоваться только вошедший администратор, а белый список `config.php` не содержит доступа к БД, секретов и путей.

### Сборка из исходников

Нужны JDK 17 и Android SDK (API 35).

```bash
./gradlew assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

Каждый push собирается в GitHub Actions. Релизы создаются из тегов `vX.Y.Z` (или через *Actions → Build → Run workflow* с номером версии) и содержат APK, `ncadmin_api.tar.gz` и описание из `docs/releases/`. Скриншоты делает workflow *Screenshots* в демо-режиме.

Технологии: Kotlin, Jetpack Compose, OkHttp, kotlinx.serialization; без Google Play Services.

### Лицензия

Orbit и companion-приложение ncadmin_api — свободное ПО под лицензией [GNU Affero General Public License v3.0](LICENSE), той же, что у Nextcloud.

---

## Roadmap

Planned, no dates. English · Deutsch · Русский

- **Access control for admins** — the owner sets on the server who may do what in Orbit: full, read-only or custom rights (users, groups, apps, settings sections, `config.php`), with a log of changes made through the app. Applies only to Orbit; in the Nextcloud web interface admins keep their full rights.
- **Zugriffssteuerung für Admins** — der Eigentümer legt auf dem Server fest, was wer in Orbit darf: volle, schreibgeschützte oder benutzerdefinierte Rechte (Benutzer, Gruppen, Apps, Einstellungsbereiche, `config.php`), mit Protokoll der über die App vorgenommenen Änderungen. Gilt nur für Orbit; in der Nextcloud-Weboberfläche behalten Admins ihre vollen Rechte.
- **Ограничение прав администраторов** — владелец на сервере задаёт, что кому можно в Orbit: полный доступ, только чтение или выборочные права (пользователи, группы, приложения, разделы настроек, `config.php`), с журналом изменений, сделанных через приложение. Действует только в Orbit; в веб-интерфейсе Nextcloud администраторы сохраняют полные права.
- **Group admins and delegated admins** — sign-in for group admins and accounts with delegated admin sections, showing only what they are allowed to do.
- **Gruppenadmins und delegierte Admins** — Anmeldung für Gruppenadmins und Konten mit delegierten Admin-Bereichen; angezeigt wird nur, was erlaubt ist.
- **Администраторы групп и делегированные администраторы** — вход для администраторов групп и учётных записей с делегированными разделами администрирования; показываются только доступные им действия.
- **Color schemes** — several accent palettes and dynamic color (Android 12+) in addition to the current dark and light theme.
- **Farbschemata** — mehrere Akzentpaletten und dynamische Farben (Android 12+) zusätzlich zum aktuellen hellen und dunklen Design.
- **Цветовые схемы** — несколько акцентных палитр и динамические цвета (Android 12+) в дополнение к текущей тёмной и светлой теме.
