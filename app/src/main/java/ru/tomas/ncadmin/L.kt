package ru.tomas.ncadmin

import android.content.Context
import androidx.annotation.StringRes

/** Доступ к строковым ресурсам вне Compose (ViewModel, репозитории, виджет). */
object L {
    lateinit var app: Context
        private set

    fun init(context: Context) { app = context.applicationContext }

    fun s(@StringRes id: Int, vararg args: Any): String =
        if (args.isEmpty()) app.getString(id) else app.getString(id, *args)
}
