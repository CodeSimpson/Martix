package com.cubematrix

import android.app.Application
import com.cubematrix.di.ServiceLocator

class CubeMatrixApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)
    }
}
