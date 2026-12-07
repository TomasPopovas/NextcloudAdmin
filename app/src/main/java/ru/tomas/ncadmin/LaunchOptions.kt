package ru.tomas.ncadmin

import android.content.Intent
import ru.tomas.ncadmin.data.AppContainer
import ru.tomas.ncadmin.data.demo.DemoServer

/**
 * Optional launch extras, used by the screenshot pipeline and for quick demos:
 *
 *   adb shell am start -n ru.tomas.ncadmin/.MainActivity \
 *       --ez orbit.demo true --es orbit.screen users --es orbit.theme DARK --ez orbit.immersive true
 *
 * orbit.screen: home | users | user:<id> | groups | group:<id> | settings | section:<id> |
 *               system | apps | servers | login
 */
object LaunchOptions {
    @Volatile var screen: String? = null
    @Volatile var theme: String? = null
    /** Hide the navigation bar / tablet taskbar (clean screenshots). */
    @Volatile var immersive: Boolean = false

    fun read(intent: Intent?, container: AppContainer) {
        intent ?: return
        if (intent.getBooleanExtra("orbit.demo", false)) seedDemo(container)
        intent.getStringExtra("orbit.screen")?.let { screen = it }
        intent.getStringExtra("orbit.theme")?.let { theme = it }
        immersive = intent.getBooleanExtra("orbit.immersive", false)
    }

    /** Adds the demo servers; the main demo server becomes current. */
    fun seedDemo(container: AppContainer) {
        val demo = DemoServer.accounts()
        (demo.drop(1) + demo.first()).forEach { container.accounts.upsert(it) }
    }

    /** Takes the pending screen once. */
    fun consumeScreen(): String? = screen.also { screen = null }
}
