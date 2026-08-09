package com.example.geolearn

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Triggers Hilt's codegen; holds no state of its own */
@HiltAndroidApp
class GeoLearnApplication : Application()
