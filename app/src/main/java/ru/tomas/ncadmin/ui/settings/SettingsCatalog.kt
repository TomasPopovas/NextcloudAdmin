package ru.tomas.ncadmin.ui.settings

import ru.tomas.ncadmin.L
import ru.tomas.ncadmin.R

/**
 * Каталог настроек «Параметры сервера», которые хранятся в appconfig и доступны через
 * Provisioning API. Ключи взяты из apps/settings/lib/Settings/Admin (PHP) и
 * core/AppInfo/ConfigLexicon (Nextcloud 34/35).
 *
 * Типы значений:
 *  - YES_NO      — строка "yes"/"no" (старые ключи)
 *  - BOOL        — типизированный bool из ConfigLexicon, пишем "true"/"false"
 *  - ONE_ZERO    — строка "1"/"0"
 *  - INT, TEXT, MULTILINE
 *  - GROUPS      — JSON-массив идентификаторов групп
 *  - CHOICE      — одно из значений choices
 */
enum class SettingType { YES_NO, BOOL, ONE_ZERO, INT, TEXT, MULTILINE, GROUPS, CHOICE }

data class SettingSpec(
    val app: String,
    val key: String,
    val title: String,
    val type: SettingType,
    val default: String = "",
    val description: String? = null,
    val choices: List<Pair<String, String>> = emptyList(),
    val readOnly: Boolean = false,
) {
    val id: String get() = "$app/$key"
    val isSwitch: Boolean get() = type == SettingType.YES_NO || type == SettingType.BOOL || type == SettingType.ONE_ZERO

    /** Преобразование булева значения в строку для записи. */
    fun encodeBool(v: Boolean): String = when (type) {
        SettingType.YES_NO -> if (v) "yes" else "no"
        SettingType.BOOL -> if (v) "true" else "false"
        SettingType.ONE_ZERO -> if (v) "1" else "0"
        else -> v.toString()
    }

    /** Разбор булева значения из любого представления. */
    fun decodeBool(raw: String?): Boolean {
        val s = (raw ?: default).trim().lowercase()
        return s == "yes" || s == "true" || s == "1" || s == "on"
    }
}

data class SettingsSection(
    val id: String,
    val title: String,
    val description: String,
    val specs: List<SettingSpec>,
    /** Для theming: после записи нужно увеличить cachebuster. */
    val bumpCacheBuster: Boolean = false,
)

object SettingsCatalog {

    val sharing = SettingsSection(
        id = "sharing",
        title = L.s(R.string.cat_sharing),
        description = L.s(R.string.cat_sharing_desc),
        specs = listOf(
            SettingSpec("core", "shareapi_enabled", L.s(R.string.cat_sh_api), SettingType.YES_NO, "yes"),
            SettingSpec("core", "shareapi_allow_links", L.s(R.string.cat_sh_links), SettingType.YES_NO, "yes"),
            SettingSpec("core", "shareapi_allow_links_exclude_groups", L.s(R.string.cat_sh_link_excluded), SettingType.GROUPS, "[]"),
            SettingSpec("core", "shareapi_allow_public_upload", L.s(R.string.cat_sh_pub_upload), SettingType.YES_NO, "yes"),
            SettingSpec("core", "shareapi_enforce_links_password", L.s(R.string.cat_sh_pw_enforce), SettingType.YES_NO, "no"),
            SettingSpec("core", "shareapi_enforce_links_password_excluded_groups", L.s(R.string.cat_sh_pw_excluded), SettingType.GROUPS, "[]"),
            SettingSpec("core", "shareapi_enable_link_password_by_default", L.s(R.string.cat_sh_pw_default), SettingType.BOOL, "false"),
            SettingSpec("core", "shareapi_allow_federation_on_public_shares", L.s(R.string.cat_sh_pub_fed), SettingType.BOOL, "true"),
            SettingSpec("core", "shareapi_default_expire_date", L.s(R.string.cat_sh_pub_default), SettingType.BOOL, "false"),
            SettingSpec("core", "shareapi_expire_after_n_days", L.s(R.string.cat_sh_pub_days), SettingType.INT, "7"),
            SettingSpec("core", "shareapi_enforce_expire_date", L.s(R.string.cat_sh_pub_enforce), SettingType.BOOL, "false"),
            SettingSpec("core", "shareapi_default_internal_expire_date", L.s(R.string.cat_sh_int_default), SettingType.YES_NO, "no"),
            SettingSpec("core", "shareapi_internal_expire_after_n_days", L.s(R.string.cat_sh_int_days), SettingType.INT, "7"),
            SettingSpec("core", "shareapi_enforce_internal_expire_date", L.s(R.string.cat_sh_int_enforce), SettingType.YES_NO, "no"),
            SettingSpec("core", "shareapi_default_remote_expire_date", L.s(R.string.cat_sh_fed_default), SettingType.YES_NO, "no"),
            SettingSpec("core", "shareapi_remote_expire_after_n_days", L.s(R.string.cat_sh_fed_days), SettingType.INT, "7"),
            SettingSpec("core", "shareapi_enforce_remote_expire_date", L.s(R.string.cat_sh_fed_enforce), SettingType.YES_NO, "no"),
            SettingSpec("core", "shareapi_allow_resharing", L.s(R.string.cat_sh_resharing), SettingType.YES_NO, "yes"),
            SettingSpec("core", "shareapi_allow_group_sharing", L.s(R.string.cat_sh_group_sharing), SettingType.YES_NO, "yes"),
            SettingSpec("core", "shareapi_only_share_with_group_members", L.s(R.string.cat_sh_only_group), SettingType.YES_NO, "no"),
            SettingSpec("core", "shareapi_only_share_with_group_members_exclude_group_list", L.s(R.string.cat_sh_group_exclude), SettingType.GROUPS, "[]"),
            SettingSpec("core", "shareapi_exclude_groups", L.s(R.string.cat_sh_exclude_groups), SettingType.YES_NO, "no"),
            SettingSpec("core", "shareapi_exclude_groups_list", L.s(R.string.cat_sh_excluded_groups), SettingType.GROUPS, "[]"),
            SettingSpec("core", "shareapi_allow_share_dialog_user_enumeration", L.s(R.string.cat_sh_ac), SettingType.YES_NO, "yes"),
            SettingSpec("core", "shareapi_restrict_user_enumeration_to_group", L.s(R.string.cat_sh_ac_group), SettingType.YES_NO, "no"),
            SettingSpec("core", "shareapi_restrict_user_enumeration_to_phone", L.s(R.string.cat_sh_ac_phone), SettingType.YES_NO, "no"),
            SettingSpec("core", "shareapi_restrict_user_enumeration_full_match", L.s(R.string.cat_sh_ac_full), SettingType.YES_NO, "yes"),
            SettingSpec("core", "shareapi_default_permissions", L.s(R.string.cat_sh_default_perms), SettingType.INT, "31"),
            SettingSpec("core", "shareapi_public_link_disclaimertext", L.s(R.string.cat_sh_disclaimer), SettingType.MULTILINE, ""),
        ),
    )

    val federation = SettingsSection(
        id = "federation",
        title = L.s(R.string.cat_federation),
        description = L.s(R.string.cat_federation_desc),
        specs = listOf(
            SettingSpec("files_sharing", "outgoing_server2server_share_enabled", L.s(R.string.cat_fed_out), SettingType.YES_NO, "yes"),
            SettingSpec("files_sharing", "incoming_server2server_share_enabled", L.s(R.string.cat_fed_in), SettingType.YES_NO, "yes"),
            SettingSpec("files_sharing", "outgoing_server2server_group_share_enabled", L.s(R.string.cat_fed_out_group), SettingType.YES_NO, "no"),
            SettingSpec("files_sharing", "incoming_server2server_group_share_enabled", L.s(R.string.cat_fed_in_group), SettingType.YES_NO, "no"),
            SettingSpec("files_sharing", "lookupServerEnabled", L.s(R.string.cat_fed_lookup), SettingType.YES_NO, "yes"),
            SettingSpec("files_sharing", "lookupServerUploadEnabled", L.s(R.string.cat_fed_upload), SettingType.YES_NO, "yes"),
        ),
    )

    val security = SettingsSection(
        id = "security",
        title = L.s(R.string.cat_security),
        description = L.s(R.string.cat_security_desc),
        specs = listOf(
            SettingSpec("password_policy", "minLength", L.s(R.string.cat_sec_minlen), SettingType.INT, "10"),
            SettingSpec("password_policy", "enforceNonCommonPassword", L.s(R.string.cat_sec_common), SettingType.ONE_ZERO, "1"),
            SettingSpec("password_policy", "enforceUpperLowerCase", L.s(R.string.cat_sec_case), SettingType.ONE_ZERO, "0"),
            SettingSpec("password_policy", "enforceNumericCharacters", L.s(R.string.cat_sec_numeric), SettingType.ONE_ZERO, "0"),
            SettingSpec("password_policy", "enforceSpecialCharacters", L.s(R.string.cat_sec_special), SettingType.ONE_ZERO, "0"),
            SettingSpec("password_policy", "enforceHaveIBeenPwned", L.s(R.string.cat_sec_hibp), SettingType.ONE_ZERO, "1"),
            SettingSpec("password_policy", "expiration", L.s(R.string.cat_sec_expiration), SettingType.INT, "0"),
            SettingSpec("password_policy", "maximumLoginAttempts", L.s(R.string.cat_sec_max_attempts), SettingType.INT, "0"),
            SettingSpec("password_policy", "historySize", L.s(R.string.cat_sec_history), SettingType.INT, "0"),
            SettingSpec("core", "twofactor_enforced", L.s(R.string.cat_sec_2fa), SettingType.BOOL, "false"),
            SettingSpec("core", "twofactor_enforced_groups", L.s(R.string.cat_sec_2fa_groups), SettingType.GROUPS, "[]"),
            SettingSpec("core", "twofactor_enforced_excluded_groups", L.s(R.string.cat_sec_2fa_excluded), SettingType.GROUPS, "[]"),
        ),
    )

    val basic = SettingsSection(
        id = "basic",
        title = L.s(R.string.cat_basic),
        description = L.s(R.string.cat_basic_desc),
        specs = listOf(
            SettingSpec("files", "default_quota", L.s(R.string.cat_basic_quota), SettingType.TEXT, "none"),
            SettingSpec("files", "allow_unlimited_quota", L.s(R.string.cat_basic_unlimited), SettingType.ONE_ZERO, "1"),
            SettingSpec("core", "backgroundjobs_mode", L.s(R.string.cat_basic_bgmode), SettingType.CHOICE, "ajax",
                choices = listOf("ajax" to "AJAX", "webcron" to "Webcron", "cron" to L.s(R.string.cat_bg_cron))),
            SettingSpec("core", "lastcron", L.s(R.string.cat_basic_lastcron), SettingType.TEXT, "", readOnly = true),
            SettingSpec("settings", "profile_enabled_by_default", L.s(R.string.cat_basic_profiles), SettingType.ONE_ZERO, "1"),
            SettingSpec("core", "lostpassword_link", L.s(R.string.cat_basic_lostpw), SettingType.TEXT, ""),
        ),
    )

    val theming = SettingsSection(
        id = "theming",
        title = L.s(R.string.cat_theming),
        description = L.s(R.string.cat_theming_desc),
        bumpCacheBuster = true,
        specs = listOf(
            SettingSpec("theming", "name", L.s(R.string.cat_th_name), SettingType.TEXT, "Nextcloud"),
            SettingSpec("theming", "slogan", L.s(R.string.cat_th_slogan), SettingType.TEXT, ""),
            SettingSpec("theming", "url", L.s(R.string.cat_th_url), SettingType.TEXT, "https://nextcloud.com"),
            SettingSpec("theming", "primary_color", L.s(R.string.cat_th_color), SettingType.TEXT, "#0082c9"),
            SettingSpec("theming", "background_color", L.s(R.string.cat_th_bg), SettingType.TEXT, ""),
            SettingSpec("theming", "imprintUrl", L.s(R.string.cat_th_imprint), SettingType.TEXT, ""),
            SettingSpec("theming", "privacyUrl", L.s(R.string.cat_th_privacy), SettingType.TEXT, ""),
            SettingSpec("theming", "disable-user-theming", L.s(R.string.cat_th_disable_user), SettingType.YES_NO, "no"),
        ),
    )

    val sections: List<SettingsSection> = listOf(basic, sharing, federation, security, theming)

    fun byId(id: String): SettingsSection? = sections.firstOrNull { it.id == id }
}
