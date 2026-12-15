package com.ducvuathuduc.picofocusroom.app

import android.app.Application
import com.ducvuathuduc.picofocusroom.mainApp
import com.pico.spatial.ui.foundation.dsl.launch

class SpatialApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
