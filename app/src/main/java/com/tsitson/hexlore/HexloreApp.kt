package com.tsitson.hexlore

import android.app.Application
import com.tsitson.hexlore.data.HexRepository
import com.tsitson.hexlore.data.Prefs
import com.tsitson.hexlore.data.db.HexloreDatabase
import com.tsitson.hexlore.ui.feel.Feel

/** Простейший DI-контейнер: одна база данных и один репозиторий на всё приложение. */
class HexloreApp : Application() {
    lateinit var repository: HexRepository
        private set
    lateinit var feel: Feel
        private set

    override fun onCreate() {
        super.onCreate()
        val prefs = Prefs(this)
        repository = HexRepository(HexloreDatabase.create(this), prefs)
        feel = Feel(this, prefs)
    }
}
