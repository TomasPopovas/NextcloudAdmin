# ncadmin_api — Orbit companion app for Nextcloud

[English](#english) · [Deutsch](#deutsch) · [Русский](#русский)

## English

Every write call of the Nextcloud Provisioning API (creating or disabling users, changing app config, …) is marked `#[PasswordConfirmationRequired]`, and a session signed in with an app password never gets that confirmation. This small app adds an OCS endpoint `confirm` that sets the confirmation for the current, already authenticated admin session; after that Orbit uses the standard API and keeps the session cookie.

It also provides a bulk read of app config, an allow-list of `config.php` keys and a test e-mail.

### Install

```bash
cd /var/www/nextcloud                                  # your Nextcloud directory
curl -fL -o /tmp/ncadmin_api.tar.gz \
  https://github.com/TomasPopovas/orbit-nextcloud-admin/releases/latest/download/ncadmin_api.tar.gz
sudo tar -xzf /tmp/ncadmin_api.tar.gz -C apps          # or custom_apps
sudo chown -R www-data:www-data apps/ncadmin_api
sudo -u www-data php occ app:enable ncadmin_api
```

Check (with an app password of an admin):

```bash
curl -u admin:APP-PASSWORD -H 'OCS-APIRequest: true' \
  'https://cloud.example.com/ocs/v2.php/apps/ncadmin_api/api/v1/status?format=json'
```

Rollback:

```bash
sudo -u www-data php occ app:disable ncadmin_api
sudo rm -rf /var/www/nextcloud/apps/ncadmin_api
```

Update: unpack the new archive over the old folder, then `occ app:disable ncadmin_api && occ app:enable ncadmin_api`. Avoid `occ upgrade` for this: it also updates all store apps.

### Endpoints (`/ocs/v2.php/apps/ncadmin_api/api/v1/`)

| Method | Path | Purpose |
|---|---|---|
| GET | `status` | version, confirmation state, allowed `config.php` keys |
| POST | `confirm` | set `last-password-confirm` for the current session (30 min) |
| GET | `config/apps/{app}` | all app config values of one app in one request |
| GET | `system` | allowed `config.php` keys with types (secrets are masked) |
| PUT | `system/{key}` | write a value (`value` as a string; arrays as JSON) |
| DELETE | `system/{key}` | delete a key (back to the default) |
| POST | `mail/test` | send a test e-mail to the current admin |

All endpoints require a member of the `admin` group (`NoAdminRequired` is intentionally not used).

### Security

- `confirm` does not weaken authentication: only an administrator who is already signed in with a valid app password can call it. It just puts the app password on a par with a browser session in which the admin re-entered the password.
- The `config.php` allow-list contains no database settings, instance secrets, data paths and the like.
- Keys whose change would cut the phone off from the server are read-only (enforced on the server since 0.1.2, writes are rejected with 403):
  - `maintenance` — in maintenance mode the OCS API does not answer; it can only be turned off with `occ maintenance:mode --off`;
  - `trusted_domains` — removing the domain the phone connects through would reject every request.
- Nextcloud itself prevents an administrator from locking themselves out (disabling or deleting themselves, leaving the `admin` group); disabling `ncadmin_api` and `provisioning_api` is blocked in the app.

## Deutsch

Alle Schreibaufrufe der Nextcloud Provisioning API sind mit `#[PasswordConfirmationRequired]` markiert, und eine mit App-Passwort angemeldete Sitzung erhält diese Bestätigung nie. Diese kleine App fügt den OCS-Endpunkt `confirm` hinzu, der die Bestätigung für die aktuelle, bereits authentifizierte Admin-Sitzung setzt; danach nutzt Orbit die Standard-API mit dem Sitzungs-Cookie. Außerdem: Sammelabfrage der App-Konfiguration, Freigabeliste für `config.php`, Test-E-Mail.

Installation, Prüfung, Rückgängigmachen und Aktualisierung: Befehle wie im englischen Abschnitt oben. Zum Aktualisieren nicht `occ upgrade` verwenden — es aktualisiert auch alle Store-Apps.

Sicherheit: `confirm` kann nur ein bereits angemeldeter Administrator aufrufen; die Freigabeliste enthält keine Datenbankzugänge, Geheimnisse oder Pfade; `maintenance` und `trusted_domains` sind schreibgeschützt (ab 0.1.2 serverseitig, Schreibversuche → 403).

## Русский

Все операции записи в Provisioning API помечены `#[PasswordConfirmationRequired]`, а вход по app-паролю никогда не ставит отметку подтверждения пароля. Приложение добавляет OCS-эндпоинт `confirm`, который ставит эту отметку для текущей (уже аутентифицированной, админской) сессии; дальше Orbit пользуется стандартным API, удерживая cookie сессии. Дополнительно: массовое чтение appconfig, белый список ключей `config.php`, тестовое письмо.

Установка, проверка, откат и обновление — команды те же, что в английском разделе выше. Для обновления не используйте `occ upgrade` — он обновит и все приложения из магазина.

Безопасность: вызвать `confirm` может только уже вошедший администратор; белый список не содержит доступа к БД, секретов и путей; `maintenance` и `trusted_domains` доступны только для чтения (с 0.1.2 проверяется на сервере, запись → 403).
