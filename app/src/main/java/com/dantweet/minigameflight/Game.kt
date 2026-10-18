package com.dantweet.minigameflight

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class Kind(val speedMul: Float, val amp: Float, val freq: Float, val halfW: Float) {
    PLANE(1.0f, 0f, 0f, 26f),
    BALLOON(0.75f, 18f, 1.2f, 21f),
    HELI(1.3f, 22f, 1.8f, 30f),
    BIRDS(1.1f, 26f, 2.4f, 34f)
}

class Obstacle(val kind: Kind, var x: Float, var y: Float, val baseX: Float, val phase: Float) {
    var t = 0f
}

class Cloud(var x: Float, var y: Float, val scale: Float, val layer: Int)

class Game(private val prefs: SharedPreferences) {
    // Frame counter: read only inside the Canvas draw lambda to invalidate drawing.
    var tick by mutableLongStateOf(0L)
    var scoreInt by mutableIntStateOf(0)
    var hi by mutableIntStateOf(prefs.getInt("hi", 0))
    var showOver by mutableStateOf(false)
    var newHi by mutableStateOf(false)

    var onStart: () -> Unit = {}
    var onCrash: () -> Unit = {}

    val obstacles = mutableListOf<Obstacle>()
    val clouds = mutableListOf<Cloud>()

    var w = 0f
    var h = 0f
    var d = 1f
    var time = 0f
    var score = 0f
    var playerX = 0f
    var tilt = 0f
    var over = false
    var overTime = 0f
    var hitX = 0f
    var hitY = 0f

    private var pendingDx = 0f
    private var spawnTimer = 0f
    private var prevCorr = -1f
    private var prevMul = 1f

    val playerY get() = h - 480f
    val playerHalf get() = 26f * d

    fun setSize(width: Float, height: Float, density: Float) {
        val first = w == 0f
        w = width; h = height; d = density
        if (first) reset() else playerX = playerX.coerceIn(playerHalf, w - playerHalf)
    }

    fun reset() {
        obstacles.clear()
        score = 0f; scoreInt = 0
        over = false; showOver = false; newHi = false; overTime = 0f
        tilt = 0f; pendingDx = 0f
        playerX = w / 2f
        spawnTimer = 0.8f; prevCorr = -1f; prevMul = 1f
        if (clouds.isEmpty()) {
            repeat(10) {
                val layer = it % 3
                clouds.add(Cloud(Random.nextFloat() * w, Random.nextFloat() * h, 0.7f + layer * 0.35f + Random.nextFloat() * 0.3f, layer))
            }
        }
        onStart()
    }

    fun onDrag(dx: Float) {
        if (over) return
        val nx = (playerX + dx).coerceIn(playerHalf, w - playerHalf)
        pendingDx += nx - playerX
        playerX = nx
    }

    fun onTap() {
        if (over && overTime > 0.35f) reset()
    }

    private fun speedDp() = min(700f, 300f + score * 0.5f)

    fun update(dt: Float) {
        if (w == 0f || dt <= 0f) return
        time += dt
        if (over) {
            overTime += dt
            if (overTime > 0.5f) showOver = true
            return
        }
        val spDp = speedDp()
        val sp = spDp * d
        score += spDp * dt * 0.03f
        if (score.toInt() != scoreInt) scoreInt = score.toInt()

        val target = (pendingDx / dt / (900f * d)).coerceIn(-1f, 1f) * 15f
        pendingDx = 0f
        tilt += (target - tilt) * min(1f, dt * 10f)

        val layerSpeed = floatArrayOf(0.15f, 0.28f, 0.45f)
        for (c in clouds) {
            c.y += sp * layerSpeed[c.layer] * dt
            if (c.y > h + 60f * d) {
                c.y = -60f * d
                c.x = Random.nextFloat() * w
            }
        }

        spawnTimer -= dt
        if (spawnTimer <= 0f) spawnRow()

        val it = obstacles.iterator()
        while (it.hasNext()) {
            val o = it.next()
            o.t += dt
            o.y += sp * o.kind.speedMul * dt
            o.x = o.baseX + o.kind.amp * d * sin(o.t * o.kind.freq + o.phase)
            if (o.y > h + 100f * d) it.remove()
        }

        if (collides()) {
            over = true
            overTime = 0f
            hitX = playerX; hitY = playerY
            onCrash()
            if (scoreInt > hi) {
                hi = scoreInt
                newHi = true
                prefs.edit().putInt("hi", hi).apply()
            }
        }
    }

    private fun available(): List<Kind> {
        val l = mutableListOf(Kind.PLANE, Kind.PLANE)
        if (scoreInt >= 80) l += Kind.BALLOON
        if (scoreInt >= 200) l += Kind.HELI
        if (scoreInt >= 350) l += Kind.BIRDS
        return l
    }

    // Each row leaves a guaranteed free corridor; the gap to the next row grows with the lateral shift.
    private fun spawnRow() {
        val kind = available().random()
        val progress = (score / 900f).coerceIn(0f, 1f)
        val hw = (44f - 12f * progress) * d
        val margin = hw + 6f * d
        var corr = margin + Random.nextFloat() * max(1f, w - 2 * margin)
        if (prevCorr >= 0f) {
            // A faster row overtakes the previous one, so their corridors must overlap.
            val maxShift = if (kind.speedMul > prevMul) hw * 0.9f else w
            corr = corr.coerceIn(prevCorr - maxShift, prevCorr + maxShift).coerceIn(margin, w - margin)
        }
        val shift = if (prevCorr >= 0f) abs(corr - prevCorr) / d else 0f

        var count = 1
        if (score > 150 && Random.nextFloat() < 0.5f) count++
        if (score > 400 && Random.nextFloat() < 0.4f) count++
        val clear = hw + (kind.halfW + kind.amp) * d
        val placed = mutableListOf<Float>()
        repeat(count) {
            for (attempt in 0 until 12) {
                val x = Random.nextFloat() * w
                if (abs(x - corr) >= clear && placed.all { p -> abs(p - x) > 70f * d }) {
                    placed += x
                    break
                }
            }
        }
        if (placed.isEmpty()) placed += if (corr > w / 2) max(0f, corr - clear) else min(w, corr + clear)
        for (x in placed) {
            obstacles.add(Obstacle(kind, x, -70f * d, x, Random.nextFloat() * 6.28f))
        }
        prevCorr = corr; prevMul = kind.speedMul
        val gapBase = 1.3f - 0.68f * progress
        spawnTimer = gapBase + shift / 1400f
    }

    // Circles (dx, dy, r) in dp relative to the sprite center.
    private val planeCircles = arrayOf(floatArrayOf(0f, -6f, 8f), floatArrayOf(-11f, 6f, 8f), floatArrayOf(11f, 6f, 8f))

    private fun obstacleCircles(o: Obstacle): List<FloatArray> = when (o.kind) {
        Kind.PLANE -> listOf(floatArrayOf(0f, 6f, 8f), floatArrayOf(-10f, -6f, 8f), floatArrayOf(10f, -6f, 8f))
        Kind.BALLOON -> listOf(floatArrayOf(0f, -6f, 20f), floatArrayOf(0f, 26f, 6f))
        Kind.HELI -> listOf(floatArrayOf(0f, 0f, 20f))
        Kind.BIRDS -> listOf(floatArrayOf(0f, 0f, 9f), floatArrayOf(-22f, -16f, 9f), floatArrayOf(22f, -16f, 9f))
    }

    private fun collides(): Boolean {
        val py = playerY
        for (o in obstacles) {
            if (abs(o.y - py) > 120f * d) continue
            for (oc in obstacleCircles(o)) {
                for (pc in planeCircles) {
                    val dx = (o.x + oc[0] * d) - (playerX + pc[0] * d)
                    val dy = (o.y + oc[1] * d) - (py + pc[1] * d)
                    val r = (oc[2] + pc[2]) * d
                    if (dx * dx + dy * dy < r * r) return true
                }
            }
        }
        return false
    }
}
