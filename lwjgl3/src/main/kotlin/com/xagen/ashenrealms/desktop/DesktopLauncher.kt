package com.xagen.ashenrealms.desktop
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration
import com.xagen.ashenrealms.game.AshenRealmsGame
fun main() {
    val config=Lwjgl3ApplicationConfiguration().apply { setTitle("Ashen Realms"); setWindowedMode(1280,720); useVsync(true); setForegroundFPS(60) }
    Lwjgl3Application(AshenRealmsGame(),config)
}
