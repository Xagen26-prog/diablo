package com.xagen.ashenrealms
import android.os.Bundle
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration
import com.xagen.ashenrealms.game.AshenRealmsGame
class AndroidLauncher : AndroidApplication() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val config=AndroidApplicationConfiguration().apply {
            useAccelerometer=false; useCompass=false; useWakelock=true; useImmersiveMode=true; numSamples=2
        }
        initialize(AshenRealmsGame(),config)
    }
}
