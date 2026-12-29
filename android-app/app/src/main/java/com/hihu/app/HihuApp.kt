package com.hihu.app

import android.app.Application
import com.hihu.app.music.PlayerManager
import com.hihu.app.settings.LogStore

class HihuApp : Application() {
    override fun onCreate() {
        super.onCreate()
        LogStore.install(this)
        PlayerManager.init(this)
    }
}
