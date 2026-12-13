package com.xagen.diablo

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.math.Vector3
import kotlin.math.max
import kotlin.math.min

class DiabloGame : ApplicationAdapter() {
    private lateinit var camera: OrthographicCamera
    private lateinit var shapes: ShapeRenderer
    private lateinit var batch: SpriteBatch
    private lateinit var font: BitmapFont
    private val hero = Vector2(0f, 0f)
    private val enemies = mutableListOf<Vector2>()
    private val trees = mutableListOf<Vector2>()
    private var selected = -1
    private var worldTime = 0f
    private var attackFlash = 0f
    private val moveTarget = Vector2()
    private var movingToTouch = false
    private val names = arrayOf("ВОИН", "МАГ", "ЛУЧНИК")
    private val colors = arrayOf(Color(0.75f, 0.78f, 0.86f, 1f), Color(0.55f, 0.45f, 0.95f, 1f), Color(0.35f, 0.78f, 0.42f, 1f))

    override fun create() {
        camera = OrthographicCamera()
        shapes = ShapeRenderer()
        batch = SpriteBatch()
        font = BitmapFont()
        font.data.setScale(1.15f)
        repeat(75) {
            trees.add(Vector2(MathUtils.random(-950f, 950f), MathUtils.random(-950f, 950f)))
        }
        repeat(8) {
            enemies.add(Vector2(MathUtils.random(-420f, 420f), MathUtils.random(-420f, 420f)))
        }
        resize(Gdx.graphics.width, Gdx.graphics.height)
        Gdx.input.inputProcessor = object : InputAdapter() {
            override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean =
                handleTouchDown(screenX, screenY)
        }
    }

    override fun resize(width: Int, height: Int) {
        val safeHeight = max(1, height)
        camera.setToOrtho(false, safeHeight * 0.56f, safeHeight.toFloat())
        camera.position.set(hero.x, hero.y, 0f)
        camera.update()
    }

    override fun render() {
        val dt = min(Gdx.graphics.deltaTime, 0.05f)
        worldTime += dt
        attackFlash = max(0f, attackFlash - dt)
        if (selected >= 0) updateGame(dt)
        Gdx.gl.glClearColor(0.025f, 0.045f, 0.035f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT)
        if (selected < 0) drawSelection() else drawWorld()
    }

    private fun updateGame(dt: Float) {
        val speed = 230f * dt
        var dx = 0f
        var dy = 0f
        if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.LEFT)) dx -= 1f
        if (Gdx.input.isKeyPressed(Input.Keys.D) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) dx += 1f
        if (Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) dy += 1f
        if (Gdx.input.isKeyPressed(Input.Keys.S) || Gdx.input.isKeyPressed(Input.Keys.DOWN)) dy -= 1f
        if (movingToTouch && Gdx.input.isTouched) {
            val p = screenToWorld(Gdx.input.x, Gdx.input.y)
            moveTarget.set(p)
            val delta = moveTarget.sub(hero)
            if (delta.len() > 12f) { delta.nor(); dx = delta.x; dy = delta.y } else movingToTouch = false
        } else if (!Gdx.input.isTouched) movingToTouch = false
        if (dx != 0f || dy != 0f) {
            val len = Vector2(dx, dy).len()
            hero.add(dx / len * speed, dy / len * speed)
        }
        camera.position.set(hero.x, hero.y, 0f)
        camera.update()
        if (Gdx.input.justTouched()) {
            val p = screenToWorld(Gdx.input.x, Gdx.input.y)
            if (p.dst(hero) > 75f) { moveTarget.set(p); movingToTouch = true }
            else attackFlash = 0.22f
        }
        enemies.forEach { enemy ->
            val toHero = Vector2(hero).sub(enemy)
            if (toHero.len() in 1f..210f) enemy.mulAdd(toHero.nor(), 55f * dt)
        }
    }

    private fun screenToWorld(x: Int, y: Int): Vector2 {
        val v = Vector3(x.toFloat(), y.toFloat(), 0f)
        camera.unproject(v)
        return Vector2(v.x, v.y)
    }

    private fun drawSelection() {
        camera.position.set(0f, 0f, 0f); camera.update()
        shapes.projectionMatrix = camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = Color(0.035f, 0.075f, 0.055f, 1f)
        shapes.rect(-500f, -900f, 1000f, 1800f)
        for (i in 0..18) {
            shapes.color = Color(0.045f + (i % 3) * 0.008f, 0.12f, 0.075f, 1f)
            shapes.circle(MathUtils.sin(i * 8f) * 210f, -390f + i * 43f, 25f + (i % 4) * 7f)
        }
        val cardY = -110f
        for (i in 0..2) {
            val x = (i - 1) * 145f
            shapes.color = Color(0.10f, 0.14f, 0.12f, 1f)
            shapes.rect(x - 62f, cardY - 95f, 124f, 190f)
            shapes.color = colors[i]
            shapes.circle(x, cardY + 28f, 31f)
            shapes.color = Color(0.24f, 0.19f, 0.14f, 1f)
            shapes.rect(x - 22f, cardY - 48f, 44f, 48f)
        }
        shapes.end()
        batch.projectionMatrix = camera.combined
        batch.begin()
        font.color = Color.GOLD
        font.data.setScale(2.1f)
        font.draw(batch, "DIABLO", -75f, 330f)
        font.data.setScale(1.05f)
        font.color = Color.WHITE
        font.draw(batch, "ВЫБЕРИ ГЕРОЯ", -75f, 230f)
        for (i in 0..2) {
            font.color = Color.WHITE
            font.draw(batch, names[i], (i - 1) * 145f - 30f, -235f)
        }
        font.color = Color.LIGHT_GRAY
        font.draw(batch, "Нажми на класс персонажа", -100f, -330f)
        batch.end()
    }

    private fun drawWorld() {
        shapes.projectionMatrix = camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = Color(0.10f, 0.19f, 0.11f, 1f)
        shapes.rect(-2000f, -2000f, 4000f, 4000f)
        // Мягкие пятна травы и лесные деревья привязаны к координатам мира.
        for (i in -12..12) for (j in -12..12) {
            shapes.color = if ((i + j) % 2 == 0) Color(0.12f, 0.22f, 0.12f, 1f) else Color(0.105f, 0.20f, 0.115f, 1f)
            shapes.circle(i * 78f, j * 78f, 2.5f)
        }
        trees.forEach { t ->
            if (t.dst(hero) < 720f) {
                shapes.color = Color(0.20f, 0.12f, 0.07f, 1f)
                shapes.rect(t.x - 7f, t.y - 20f, 14f, 45f)
                shapes.color = Color(0.035f, 0.13f, 0.065f, 1f)
                shapes.circle(t.x, t.y + 24f, 35f)
                shapes.color = Color(0.055f, 0.19f, 0.085f, 1f)
                shapes.circle(t.x - 15f, t.y + 36f, 23f)
            }
        }
        enemies.forEach {
            shapes.color = Color(0.55f, 0.12f, 0.10f, 1f)
            shapes.circle(it.x, it.y, 18f)
        }
        shapes.color = colors[selected]
        shapes.circle(hero.x, hero.y, 19f)
        shapes.color = Color(0.95f, 0.78f, 0.53f, 1f)
        shapes.circle(hero.x, hero.y + 12f, 8f)
        if (attackFlash > 0f) {
            shapes.color = Color(1f, 0.75f, 0.25f, 0.45f)
            shapes.circle(hero.x, hero.y, 58f)
        }
        shapes.end()
        batch.projectionMatrix = camera.combined
        batch.begin()
        font.color = Color.WHITE
        font.data.setScale(1f)
        font.draw(batch, names[selected] + "  |  WASD / стрелки / касание", hero.x - 130f, hero.y + 110f)
        font.draw(batch, "Врагов: " + enemies.size, hero.x - 130f, hero.y + 82f)
        batch.end()
    }

    override fun dispose() {
        shapes.dispose()
        batch.dispose()
        font.dispose()
    }

    private fun handleTouchDown(screenX: Int, screenY: Int): Boolean {
        if (selected < 0) {
            val p = screenToWorld(screenX, screenY)
            val index = ((p.x + 217f) / 145f).toInt()
            if (p.y in -260f..40f && index in 0..2) {
                selected = index
                hero.set(0f, 0f)
                return true
            }
        }
        return false
    }
}
