package com.tsitson.hexlore

import android.app.Application
import com.tsitson.hexlore.data.HexRepository
import com.tsitson.hexlore.data.Prefs
import com.tsitson.hexlore.data.db.HexloreDatabase

/** Простейший DI-контейнер: одна база данных и один репозиторий на всё приложение. */
class HexloreApp : Application() {
    lateinit var repository: HexRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = HexRepository(HexloreDatabase.create(this), Prefs(this))
    }
}
