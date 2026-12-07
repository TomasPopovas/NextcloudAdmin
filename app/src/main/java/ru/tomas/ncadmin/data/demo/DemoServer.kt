package ru.tomas.ncadmin.data.demo

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.FormBody
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import ru.tomas.ncadmin.data.auth.Account
import java.io.IOException
import java.net.URLDecoder

/**
 * Demo mode: an in-memory Nextcloud that answers the same OCS endpoints the app uses.
 * Hosts under the reserved `.example` TLD never reach the network — the interceptor
 * short-circuits every request. Changes made in the demo live only until the app restarts.
 */
object DemoServer : Interceptor {

    const val MAIN_HOST = "cloud.northwind.example"
    const val SECOND_HOST = "archive.northwind.example"
    const val OFFLINE_HOST = "lab.bluefin.example"
    private const val LOGIN = "admin"
    private const val TOKEN = "demo-app-password"

    fun handles(serverUrl: String): Boolean =
        serverUrl.removePrefix("https://").substringBefore('/').endsWith(".example")

    /** Demo accounts: the first one becomes current. */
    fun accounts(): List<Account> = listOf(
        account(MAIN_HOST, "Northwind Admin"),
        account(SECOND_HOST, "Northwind Admin"),
        account(OFFLINE_HOST, "Bluefin Admin"),
    )

    private fun account(host: String, name: String): Account {
        val url = "https://$host"
        return Account(
            id = Account.makeId(url, LOGIN),
            serverUrl = url,
            loginName = LOGIN,
            appPassword = TOKEN,
            displayName = name,
            serverVersion = "33.0.3",
        )
    }

    // ---------------------------------------------------------------- data

    private class DUser(
        val id: String,
        var name: String,
        var email: String,
        var enabled: Boolean = true,
        val groups: MutableList<String>,
        val subadmin: MutableList<String> = mutableListOf(),
        var quota: Long,           // bytes, -3 = unlimited
        var used: Long,
        var lastLogin: Long,
        var language: String = "en",
        var phone: String = "",
    )

    private class DGroup(val id: String, var name: String)

    private class World(
        val users: MutableList<DUser>,
        val groups: MutableList<DGroup>,
        val appsEnabled: MutableList<String>,
        val appsDisabled: MutableList<String>,
        val appConfig: MutableMap<String, MutableMap<String, String>>,
        val system: MutableMap<String, Any?>,
        val freeBytes: Long,
        val files: Long,
        val active24h: Int,
    )

    private const val GB = 1024L * 1024 * 1024

    private val worlds = mutableMapOf<String, World>()

    private fun world(host: String): World = synchronized(worlds) {
        worlds.getOrPut(host) { if (host == SECOND_HOST) archiveWorld() else mainWorld() }
    }

    private fun mainWorld(): World {
        val now = System.currentTimeMillis()
        val h = 3_600_000L
        val people = listOf(
            Triple("ava.thompson", "Ava Thompson", listOf("admin", "engineering")),
            Triple("liam.carter", "Liam Carter", listOf("engineering")),
            Triple("sofia.mueller", "Sofia Müller", listOf("design")),
            Triple("noah.bennett", "Noah Bennett", listOf("sales")),
            Triple("emma.rossi", "Emma Rossi", listOf("marketing")),
            Triple("lucas.martin", "Lucas Martin", listOf("engineering")),
            Triple("mia.schneider", "Mia Schneider", listOf("finance")),
            Triple("ethan.walker", "Ethan Walker", listOf("support")),
            Triple("olivia.chen", "Olivia Chen", listOf("design", "marketing")),
            Triple("james.oconnor", "James O’Connor", listOf("sales")),
            Triple("isabella.garcia", "Isabella García", listOf("support")),
            Triple("henry.fischer", "Henry Fischer", listOf("engineering")),
            Triple("amelia.novak", "Amelia Novák", listOf("finance")),
            Triple("leo.dubois", "Léo Dubois", listOf("contractors")),
            Triple("chloe.wagner", "Chloe Wagner", listOf("marketing")),
            Triple("daniel.kim", "Daniel Kim", listOf("engineering")),
            Triple("grace.hughes", "Grace Hughes", listOf("support")),
            Triple("oscar.lindqvist", "Oscar Lindqvist", listOf("engineering")),
            Triple("nora.becker", "Nora Becker", listOf("sales")),
            Triple("max.hoffmann", "Max Hoffmann", listOf("contractors")),
            Triple("zoe.price", "Zoe Price", listOf("design")),
            Triple("adam.kowalski", "Adam Kowalski", listOf("engineering")),
            Triple("ella.ward", "Ella Ward", listOf("finance")),
            Triple("ryan.patel", "Ryan Patel", listOf("support")),
            Triple("lena.vogel", "Lena Vogel", listOf("marketing")),
            Triple("tom.harris", "Tom Harris", listOf("sales")),
        )
        val users = mutableListOf(
            DUser("admin", "Northwind Admin", "it@northwind.example", groups = mutableListOf("admin"),
                quota = -3, used = 3 * GB, lastLogin = now - 60_000),
        )
        people.forEachIndexed { i, (id, name, groups) ->
            val quota = if (i % 7 == 3) -3L else listOf(10L, 25L, 50L, 100L)[i % 4] * GB
            val ratio = listOf(0.12, 0.41, 0.67, 0.23, 0.08, 0.54, 0.31, 0.76)[i % 8]
            users += DUser(
                id = id, name = name, email = "$id@northwind.example",
                groups = groups.toMutableList(),
                subadmin = if (id == "liam.carter") mutableListOf("engineering") else mutableListOf(),
                quota = quota,
                used = if (quota > 0) (quota * ratio).toLong() else ((i + 2) * 3 * GB),
                lastLogin = now - (i * i + 1) * h,
                language = listOf("en", "de", "en", "fr", "it", "en", "de")[i % 7],
            )
        }
        // Quota alerts for the overview
        users.first { it.id == "sofia.mueller" }.apply { quota = 50 * GB; used = (quota * 0.982).toLong() }
        users.first { it.id == "noah.bennett" }.apply { quota = 10 * GB; used = (quota * 0.961).toLong() }
        // Disabled accounts
        users.first { it.id == "leo.dubois" }.enabled = false
        users.first { it.id == "max.hoffmann" }.apply { enabled = false; lastLogin = now - 64 * 24 * h }
        users.first { it.id == "ava.thompson" }.phone = "+44 20 7946 0958"

        val groups = mutableListOf(
            DGroup("admin", "admin"),
            DGroup("engineering", "Engineering"),
            DGroup("design", "Design"),
            DGroup("marketing", "Marketing"),
            DGroup("sales", "Sales"),
            DGroup("finance", "Finance"),
            DGroup("support", "Customer Support"),
            DGroup("contractors", "Contractors"),
        )
        return World(
            users = users,
            groups = groups,
            appsEnabled = mutableListOf(
                "calendar", "contacts", "deck", "files", "files_sharing", "groupfolders", "mail",
                "notes", "password_policy", "photos", "serverinfo", "spreadsheet", "tasks",
                "text", "theming", "twofactor_totp", "viewer", "ncadmin_api", "provisioning_api",
            ),
            appsDisabled = mutableListOf("forms", "polls", "survey_client", "firstrunwizard", "recommendations", "weather_status"),
            appConfig = mutableMapOf(
                "core" to mutableMapOf(
                    "shareapi_enforce_links_password" to "yes",
                    "shareapi_default_expire_date" to "true",
                    "shareapi_expire_after_n_days" to "14",
                    "backgroundjobs_mode" to "cron",
                    "default_quota" to "25 GB",
                ),
                "theming" to mutableMapOf(
                    "name" to "Northwind Cloud",
                    "slogan" to "Files, calendars and chat for the Northwind team",
                    "primary_color" to "#3B82F6",
                    "url" to "https://northwind.example",
                ),
                "password_policy" to mutableMapOf(
                    "minLength" to "12",
                    "enforceNumericCharacters" to "1",
                    "enforceHaveIBeenPwned" to "1",
                ),
            ),
            system = mutableMapOf(
                "maintenance" to false,
                "loglevel" to 2,
                "trusted_domains" to listOf(MAIN_HOST, "10.0.20.15"),
                "overwrite.cli.url" to "https://$MAIN_HOST",
                "default_language" to "en",
                "default_locale" to "en_GB",
                "default_phone_region" to "GB",
                "mail_smtpmode" to "smtp",
                "mail_smtphost" to "smtp.northwind.example",
                "mail_smtpport" to 587,
                "mail_smtpsecure" to "tls",
                "mail_smtpauth" to true,
                "mail_smtpname" to "nextcloud@northwind.example",
                "mail_smtppassword" to "********",
                "mail_from_address" to "nextcloud",
                "mail_domain" to "northwind.example",
                "auth.bruteforce.protection.enabled" to true,
                "ratelimit.protection.enabled" to true,
                "filelocking.enabled" to true,
                "enable_previews" to true,
                "trashbin_retention_obligation" to "auto, 30",
                "versions_retention_obligation" to "auto, 90",
                "updater.release.channel" to "stable",
            ),
            freeBytes = 1843L * GB,
            files = 412_386,
            active24h = 19,
        )
    }

    private fun archiveWorld(): World {
        val now = System.currentTimeMillis()
        val users = mutableListOf(
            DUser("admin", "Northwind Admin", "it@northwind.example", groups = mutableListOf("admin"),
                quota = -3, used = 1 * GB, lastLogin = now - 2 * 86_400_000L),
            DUser("records", "Records Office", "records@northwind.example", groups = mutableListOf("archive"),
                quota = 500 * GB, used = 312 * GB, lastLogin = now - 5 * 86_400_000L),
            DUser("audit", "External Audit", "audit@northwind.example", groups = mutableListOf("archive"),
                quota = 10 * GB, used = 2 * GB, lastLogin = now - 30 * 86_400_000L),
        )
        return World(
            users = users,
            groups = mutableListOf(DGroup("admin", "admin"), DGroup("archive", "Archive")),
            appsEnabled = mutableListOf("files", "files_sharing", "serverinfo", "provisioning_api", "theming", "viewer"),
            appsDisabled = mutableListOf("calendar", "contacts"),
            appConfig = mutableMapOf(),
            system = mutableMapOf("maintenance" to false, "loglevel" to 2, "trusted_domains" to listOf(SECOND_HOST)),
            freeBytes = 7_310L * GB,
            files = 1_204_551,
            active24h = 2,
        )
    }

    private val appNames = mapOf(
        "calendar" to ("Calendar" to "A calendar app for Nextcloud"),
        "contacts" to ("Contacts" to "Easily sync contacts from various devices"),
        "deck" to ("Deck" to "Personal planning and team project organization"),
        "files" to ("Files" to "File management"),
        "files_sharing" to ("File sharing" to "File sharing"),
        "groupfolders" to ("Team folders" to "Admin-configured folders shared by everyone in a group"),
        "mail" to ("Mail" to "A mail app for Nextcloud"),
        "notes" to ("Notes" to "Distraction-free notes and writing"),
        "password_policy" to ("Password policy" to "Allows admins to configure password policies"),
        "photos" to ("Photos" to "Your memories under your control"),
        "serverinfo" to ("Monitoring" to "Monitoring app with useful server information"),
        "spreadsheet" to ("Spreadsheet" to "Collaborative spreadsheets"),
        "tasks" to ("Tasks" to "Tasks app for Nextcloud"),
        "text" to ("Text" to "Collaborative document editing"),
        "theming" to ("Theming" to "Adjust the Nextcloud theme"),
        "twofactor_totp" to ("Two-Factor TOTP Provider" to "TOTP two-factor provider"),
        "viewer" to ("Files viewer" to "Preview files directly in the browser"),
        "ncadmin_api" to ("Orbit companion (ncadmin_api)" to "Write access for the Orbit admin app"),
        "provisioning_api" to ("Provisioning API" to "User and group provisioning"),
        "forms" to ("Forms" to "Simple surveys and questionnaires"),
        "polls" to ("Polls" to "A polls app, similar to Doodle"),
        "survey_client" to ("Usage survey" to "Sends anonymized data to Nextcloud"),
        "firstrunwizard" to ("First run wizard" to "Shown on the first login"),
        "recommendations" to ("Recommendations" to "Recommended files on the start page"),
        "weather_status" to ("Weather status" to "Weather in the dashboard"),
    )

    // ---------------------------------------------------------------- routing

    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        val host = req.url.host
        if (!host.endsWith(".example")) return chain.proceed(req)
        if (host == OFFLINE_HOST) {
            Thread.sleep(600)
            throw IOException("Unable to resolve host \"$host\"")
        }
        Thread.sleep(150) // feel like a real server
        val w = world(host)
        val path = req.url.encodedPath.removePrefix("/ocs/v2.php")
        val q = { k: String -> req.url.queryParameter(k) }
        val form = (req.body as? FormBody)?.let { fb -> (0 until fb.size).map { fb.name(it) to fb.value(it) } }.orEmpty()
        val f = { k: String -> form.firstOrNull { it.first == k }?.second }
        val seg = path.trim('/').split('/').map { URLDecoder.decode(it, "UTF-8") }

        val result: Pair<Int, JsonElement> = synchronized(w) {
            route(w, host, req.method, seg, q, f, form)
        }
        return respond(req, result.first, result.second)
    }

    private fun route(
        w: World,
        host: String,
        method: String,
        s: List<String>,
        q: (String) -> String?,
        f: (String) -> String?,
        form: List<Pair<String, String>>,
    ): Pair<Int, JsonElement> {
        val ok = 200 to (JsonArray(emptyList()) as JsonElement)
        fun notFound() = 404 to buildJsonObject { put("message", "Not found") }
        fun user(id: String) = w.users.firstOrNull { it.id == id }

        when {
            // cloud/capabilities
            s == listOf("cloud", "capabilities") -> return 200 to buildJsonObject {
                putJsonObject("version") {
                    put("major", 33); put("minor", 0); put("micro", 3); put("string", "33.0.3"); put("edition", "")
                }
                putJsonObject("capabilities") {}
            }
            s == listOf("cloud", "user") -> return 200 to userJson(w, user("admin")!!)

            // serverinfo
            s.take(3) == listOf("apps", "serverinfo", "api") -> return 200 to buildJsonObject {
                putJsonObject("nextcloud") {
                    putJsonObject("system") { put("version", "33.0.3"); put("freespace", w.freeBytes) }
                    putJsonObject("storage") { put("num_users", w.users.size); put("num_files", w.files) }
                }
                putJsonObject("activeUsers") { put("last5minutes", 3); put("last1hour", 7); put("last24hours", w.active24h) }
            }

            // users
            s.getOrNull(0) == "cloud" && s.getOrNull(1) == "users" -> {
                if (s.size == 2) {
                    if (method == "POST") {
                        val id = f("userid") ?: return 400 to JsonNull
                        if (user(id) != null) return 400 to buildJsonObject { put("message", "User already exists") }
                        w.users += DUser(
                            id = id, name = f("displayName") ?: id, email = f("email").orEmpty(),
                            groups = form.filter { it.first == "groups[]" }.map { it.second }.toMutableList(),
                            subadmin = form.filter { it.first == "subadmin[]" }.map { it.second }.toMutableList(),
                            quota = parseQuota(f("quota")) ?: 25 * GB, used = 0, lastLogin = 0,
                        )
                        return 200 to buildJsonObject { put("id", id) }
                    }
                    return 200 to buildJsonObject { put("users", JsonArray(filterUsers(w, q).map { JsonPrimitive(it.id) })) }
                }
                if (s.size == 3 && s[2] == "details") {
                    return 200 to buildJsonObject {
                        putJsonObject("users") { filterUsers(w, q).forEach { put(it.id, userJson(w, it)) } }
                    }
                }
                val u = user(s[2]) ?: return notFound()
                when (s.getOrNull(3)) {
                    null -> when (method) {
                        "GET" -> return 200 to userJson(w, u)
                        "DELETE" -> { w.users.remove(u); return ok }
                        "PUT" -> {
                            val v = f("value").orEmpty()
                            when (f("key")) {
                                "displayname" -> u.name = v
                                "email" -> u.email = v
                                "quota" -> u.quota = parseQuota(v) ?: u.quota
                                "language" -> u.language = v
                                "phone" -> u.phone = v
                            }
                            return ok
                        }
                    }
                    "enable" -> { u.enabled = true; return ok }
                    "disable" -> { u.enabled = false; return ok }
                    "welcome" -> return ok
                    "groups" -> when (method) {
                        "GET" -> return 200 to buildJsonObject { put("groups", strings(u.groups)) }
                        "POST" -> { f("groupid")?.let { if (it !in u.groups) u.groups += it }; return ok }
                        "DELETE" -> { u.groups.remove(f("groupid")); return ok }
                    }
                    "subadmins" -> when (method) {
                        "GET" -> return 200 to strings(u.subadmin)
                        "POST" -> { f("groupid")?.let { if (it !in u.subadmin) u.subadmin += it }; return ok }
                        "DELETE" -> { u.subadmin.remove(f("groupid")); return ok }
                    }
                }
                return notFound()
            }

            // groups
            s.getOrNull(0) == "cloud" && s.getOrNull(1) == "groups" -> {
                if (s.size == 2) {
                    if (method == "POST") {
                        val id = f("groupid") ?: return 400 to JsonNull
                        w.groups += DGroup(id, f("displayname") ?: id)
                        return ok
                    }
                    return 200 to buildJsonObject { put("groups", strings(filterGroups(w, q).map { it.id })) }
                }
                if (s.size == 3 && s[2] == "details") {
                    return 200 to buildJsonObject {
                        put("groups", buildJsonArray { filterGroups(w, q).forEach { add(groupJson(w, it)) } })
                    }
                }
                val g = w.groups.firstOrNull { it.id == s[2] } ?: return notFound()
                val members = w.users.filter { g.id in it.groups }
                return when {
                    s.size == 3 && method == "PUT" -> { if (f("key") == "displayname") g.name = f("value").orEmpty(); ok }
                    s.size == 3 && method == "DELETE" -> { w.groups.remove(g); w.users.forEach { it.groups.remove(g.id) }; ok }
                    s.getOrNull(3) == "users" && s.size == 4 -> 200 to buildJsonObject { put("users", strings(members.map { it.id })) }
                    s.getOrNull(3) == "users" && s.getOrNull(4) == "details" -> 200 to buildJsonObject {
                        putJsonObject("users") { members.forEach { put(it.id, userJson(w, it)) } }
                    }
                    else -> notFound()
                }
            }

            // apps
            s.getOrNull(0) == "cloud" && s.getOrNull(1) == "apps" -> {
                if (s.size == 2) {
                    val list = if (q("filter") == "disabled") w.appsDisabled else w.appsEnabled
                    return 200 to buildJsonObject { put("apps", strings(list.sorted())) }
                }
                val id = s[2]
                return when (method) {
                    "POST" -> { w.appsDisabled.remove(id); if (id !in w.appsEnabled) w.appsEnabled += id; ok }
                    "DELETE" -> { w.appsEnabled.remove(id); if (id !in w.appsDisabled) w.appsDisabled += id; ok }
                    else -> {
                        val (name, summary) = appNames[id] ?: (id to "")
                        200 to buildJsonObject {
                            put("id", id); put("name", name); put("summary", summary)
                            put("version", if (id == "ncadmin_api") "0.1.2" else "33.0.3")
                        }
                    }
                }
            }

            // provisioning_api app config
            s.take(5) == listOf("apps", "provisioning_api", "api", "v1", "config") && s.getOrNull(5) == "apps" -> {
                val app = s.getOrNull(6) ?: return notFound()
                val cfg = w.appConfig.getOrPut(app) { mutableMapOf() }
                val key = s.getOrNull(7) ?: return 200 to buildJsonObject { put("data", strings(cfg.keys.toList())) }
                return when (method) {
                    "POST" -> { cfg[key] = f("value").orEmpty(); ok }
                    "DELETE" -> { cfg.remove(key); ok }
                    else -> 200 to buildJsonObject { put("data", cfg[key]?.let { JsonPrimitive(it) } ?: JsonNull) }
                }
            }

            // ncadmin_api companion
            s.take(4) == listOf("apps", "ncadmin_api", "api", "v1") -> {
                if (host == SECOND_HOST) return notFound() // the archive server runs without the companion
                val rest = s.drop(4)
                return when {
                    rest == listOf("status") -> 200 to buildJsonObject {
                        put("version", "0.1.2"); put("confirmed", true)
                        put("confirmedUntil", System.currentTimeMillis() / 1000 + 1800)
                        put("systemKeys", strings(SYSTEM_TYPES.keys.toList()))
                    }
                    rest == listOf("confirm") -> 200 to buildJsonObject {
                        put("confirmed", true); put("confirmedUntil", System.currentTimeMillis() / 1000 + 1800)
                    }
                    rest.take(2) == listOf("config", "apps") -> 200 to buildJsonObject {
                        val app = rest.getOrNull(2).orEmpty()
                        put("app", app)
                        putJsonObject("values") { w.appConfig[app]?.forEach { (k, v) -> put(k, v) } }
                    }
                    rest == listOf("system") -> 200 to buildJsonObject {
                        putJsonObject("keys") {
                            SYSTEM_TYPES.forEach { (k, type) ->
                                val v = w.system[k]
                                putJsonObject(k) {
                                    put("type", type); put("set", v != null)
                                    put("readOnly", k == "maintenance" || k == "trusted_domains")
                                    put("value", toJson(v))
                                }
                            }
                        }
                    }
                    rest.firstOrNull() == "system" && rest.size == 2 -> {
                        val k = rest[1]
                        if (method == "DELETE") { w.system.remove(k) } else { w.system[k] = f("value").orEmpty() }
                        ok
                    }
                    rest == listOf("mail", "test") -> 200 to buildJsonObject { put("to", "it@northwind.example") }
                    else -> notFound()
                }
            }
        }
        return notFound()
    }

    private val SYSTEM_TYPES = linkedMapOf(
        "maintenance" to "bool", "maintenance_window_start" to "int", "loglevel" to "int", "log_rotate_size" to "int",
        "trusted_domains" to "array", "overwrite.cli.url" to "string", "default_language" to "string",
        "default_locale" to "string", "default_phone_region" to "string", "defaultapp" to "string",
        "skeletondirectory" to "string", "templatedirectory" to "string", "knowledgebaseenabled" to "bool",
        "allow_user_to_change_display_name" to "bool", "lost_password_link" to "string",
        "has_internet_connection" to "bool", "updatechecker" to "bool", "updater.release.channel" to "string",
        "upgrade.disable-web" to "bool", "auth.bruteforce.protection.enabled" to "bool",
        "ratelimit.protection.enabled" to "bool", "session_lifetime" to "int", "remember_login_cookie_lifetime" to "int",
        "token_auth_enforced" to "bool", "auth.webauthn.enabled" to "bool", "trashbin_retention_obligation" to "string",
        "versions_retention_obligation" to "string", "filelocking.enabled" to "bool", "enable_previews" to "bool",
        "preview_max_x" to "int", "preview_max_y" to "int", "mail_smtpmode" to "string", "mail_sendmailmode" to "string",
        "mail_smtphost" to "string", "mail_smtpport" to "int", "mail_smtpsecure" to "string", "mail_smtpauth" to "bool",
        "mail_smtpname" to "string", "mail_smtppassword" to "secret", "mail_from_address" to "string",
        "mail_domain" to "string", "mail_smtpdebug" to "bool", "mail_smtptimeout" to "int",
    )

    // ---------------------------------------------------------------- helpers

    private fun filterUsers(w: World, q: (String) -> String?): List<DUser> {
        val search = q("search").orEmpty().lowercase()
        val offset = q("offset")?.toIntOrNull() ?: 0
        val limit = q("limit")?.toIntOrNull() ?: 50
        return w.users
            .filter { search.isBlank() || search in it.id.lowercase() || search in it.name.lowercase() || search in it.email.lowercase() }
            .drop(offset).take(limit)
    }

    private fun filterGroups(w: World, q: (String) -> String?): List<DGroup> {
        val search = q("search").orEmpty().lowercase()
        return w.groups.filter { search.isBlank() || search in it.id.lowercase() || search in it.name.lowercase() }
    }

    private fun userJson(w: World, u: DUser): JsonObject = buildJsonObject {
        put("id", u.id)
        put("displayname", u.name)
        put("email", u.email)
        put("enabled", u.enabled)
        put("groups", strings(u.groups))
        put("subadmin", strings(u.subadmin))
        putJsonObject("quota") {
            put("used", u.used)
            if (u.quota > 0) {
                put("quota", u.quota); put("total", u.quota); put("free", u.quota - u.used)
                put("relative", Math.round(u.used * 10000.0 / u.quota) / 100.0)
            } else {
                put("quota", "none"); put("relative", 0.0)
            }
        }
        put("language", u.language)
        put("locale", if (u.language == "de") "de_DE" else "en_GB")
        put("backend", "Database")
        put("lastLogin", u.lastLogin)
        put("storageLocation", "/var/www/nextcloud/data/${u.id}")
        put("phone", u.phone)
        put("address", "")
        put("website", "")
        putJsonObject("backendCapabilities") { put("setDisplayName", true); put("setPassword", true) }
    }

    private fun groupJson(w: World, g: DGroup): JsonObject = buildJsonObject {
        val members = w.users.filter { g.id in it.groups }
        put("id", g.id)
        put("displayname", g.name)
        put("usercount", members.size)
        put("disabled", members.count { !it.enabled })
        put("canAdd", true)
        put("canRemove", true)
    }

    private fun strings(list: List<String>) = JsonArray(list.map { JsonPrimitive(it) })

    private fun toJson(v: Any?): JsonElement = when (v) {
        null -> JsonNull
        is Boolean -> JsonPrimitive(v)
        is Number -> JsonPrimitive(v)
        is List<*> -> JsonArray(v.map { toJson(it) })
        else -> JsonPrimitive(v.toString())
    }

    private fun parseQuota(s: String?): Long? {
        val t = s?.trim()?.lowercase() ?: return null
        if (t == "none") return -3
        t.toLongOrNull()?.let { return it }
        val m = Regex("""([\d.]+)\s*(kb|mb|gb|tb)""").find(t) ?: return null
        val n = m.groupValues[1].toDoubleOrNull() ?: return null
        val mul = when (m.groupValues[2]) { "kb" -> 1024L; "mb" -> 1024L * 1024; "gb" -> GB; else -> GB * 1024 }
        return (n * mul).toLong()
    }

    private fun respond(req: okhttp3.Request, code: Int, data: JsonElement): Response {
        val body = buildJsonObject {
            putJsonObject("ocs") {
                putJsonObject("meta") {
                    put("status", if (code < 300) "ok" else "failure")
                    put("statuscode", code)
                    put("message", if (code < 300) "OK" else ((data as? JsonObject)?.get("message") as? JsonPrimitive)?.content ?: "")
                }
                put("data", data)
            }
        }.toString()
        return Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code < 300) "OK" else "Error")
            .body(body.toResponseBody("application/json".toMediaType()))
            .build()
    }
}
