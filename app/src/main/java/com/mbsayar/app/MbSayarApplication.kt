package com.mbsayar.app

import android.app.Application

class MbSayarApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
