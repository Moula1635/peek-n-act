package com.peeknact.app

import android.app.Application
import com.peeknact.app.data.PeekSettings
import com.peeknact.app.study.StudyLog

class PeekApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        PeekSettings.init(this)
        StudyLog.init(this)
    }
}
