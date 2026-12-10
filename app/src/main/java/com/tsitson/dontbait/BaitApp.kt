package com.tsitson.dontbait

import android.app.Application
import com.tsitson.dontbait.data.BaitRepository
import com.tsitson.dontbait.data.Prefs
import com.tsitson.dontbait.data.db.BaitDatabase
import com.tsitson.dontbait.ui.feel.Feel

/** Простейший DI-контейнер: одна база данных и один репозиторий на всё приложение. */
class BaitApp : Application() {
    lateinit var repository: BaitRepository
        private set
    lateinit var feel: Feel
        private set

    override fun onCreate() {
        super.onCreate()
        val prefs = Prefs(this)
        repository = BaitRepository(BaitDatabase.create(this), prefs)
        feel = Feel(this, prefs)
    }
}
