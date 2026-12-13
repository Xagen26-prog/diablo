package com.xagen.diablo.desktop

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration
import com.xagen.diablo.DiabloGame

fun main() {
    val config = Lwjgl3ApplicationConfiguration()
    config.setTitle("Diablo Mobile")
    config.setWindowedMode(480, 854)
    config.useVsync(true)
    config.setForegroundFPS(60)
    Lwjgl3Application(DiabloGame(), config)
}
