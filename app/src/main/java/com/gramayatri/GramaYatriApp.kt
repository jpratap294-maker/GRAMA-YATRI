package com.gramayatri

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application class — triggers Hilt code generation.
 * Must be referenced in AndroidManifest.xml as android:name=".GramaYatriApp"
 */
@HiltAndroidApp
class GramaYatriApp : Application()
