plugins { kotlin("jvm"); application }
kotlin { jvmToolchain(17) }
dependencies {
    implementation(project(":core"))
    implementation("com.badlogicgames.gdx:gdx-backend-lwjgl3:1.13.1")
    runtimeOnly("com.badlogicgames.gdx:gdx-platform:1.13.1:natives-desktop")
}
application { mainClass.set("com.xagen.ashenrealms.desktop.DesktopLauncherKt") }
tasks.named<JavaExec>("run") { workingDir = file("../android/src/main/assets") }
