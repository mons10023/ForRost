package com.example.formularosta

import android.app.Application
import com.example.formularosta.di.AppContainer

class FormulaRostaApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
