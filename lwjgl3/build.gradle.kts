plugins {
    kotlin("jvm")
    application
}
kotlin { jvmToolchain(17) }
dependencies {
    implementation(project(":core"))
    implementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:1.13.1")
    runtimeOnly("com.badlogicgames.gdx:gdx-platform:1.13.1:natives-desktop")
    runtimeOnly("com.badlogicgames.gdx:gdx-platform:1.13.1:natives-windows")
}
application { mainClass.set("com.xagen.diablo.desktop.DesktopLauncherKt") }
