package app.anpda

import android.app.Application

class AnPdaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: AnPdaApp
            private set
    }
}
