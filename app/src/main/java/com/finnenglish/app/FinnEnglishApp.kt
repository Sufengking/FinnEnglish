package com.finnenglish.app

import android.app.Application
import com.finnenglish.app.di.AppContainer

class FinnEnglishApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
