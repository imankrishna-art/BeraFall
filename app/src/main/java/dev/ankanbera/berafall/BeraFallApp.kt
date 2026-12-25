package dev.ankanbera.berafall

import android.app.Application
import dev.ankanbera.berafall.di.AppContainer

/**
 * BeraFall Application entry point.
 * Developer: ANKAN BERA | Organization: ANKAN CORPORATION
 * License: MIT
 */
class BeraFallApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
