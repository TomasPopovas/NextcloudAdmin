package ru.tomas.ncadmin.data.repo

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import ru.tomas.ncadmin.data.Session
import ru.tomas.ncadmin.data.api.NcUser

/** Сводка для экрана «Обзор» и виджета. */
data class Overview(
    val companion: CompanionStatus?,
    val stats: ServerStats,
    val groups: Int?,
    val quotaAlerts: List<NcUser>,
    val disabled: Int,
    val sampled: Int,
)

/**
 * Загружает сводку параллельно. Падает только если не удалось получить пользователей
 * (это значит, что сервер недоступен); остальные части необязательны.
 */
suspend fun Session.loadOverview(sample: Int = 200): Overview = coroutineScope {
    val companionJob = async { runCatching { companion.status() }.getOrNull() }
    val statsJob = async { runCatching { server.stats() }.getOrDefault(ServerStats()) }
    val groupsJob = async { runCatching { groups.list().size }.getOrNull() }
    val list = users.list(limit = sample)
    val alerts = list
        .filter { u -> (u.quota.relative ?: 0.0) >= 95.0 && !u.quota.isUnlimited }
        .sortedByDescending { it.quota.relative ?: 0.0 }
    Overview(
        companion = companionJob.await(),
        stats = statsJob.await(),
        groups = groupsJob.await(),
        quotaAlerts = alerts,
        disabled = list.count { !it.enabled },
        sampled = list.size,
    )
}
