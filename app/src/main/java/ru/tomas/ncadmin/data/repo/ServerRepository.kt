package ru.tomas.ncadmin.data.repo

import ru.tomas.ncadmin.L
import ru.tomas.ncadmin.R
import ru.tomas.ncadmin.data.api.NcUser
import ru.tomas.ncadmin.data.api.OcsClient
import ru.tomas.ncadmin.data.api.ServerInfo
import ru.tomas.ncadmin.data.api.int
import ru.tomas.ncadmin.data.api.long
import ru.tomas.ncadmin.data.api.obj
import ru.tomas.ncadmin.data.api.strOr

/** Сводка serverinfo; любое поле может отсутствовать (приложение serverinfo выключено). */
data class ServerStats(
    val users: Int? = null,
    val files: Long? = null,
    val active24h: Int? = null,
    val freeBytes: Long? = null,
)

class ServerRepository(private val ocs: OcsClient) {

    /** GET /ocs/v2.php/cloud/capabilities — версия сервера. */
    suspend fun serverInfo(): ServerInfo {
        val data = ocs.get("/ocs/v2.php/cloud/capabilities").obj()
        val version = data?.get("version").obj()
        return ServerInfo(
            versionString = version?.strOr("string") ?: "?",
            major = version?.int("major") ?: 0,
            editionName = version?.strOr("edition") ?: "",
        )
    }

    /** GET /ocs/v2.php/cloud/user — текущий пользователь (для проверки членства в admin). */
    suspend fun currentUser(): NcUser {
        val data = ocs.get("/ocs/v2.php/cloud/user").obj() ?: error(L.s(R.string.err_empty_user))
        return NcUser.parse(data)
    }

    /** GET /ocs/v2.php/apps/serverinfo/api/v1/info — пользователи, активность, свободное место. */
    suspend fun stats(): ServerStats {
        val d = ocs.get("/ocs/v2.php/apps/serverinfo/api/v1/info").obj() ?: return ServerStats()
        val nc = d["nextcloud"].obj()
        val storage = nc?.get("storage").obj()
        val system = nc?.get("system").obj()
        return ServerStats(
            users = storage?.int("num_users"),
            files = storage?.long("num_files"),
            active24h = d["activeUsers"].obj()?.int("last24hours"),
            freeBytes = system?.long("freespace"),
        )
    }
}
