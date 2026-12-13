import java.awt.Font
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import kotlin.math.ceil

plugins {
    kotlin("jvm") version "2.0.21" apply false
    kotlin("android") version "2.0.21" apply false
    id("com.android.application") version "8.7.3" apply false
}

allprojects { group = "com.xagen.ashenrealms"; version = "0.2.0" }

val generateRussianBitmapFont by tasks.registering {
    val outputDir = layout.projectDirectory.dir("android/src/main/assets/fonts").asFile
    outputs.dir(outputDir)
    doLast {
        outputDir.mkdirs()
        val glyphs = ((32..126).map { it.toChar() } +
            (0x0400..0x04FF).map { it.toChar() } + "Ёё№—↑↓×…•".map { it }).distinct()
        val cell = 32
        val columns = 16
        val rows = ceil(glyphs.size / columns.toDouble()).toInt()
        val width = columns * cell
        val height = rows * cell
        val image = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        val graphics = image.createGraphics()
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        graphics.font = Font("DejaVu Sans", Font.PLAIN, 16)
        graphics.color = java.awt.Color.WHITE
        val metrics = graphics.fontMetrics
        val lineHeight = metrics.height
        val descriptor = StringBuilder()
        descriptor.append("info face=\"DejaVu Sans\" size=36 bold=0 italic=0 charset=\"\" unicode=1 stretchH=100 smooth=1 aa=1 padding=0,0,0,0 spacing=1,1\n")
        descriptor.append("common lineHeight=$lineHeight base=${metrics.ascent} scaleW=$width scaleH=$height pages=1 packed=0\n")
        descriptor.append("page id=0 file=\"russian.png\"\n")
        descriptor.append("chars count=${glyphs.size}\n")
        glyphs.forEachIndexed { index, ch ->
            val col = index % columns
            val row = index / columns
            val x = col * cell + 4
            val y = row * cell + 4
            val advance = metrics.charWidth(ch).coerceAtLeast(4)
            if (ch != ' ') graphics.drawString(ch.toString(), x, y + metrics.ascent)
            val glyphWidth = if (ch == ' ') 0 else advance
            val glyphHeight = if (ch == ' ') 0 else lineHeight
            descriptor.append("char id=${ch.code} x=${if(ch==' ') 0 else x} y=${if(ch==' ') 0 else y} width=$glyphWidth height=$glyphHeight xoffset=0 yoffset=0 xadvance=${advance + 2} page=0 chnl=15\n")
        }
        descriptor.append("kernings count=0\n")
        graphics.dispose()
        ImageIO.write(image, "png", outputDir.resolve("russian.png"))
        outputDir.resolve("russian.fnt").writeText(descriptor.toString(), Charsets.UTF_8)
    }
}
