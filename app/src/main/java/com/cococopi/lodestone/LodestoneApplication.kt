package com.cococopi.lodestone

import android.app.Application
import com.cococopi.lodestone.data.Repo

class LodestoneApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Repo.init(this)
    }
}
