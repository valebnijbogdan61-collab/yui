package com.bohdan.horror

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

enum class Phase { STREET, ROOM, KEY, OUTSIDE, ENDED, CUT, STAIRS, DOORHIT, STREET2, CHASE2, LAB, APT5 }
enum class MM { WATCH, HIT, CHASE, EARS, KNEEL, FALLEN, RUSH, DRAGGED, GONE, STAIRRUN, STUN, TURBO }

class Game {
    companion object {
        const val PI = 3.14159265f
        const val MAX_CHARGE_SEC = 2.4f
        const val GIBN = 40
        const val DEG = 57.29578f
        val CAB_TEXT = arrayOf("Порожньо...", "Старі тарілки. Ключів нема", "Крупа й сіль. Нічого", "Каструлі. Ключа тут нема")
    }

    // ---- player ----
    var px = 0f; var pz = -6f; var yaw = 0f; var pitch = 0f
    var camRoll = 0f; var camYOff = 0f
    var limp = false; var grabs = 0
    var phase = Phase.STREET

    // ---- input (written by UI thread) ----
    @Volatile var moveX = 0f
    @Volatile var moveY = 0f
    @Volatile var throwHeld = false
    @Volatile var wantRestart = false
    private var lookDx = 0f; private var lookDy = 0f
    @Volatile private var ePressed = false
    @Volatile private var fPressed = false
    @Volatile private var pendingKey: Char = ' '
    fun addLook(dx: Float, dy: Float) { synchronized(this) { lookDx += dx; lookDy += dy } }
    fun pressE() { ePressed = true }
    fun pressF() { fPressed = true }
    fun pressShoot() { shootPressed = true }
    fun phoneKey(c: Char) { pendingKey = c }

    // ---- monster ----
    var mm = MM.WATCH
    var mx = -0.3f; var mz = 4.6f; var mYaw = 175f
    var mPitch = 0f; var mRoll = 0f; var mYOff = 0f; var mSY = 1f
    var monsterVisible = false
    private var scared = false

    // ---- world state ----
    var doorAng = 0f; private var doorTarget = 0f; private var doorSpeed = 160f
    var fridgeAng = 0f; var fridgeOpen = false
    val cabAng = FloatArray(4); val cabOpen = BooleanArray(4)
    var melons = Tweak.melons; var holding = false; var charging = false; var charge = 0f
    var hasKey = false; var keyTimer = -1f
    var keyVisible = false

    // ---- projectile ----
    var projActive = false; var projT = 0f; var projDur = 0.45f; private var projHit = false; private var projWeak = false
    val projFrom = FloatArray(3); val projTo = FloatArray(3); val projPos = FloatArray(3)

    // ---- HUD state ----
    @Volatile var prompt: String? = null
    var msg = ""; var msgT = 0f
    var fade = 0f; var flash = 0f
    var bigText = ""; var bigT = 0f
    var showF = false
    var phoneOpen = false; var phoneNum = ""
    val phoneLines = java.util.concurrent.CopyOnWriteArrayList<String>()
    var dead = false; var deadText = ""
    var endScreen = false

    // ---- misc timers ----
    var time = 0f
    private var transT = 0f; private var teleported = false
    private var grabT = 0f; private var grabDx = 0f; private var grabDz = 0f; private var grabReset = false; private var grabShock1 = false; private var grabShock2 = false
    private var stepT = 0f
    private var screamT = 0f
    private var callMode = 911
    private var gunT = 0f
    var gunLevel = 0f
    var endBlack = false
    var scene = 0
    var py = 0f
    var camLift = 0f
    var mBaseY = 0f
    var bloodLevel = 0
    var cut = false
    var eyes = 0f
    var canShoot = false
    var endMsg = ""
    @Volatile private var shootPressed = false
    private var gunFired = false
    private var cutStep = 0; private var cutT = 0f; private var cutSub = 0; private var cutMark = 0f
    private val cutFired = BooleanArray(3)
    private var cutShock = false; private var tdx = 0f; private var tdz = 0f
    private var wk1 = false; private var wk2 = false; private var chewOn = false
    private var stairSpawned = false; private var wpi = 0
    private val stairPath = arrayOf(
        floatArrayOf(-0.8f, 4.5f, 4.5f), floatArrayOf(-0.8f, 3.0f, 1.5f), floatArrayOf(-0.8f, 3.0f, 0.6f)
    )
    private var stairTriggered = false; private var stairT = 0f; private var stunDone = false
    private var safeX = 0f; private var safeZ = 0f
    private var st1 = false; private var st2 = false; private var st3 = false
    var bx = 0f; var bBaseY = 0f; var bz = 0f; var bYaw = 0f; var bPitch = 0f; var bVisible = false
    var nDoorOpen = false
    var hasTaser = false; var canTaser = false
    private var stunT = 0f; private var burst = false
    private var rs = 0f; private var rb = 0f; private var rescueSub = 0; private var rescueMark = 0f
    private var doorHits = 0; private var toStreetT = 0f; private var streetTele = false
    var chaseVisible = false
    var mutantOn = false; var mutantScale = 0f; var mutantSpikes = 0
    var caveOn = false; var dropOn = false; var dropX = 0f; var dropZ = 0f
    var dlgSpeaker = 0; private var dlgShown = 0f; private var dlgFull = ""; var dlgDone = false
    private val dlgQ = ArrayList<Pair<Int, String>>(); private var dlgAuto = false; private var dlgWait = 0f; private var dlgActive = false
    @Volatile private var nextPressed = false
    fun pressNext() { nextPressed = true }
    private var confSub = 0; private var lastHit = 0f
    private var apState = 0; private var apT = 0f; private var apKnock = 0f
    var labState = 0
    var frozen = false; var zapping = false; var hasSyringe = false; var gibOn = false
    private var jumpT = 0f; var canJump = false
    private var chaseState = 0; private var chaseT = 0f; private var jx0 = 0f
    private var ms = 0f; private var bs = 0f; private var haltT = 0f; private var zapT = 0f; private var riseT = 0f; private var gibT = 0f
    val gib = FloatArray(GIBN * 6)
    private val rnd = kotlin.random.Random(11)
    private val labCum = FloatArray(LabData.route.size).also { c ->
        for (i in 1 until LabData.route.size) {
            val a = LabData.route[i - 1]; val b = LabData.route[i]
            val dx = b[0] - a[0]; val dz = b[1] - a[1]
            c[i] = c[i - 1] + sqrt(dx * dx + dz * dz)
        }
    }
    private val rescuePath = arrayOf(
        floatArrayOf(-0.8f, 3.0f, 0.6f), floatArrayOf(0.8f, 3.0f, 1.5f), floatArrayOf(0.8f, 1.5f, 4.5f),
        floatArrayOf(0.0f, 1.5f, 5.0f), floatArrayOf(-0.8f, 1.5f, 4.5f), floatArrayOf(-0.8f, 0.0f, 1.5f),
        floatArrayOf(-0.8f, 0.0f, 0.8f), floatArrayOf(-1.15f, 0.0f, 0.5f), floatArrayOf(-1.15f, 0.0f, -1.6f)
    )
    private val rescueCum = FloatArray(rescuePath.size).also { c ->
        for (i in 1 until rescuePath.size) {
            val a = rescuePath[i - 1]; val b = rescuePath[i]
            val dx = b[0] - a[0]; val dy = b[1] - a[1]; val dz = b[2] - a[2]
            c[i] = c[i - 1] + sqrt(dx * dx + dy * dy + dz * dz)
        }
    }
    private var callState = 0; private var callT = 0f; private var etaT = 0f; private var callLine = 0
    private var broke = false
    private var endT = 0f

    private val script911 = arrayOf(
        0.6f to "— 911, what's your emergency?",
        2.8f to "— ...?",
        4.4f to "— Sir, I need your address. Stay on the line.",
        6.4f to "— Do you speak English? Hello?",
        8.2f to "(Ти нічого не розумієш)"
    )

    fun resumeAudio() {
        if (dead || phase == Phase.ENDED) return
        if (phase == Phase.ROOM || phase == Phase.KEY) Audio.loop("drone", 0.6f)
        if (phase == Phase.OUTSIDE) Audio.loop("tense", 0.7f)
    }

    private fun actionLabelNow(): String {
        if (cut || dead) return ""
        if (canShoot) return "ВИСТРІЛ"
        if (phase == Phase.STREET2 && hasTaser) return if (burst && px < -27f) "СТРИБНУТИ" else "ШОКЕР"
        if (phase == Phase.CHASE2 && canJump) return "СТРИБНУТИ"
        if (phase == Phase.LAB && labState == 4 && hasTaser) return "ШОКЕР"
        return ""
    }

    fun hudSnapshot(): HudState = HudState(
        prompt, msg, msgT, fade, flash, bigText, bigT, keyTimer, phase == Phase.KEY,
        holding, charging, charge, showF, phoneOpen, phoneNum, phoneLines.toList(),
        dead, deadText, endScreen, gunLevel, endBlack, cut, eyes, canShoot, endMsg, canTaser, actionLabelNow(), dlgSpeaker, dialogueText(), dlgDone
    )

    private fun say(s: String) { msg = s; msgT = 3.2f }

    private fun collide(x0: Float, z0: Float): FloatArray {
        if (scene == 1) {
            val cx = max(-1.35f, min(1.35f, x0)); val cz = max(0.25f, min(5.3f, z0))
            return pushOut(-0.15f, 1.5f, 0.15f, 4.5f, cx, cz, 0.3f)
        }
        if (scene == 2) {
            var lx = x0; var lz = z0
            for (iter in 0 until 3) for (b in LabData.solids) pushOut(b[0], b[1], b[2], b[3], lx, lz, 0.3f).let { lx = it[0]; lz = it[1] }
            if (caveOn) pushOut(18f, 9f, 21f, 12f, lx, lz, 0.3f).let { lx = it[0]; lz = it[1] }
            return floatArrayOf(lx, lz)
        }
        var x = x0; var z = z0
        val r = 0.3f
        for (iter in 0 until 3) {
            for (b in Colliders.boxes) pushOut(b[0], b[1], b[2], b[3], x, z, r).let { x = it[0]; z = it[1] }
            if (doorAng < 75f) pushOut(-0.45f, -0.3f, 0.45f, 0f, x, z, r).let { x = it[0]; z = it[1] }
            if (chaseVisible) {
                for (b in ChaseData.solids) pushOut(b[0], b[1], b[2], b[3], x, z, r).let { x = it[0]; z = it[1] }
                if (jumpT <= 0f) for (fx in ChaseData.fences) pushOut(fx - 0.25f, -17f, fx + 0.25f, -0.4f, x, z, r).let { x = it[0]; z = it[1] }
                if (jumpT <= 0f && phase == Phase.STREET2) pushOut(-31.3f, -17f, -30.7f, -0.4f, x, z, r).let { x = it[0]; z = it[1] }
            }
        }
        val zMax = if (chaseVisible && !(phase == Phase.CHASE2 && chaseState == 0)) -0.5f else 5.8f
        x = max(-37f, min(if (chaseVisible) 262f else 37f, x)); z = max(-16.5f, min(zMax, z))
        return floatArrayOf(x, z)
    }

    private fun pushOut(x0: Float, z0: Float, x1: Float, z1: Float, x: Float, z: Float, r: Float): FloatArray {
        val cx = max(x0, min(x, x1)); val cz = max(z0, min(z, z1))
        val dx = x - cx; val dz = z - cz
        val d2 = dx * dx + dz * dz
        if (d2 >= r * r) return floatArrayOf(x, z)
        if (d2 > 1e-6f) {
            val d = sqrt(d2); val k = (r - d) / d
            return floatArrayOf(x + dx * k, z + dz * k)
        }
        val l = x - x0; val rr = x1 - x; val t = z - z0; val b = z1 - z
        val m = min(min(l, rr), min(t, b))
        return when (m) {
            l -> floatArrayOf(x0 - r, z)
            rr -> floatArrayOf(x1 + r, z)
            t -> floatArrayOf(x, z0 - r)
            else -> floatArrayOf(x, z1 + r)
        }
    }

    private fun dist(ax: Float, az: Float, bx: Float, bz: Float): Float { val dx = ax - bx; val dz = az - bz; return sqrt(dx * dx + dz * dz) }

    private fun isSeen(): Boolean {
        val dx = mx - px; val dy = 1.3f - 1.6f; val dz = mz - pz
        val len = sqrt(dx * dx + dy * dy + dz * dz)
        if (len < 0.01f) return true
        val fx = cos(pitch / DEG) * sin(yaw / DEG); val fy = sin(pitch / DEG); val fz = cos(pitch / DEG) * cos(yaw / DEG)
        return (dx * fx + dy * fy + dz * fz) / len > 0.80f && len < 14f
    }

    private fun facing(tx: Float, tz: Float): Float {
        val dx = tx - px; val dz = tz - pz; val len = sqrt(dx * dx + dz * dz)
        if (len < 0.01f) return 1f
        return (dx * sin(yaw / DEG) + dz * cos(yaw / DEG)) / len
    }

    private fun die(text: String, black: Boolean = false) {
        if (dead) return
        dead = true; deadText = text
        Audio.stopAll(); Audio.play("scare"); flash = 1f
        if (black) { fade = 1f; Audio.play("scream", 1f); Audio.play("thud") }
        yaw = atan2(mx - px, mz - pz) * DEG; pitch = 8f
        holding = false; charging = false; charge = 0f; phoneOpen = false
    }

    // candidate interaction
    private var cType = 0; private var cIdx = 0

    private fun findCandidate() {
        cType = 0; cIdx = 0
        var found: String? = null
        var best = 99f
        fun consider(type: Int, idx: Int, d: Float, maxD: Float, label: String) {
            if (d < maxD && d < best) { best = d; cType = type; cIdx = idx; found = label }
        }
        if (phase == Phase.STREET) { consider(1, 0, dist(px, pz, 0f, -0.5f), 2.4f, "Зайти") }
        if (phase == Phase.STAIRS && stunDone && py < 0.5f) consider(7, 0, dist(px, pz, 0f, 0.4f), 1.6f, "Двері")
        if (phase == Phase.DOORHIT) consider(8, 0, dist(px, pz, 0f, 0.4f), 2.5f, "Вибити двері")
        if (phase == Phase.STREET2 && !hasTaser) consider(9, 0, dist(px, pz, -13f, -2.8f), 1.8f, "Взяти електрошокер")
        if (phase == Phase.LAB) {
            if (labState == 1) consider(10, 0, dist(px, pz, LabData.BTN_X, LabData.BTN_Z), 3.4f, "Червона кнопка")
            if (labState == 3 && !hasSyringe) consider(11, 0, dist(px, pz, LabData.SYR_X, LabData.SYR_Z), 2.0f, "Взяти шприц")
            if (labState == 3 && hasSyringe) consider(12, 0, dist(px, pz, mx, mz), 2.6f, "Вколоти шприц")
        }
        if (phase == Phase.APT5 && apState == 0) consider(13, 0, dist(px, pz, bx, bz), 2.4f, "Вдарити шокером")
        if (phase == Phase.APT5 && apState == 1) consider(14, 0, dist(px, pz, 0f, 0.4f), 2.8f, "Тримати двері")
        if (phase == Phase.ROOM || phase == Phase.KEY) {
            val fd = dist(px, pz, 0.8f, 5.0f)
            if (!fridgeOpen) consider(2, 0, fd, 1.8f, "Відкрити холодильник")
            else if (melons > 0 && !holding) consider(3, 0, fd, 1.8f, "Взяти кавун")
            for (i in 0 until 4) consider(4, i, dist(px, pz, -3.6f + i * 0.675f + 0.33f, 5.1f), 1.2f, if (cabOpen[i]) "Закрити шафку" else "Відкрити шафку")
            if (phase == Phase.KEY && !hasKey) consider(5, 0, dist(px, pz, 0.15f, 0.55f), 1.4f, "Взяти ключ")
            consider(6, 0, dist(px, pz, 0f, 0.3f), 1.6f, if (hasKey) "Відчинити двері" else "Двері")
        }
        prompt = found
    }

    private fun startGrab() {
        grabs++
        if (grabs > 3) { die("Монстр тебе дістав"); return }
        grabT = 4.2f; grabReset = false; grabShock1 = false; grabShock2 = false
        val dx = px - mx; val dz = pz - mz; val l = max(0.01f, sqrt(dx * dx + dz * dz))
        grabDx = dx / l; grabDz = dz / l
        flash = 1f; Audio.play("thud"); Audio.play("scare", 0.7f)
        charging = false; charge = 0f
    }

    private fun updateGrab(dt: Float) {
        grabT -= dt
        val t = 4.2f - grabT
        if (t < 0.5f) {
            val n = collide(px + grabDx * 8f * dt, pz + grabDz * 8f * dt); px = n[0]; pz = n[1]
            camRoll = 25f * (t / 0.5f); pitch = -20f
        } else if (t < 1.0f) {
            fade = (t - 0.5f) / 0.5f
        } else if (t < 2.8f) {
            fade = 1f
            flash = if (((t * 14f).toInt() % 2) == 0) 0.55f else 0f
            if (!grabShock1) { grabShock1 = true; Audio.play("shock") }
            if (t > 1.8f && !grabShock2) { grabShock2 = true; Audio.play("shock") }
        } else {
            if (!grabReset) {
                grabReset = true; limp = true; camRoll = 0f; pitch = 0f
                val far = if (dist(px, pz, -0.3f, 4.6f) > dist(px, pz, 3.0f, 4.8f)) floatArrayOf(-0.3f, 4.6f) else floatArrayOf(3.0f, 4.8f)
                mx = far[0]; mz = far[1]; mm = MM.WATCH
                say("Нога болить... Але ти живий")
            }
            fade = max(0f, 1f - (t - 2.8f) / 0.8f)
        }
        if (grabT <= 0f) { grabT = 0f; fade = 0f; flash = 0f; camRoll = 0f }
    }

    private fun poseMonster(dt: Float) {
        var tp = 0f; var roll = 0f; var yo = 0f; var sy = 1f
        when (mm) {
            MM.WATCH -> { if (!isSeen()) roll = if (((time * 12f).toInt() % 2) == 0) 1.5f else -1.5f }
            MM.HIT -> { tp = 28f; roll = sin(time * 20f) * 2.5f }
            MM.CHASE -> { tp = 10f; roll = sin(time * 5f) * 6f; yo = abs(sin(time * 5f)) * 0.05f }
            MM.RUSH -> { tp = 15f; roll = sin(time * 7f) * 8f; yo = abs(sin(time * 7f)) * 0.06f }
            MM.EARS -> { tp = 20f; roll = sin(time * 30f) * 7f }
            MM.KNEEL -> { tp = 15f; sy = 0.62f; roll = sin(time * 18f) * 3f }
            MM.FALLEN, MM.DRAGGED -> { tp = 90f; yo = 0.2f }
            MM.GONE -> {}
            MM.STAIRRUN -> { tp = 18f; roll = sin(time * 9f) * 8f; yo = abs(sin(time * 9f)) * 0.05f }
            MM.STUN -> { tp = -12f; roll = sin(time * 35f) * 4f }
            MM.TURBO -> { tp = 22f; roll = sin(time * 11f) * 9f; yo = abs(sin(time * 11f)) * 0.08f }
        }
        val k = min(1f, dt * 6f)
        mPitch += (tp - mPitch) * k; mRoll = roll; mYOff += (yo - mYOff) * k; mSY += (sy - mSY) * k
    }

    private fun spawnProjectile(hit: Boolean, weak: Boolean) {
        projActive = true; projT = 0f; projHit = hit; projWeak = weak
        projFrom[0] = px; projFrom[1] = 1.3f; projFrom[2] = pz
        if (hit) { projTo[0] = mx; projTo[1] = 1.9f; projTo[2] = mz; projDur = 0.4f }
        else {
            val d = if (weak) 2.5f else 7f
            projTo[0] = px + sin(yaw / DEG) * d; projTo[1] = 0.12f; projTo[2] = pz + cos(yaw / DEG) * d; projDur = 0.6f
        }
        holding = false
    }

    private fun updateProjectile(dt: Float) {
        projT += dt
        val k = min(1f, projT / projDur)
        for (i in 0 until 3) projPos[i] = projFrom[i] + (projTo[i] - projFrom[i]) * k
        projPos[1] += sin(k * PI) * 0.7f
        if (k >= 1f) {
            projActive = false
            Audio.play("splat"); flash = 0.5f
            if (projHit) {
                mm = MM.HIT; phase = Phase.KEY; keyTimer = Tweak.keyTime; keyVisible = true
                say("Влучив! Монстр прикрив голову. Знайди ключ — ${Tweak.keyTime.toInt()} с!")
            } else say(if (projWeak) "Слабо! Тримай довше, до червоного" else "Промах!")
        }
    }

    fun update(dtIn: Float) {
        val dt = min(dtIn, 0.05f); time += dt
        var ldx = 0f; var ldy = 0f
        synchronized(this) { ldx = lookDx; ldy = lookDy; lookDx = 0f; lookDy = 0f }
        if (msgT > 0f) msgT -= dt
        if (flash > 0f && grabT <= 0f) flash = max(0f, flash - dt * 2.5f)
        if (bigT > 0f) bigT -= dt

        val e = ePressed; ePressed = false
        val f = fPressed; fPressed = false
        val key = pendingKey; pendingKey = ' '
        val sh = shootPressed; shootPressed = false

        // door / fridge / cabinets animation
        val dstep = doorSpeed * dt
        if (doorAng < doorTarget) doorAng = min(doorTarget, doorAng + dstep) else if (doorAng > doorTarget) doorAng = max(doorTarget, doorAng - dstep)
        val ft = if (fridgeOpen) 95f else 0f
        fridgeAng += (ft - fridgeAng) * min(1f, dt * 6f)
        for (i in 0 until 4) cabAng[i] += ((if (cabOpen[i]) 100f else 0f) - cabAng[i]) * min(1f, dt * 7f)

        updateDialogue(dt)
        poseMonster(dt)
        monsterVisible = phase != Phase.STREET && mm != MM.GONE
        showF = phase == Phase.OUTSIDE && callState == 0 && !dead

        if (projActive) updateProjectile(dt)

        if (dead) { camRoll = 0f; return }
        if (phase == Phase.ENDED) {
            endT += dt
            if (endT < 1.5f) fade = endT / 1.5f else { fade = 1f; endScreen = true }
            return
        }
        if (phase == Phase.CUT) { updateCut(dt); return }
        if (toStreetT > 0f) { updateToStreet(dt); return }

        // ---- scene transition: street -> room ----
        if (transT > 0f) {
            transT -= dt
            if (transT > 0.7f) { fade = (1.4f - transT) / 0.7f; doorTarget = 100f }
            else {
                if (!teleported) {
                    teleported = true; px = 0f; pz = 0.6f; yaw = 0f; pitch = 0f
                    doorAng = 0f; doorTarget = 0f; phase = Phase.ROOM
                    Audio.loop("drone", 0.6f)
                    mm = MM.WATCH; mx = -0.3f; mz = 4.6f; mYaw = 175f
                }
                fade = max(0f, transT / 0.7f)
            }
            return
        }

        // ---- look / move ----
        if (grabT > 0f) { updateGrab(dt); return }
        yaw -= ldx * Settings.sens; pitch -= ldy * Settings.sens
        if (pitch > 75f) pitch = 75f; if (pitch < -75f) pitch = -75f
        val mvx = moveX; val mvy = moveY
        val ml = min(1f, sqrt(mvx * mvx + mvy * mvy))
        val speed = if (phase == Phase.CHASE2 || phase == Phase.LAB) 5.0f else if (limp) Tweak.limpSpeed else Tweak.walkSpeed
        val fx = sin(yaw / DEG); val fz = cos(yaw / DEG)
        val rx = -fz; val rz = fx
        if (ml > 0.05f) {
            val len = max(0.001f, sqrt(mvx * mvx + mvy * mvy))
            val dirx = (fx * mvy + rx * mvx) / len; val dirz = (fz * mvy + rz * mvx) / len
            val n = collide(px + dirx * speed * ml * dt, pz + dirz * speed * ml * dt)
            px = n[0]; pz = n[1]
            stepT += dt * ml
            if (stepT > 0.5f) { stepT = 0f; Audio.play("step", 0.5f) }
        }
        camYOff = sin(time * (if (limp) 6f else 9f)) * 0.03f * ml
        camRoll = if (limp) sin(time * 3f) * 1.2f * ml else 0f

        // ---- interactions ----
        findCandidate()
        if (e) doInteract()

        // ---- throwing melon ----
        if (holding) {
            if (throwHeld) {
                charging = true; charge += dt / MAX_CHARGE_SEC
                if (charge > 1.0f) {
                    holding = false; charging = false; charge = 0f; flash = 1f; Audio.play("splat")
                    say("Кавун вибухнув у руках!")
                    if (phase == Phase.ROOM && mm == MM.WATCH) mm = MM.RUSH
                }
            } else if (charging) {
                val fill = charge; charging = false; charge = 0f
                val inFront = facing(mx, mz) > 0.85f
                if (fill >= 0.8f && inFront && monsterVisible && (mm == MM.WATCH || mm == MM.RUSH)) spawnProjectile(true, false)
                else spawnProjectile(false, fill < 0.8f)
            }
        } else { charging = false; if (!throwHeld) charge = 0f }

        // ---- monster logic ----
        updateMonsterOnly(dt)
        if (phase == Phase.ROOM && !scared && isSeen() && dist(px, pz, mx, mz) < 9f) { scared = true; Audio.play("scare"); flash = 0.6f }

        // ---- key phase ----
        if (phase == Phase.KEY && keyTimer > 0f) {
            keyTimer -= dt
            if (keyTimer <= 0f) { keyTimer = 0f; mm = MM.RUSH; say("Час вийшов!") }
        }

        if (phase == Phase.STAIRS) {
            if (sh && canShoot) fireShot()
            updateStairs(dt)
        }
        if (phase == Phase.STREET2) updateStreet2(dt, sh)
        if (phase == Phase.CHASE2) updateChase2(dt, sh)
        if (phase == Phase.LAB) updateLab(dt, sh)
        if (phase == Phase.APT5) updateApt5(dt)

        // ---- outside logic ----
        if (phase == Phase.OUTSIDE) {
            screamT -= dt
            if (screamT <= 0f) { screamT = 3f + (time * 7f) % 4f; Audio.play("scream", 0.5f) }
            if (mm == MM.HIT && pz < -0.7f && doorTarget != 0f) { doorTarget = 0f; doorSpeed = 160f }
            if (f && callState == 0) phoneOpen = !phoneOpen
            if (phoneOpen) updatePhone(key)
            if (callState >= 1) updateCall(dt)
            if (callMode == 911 && gunT <= 0f && !dead && mm == MM.CHASE && dist(px, pz, mx, mz) < 4f) { gunT = 0.001f; showFClear() }
            if (gunT > 0f) updateGun(dt)
        }
    }

    // Монстр проходить між кімнатою і вулицею лише через дверний отвір
    private fun pathTarget(): FloatArray {
        val mIn = mz > 0.05f; val pIn = pz > 0.05f
        if (mIn == pIn) return floatArrayOf(px, pz)
        val sgn = if (mIn) 1f else -1f
        if (mz * sgn > 0.5f && abs(mx) > 0.25f) return floatArrayOf(0f, 0.6f * sgn)
        if (mz * sgn > -0.8f) return floatArrayOf(0f, -0.9f * sgn)
        return floatArrayOf(px, pz)
    }

    private fun showFClear() { phoneOpen = false; throwHeld = false }

    private fun updateGun(dt: Float) {
        gunT += dt
        val want = atan2(mx - px, mz - pz) * DEG
        var dy = want - yaw
        while (dy > 180f) dy -= 360f
        while (dy < -180f) dy += 360f
        yaw += dy * min(1f, dt * 6f); pitch += (4f - pitch) * min(1f, dt * 6f)
        gunLevel = min(1f, gunT / 1.0f)
        if (!gunFired && gunT >= 1.3f) { gunFired = true; Audio.stopAll(); Audio.play("shot", 1f); flash = 1f; startCut1() }
    }

    // ---------------- продовження після пострілу (911): сцена, під'їзд ----------------
    private fun startCut1() {
        gunT = 0f; cut = true; phase = Phase.CUT; cutStep = 1; cutT = 0f; cutSub = 0; cutShock = false
        for (i in 0..2) cutFired[i] = false
        mm = MM.EARS
        Audio.play("scream", 1f); Audio.play("scare", 0.8f)
    }

    private fun updateCut(dt: Float) {
        cutT += dt
        when (cutStep) {
            1 -> cutShoot(dt)
            2 -> cutEyes()
            3 -> cutWake()
            4 -> cutRescue(dt)
            5 -> cutJumpKick(dt)
            6 -> cutWakeBlue()
            7 -> cutBlueDoor(dt)
            8 -> cutBlueOut(dt)
            9 -> cutMutant(dt)
            10 -> cutConfront(dt)
            11 -> cutAptWake()
            12 -> cutRevive(dt)
            14 -> cutDoor(dt)
        }
    }

    private fun cutShoot(dt: Float) {
        val shotAt = floatArrayOf(0.7f, 1.3f, 1.9f)
        for (i in 0..2) if (!cutFired[i] && cutT >= shotAt[i]) { cutFired[i] = true; Audio.play("shot", 1f); flash = 1f }
        val dx = px - mx; val dz = pz - mz
        val d = max(0.01f, sqrt(dx * dx + dz * dz))
        mYaw = atan2(dx, dz) * DEG
        if (cutSub < 2) gunLevel = 1f
        if (cutSub == 0) {
            if (cutT >= 2.5f) { mm = MM.CHASE; cutSub = 1 }
        } else if (cutSub == 1) {
            if (d > 1.0f) { mx += dx / d * 3.8f * dt; mz += dz / d * 3.8f * dt }
            else { cutSub = 2; cutMark = cutT; gunLevel = 0f; Audio.play("thud"); flash = 1f }
        } else if (cutSub == 2) {
            val gt = cutT - cutMark
            py = min(0.6f, gt * 0.9f); pitch = 18f; camRoll = sin(time * 28f) * 2f
            if (gt > 1.0f && !cutShock) { cutShock = true; Audio.play("shock") }
            if (gt >= 2.6f) { cutSub = 3; cutMark = cutT; tdx = dx / d; tdz = dz / d; Audio.play("thud"); flash = 1f }
        } else {
            val gt = cutT - cutMark
            val n = collide(px + tdx * 7.5f * dt, pz + tdz * 7.5f * dt); px = n[0]; pz = n[1]
            py = max(0f, 0.6f * (1f - gt / 0.8f)); camRoll = 70f * min(1f, gt / 0.5f); pitch = -10f
            if (gt >= 0.9f) { cutStep = 2; cutT = 0f }
        }
    }

    private fun cutEyes() {
        eyes = min(1f, cutT / 3.5f)
        if (eyes >= 1f) {
            Audio.stopAll()
            scene = 1; px = 0.1f; pz = 1.2f; py = 6f; yaw = 180f; pitch = -15f
            camRoll = 75f; camLift = -1.2f; flash = 0f; fade = 0f
            mm = MM.GONE; canShoot = false; gunLevel = 0f; bloodLevel = 0; mBaseY = 0f
            wk1 = false; wk2 = false; chewOn = false
            cutStep = 3; cutT = 0f
        }
    }

    private fun cutWake() {
        eyes = max(0f, 1f - cutT / 2.5f)
        val k = max(0f, min(1f, (cutT - 1.5f) / 3.5f))
        val sm = k * k * (3f - 2f * k)
        camLift = -1.2f * (1f - sm); camRoll = 75f * (1f - sm); pitch = -15f * (1f - sm)
        if (!wk1 && cutT >= 1.0f) { wk1 = true; Audio.play("scream", 0.5f) }
        if (!wk2 && cutT >= 2.2f) { wk2 = true; Audio.play("scream", 0.7f) }
        if (!chewOn && cutT >= 3.4f) { chewOn = true; Audio.loop("chew", 0.8f) }
        bloodLevel = if (cutT >= 7f) 4 else if (cutT >= 6f) 3 else if (cutT >= 5f) 2 else if (cutT >= 4f) 1 else 0
        if (cutT >= 8f) {
            cut = false; phase = Phase.STAIRS; camLift = 0f; camRoll = 0f; eyes = 0f; pitch = 0f
            Audio.loop("drone", 0.5f)
        }
    }

    private fun groundY(x: Float, z: Float, cur: Float): Float {
        var best = cur; var bd = 99f
        for (f in 0..3) {
            val base = 3f * f
            val y = if (z < 1.5f) base
            else if (z <= 4.5f) { if (x < 0f) base + 1.5f * (z - 1.5f) / 3f else base + 1.5f + 1.5f * (4.5f - z) / 3f }
            else base + 1.5f
            val d = abs(y - cur)
            if (d < bd) { bd = d; best = y }
        }
        return best
    }

    // На другому поверсі: 4 секунди тиші, на 4-й секунді монстр з'являється, ~1 секунда на постріл.
    private fun updateStairs(dt: Float) {
        val gy = groundY(px, pz, py)
        if (stairTriggered && !stunDone && gy < 2.9f) { px = safeX; pz = safeZ } else { safeX = px; safeZ = pz }
        py += (groundY(px, pz, py) - py) * min(1f, dt * 12f)
        gunLevel += ((if (canShoot) 1f else 0f) - gunLevel) * min(1f, dt * 5f)
        if (!stairTriggered && py < 3.3f && pz < 1.6f) {
            stairTriggered = true; stairT = 0f; Audio.play("scream", 0.5f)
        }
        if (stairTriggered && !stairSpawned) {
            stairT += dt
            if (!st1 && stairT >= 1.4f) { st1 = true; Audio.play("thud", 0.5f) }
            if (!st2 && stairT >= 2.3f) { st2 = true; Audio.play("thud", 0.8f) }
            if (!st3 && stairT >= 3.0f) { st3 = true; Audio.play("scream", 0.8f); canShoot = true }
            if (stairT >= 3.0f) {
                val want = atan2(-0.8f - px, 4.5f - pz) * DEG
                var dy = want - yaw
                while (dy > 180f) dy -= 360f
                while (dy < -180f) dy += 360f
                yaw += dy * min(1f, dt * 4f); pitch += (6f - pitch) * min(1f, dt * 4f)
            }
            if (stairT >= 4.0f) startStairMonster()
        }
        if (mm == MM.STAIRRUN) moveStairMonster(dt)
        if (mm == MM.STUN) mYaw = atan2(px - mx, pz - mz) * DEG
        if (py < 5.5f && chewOn) { chewOn = false; Audio.stopLoop("chew") }
    }

    private fun startStairMonster() {
        stairSpawned = true; wpi = 0
        mx = stairPath[0][0]; mBaseY = stairPath[0][1]; mz = stairPath[0][2]; mm = MM.STAIRRUN
        Audio.play("scream", 1f); Audio.play("scare", 0.8f)
        canShoot = true; flash = 0.5f; say("Стріляй!")
    }

    private fun moveStairMonster(dt: Float) {
        if (wpi < stairPath.size - 1) {
            val a = stairPath[wpi + 1]
            val dx = a[0] - mx; val dy = a[1] - mBaseY; val dz = a[2] - mz
            val d = sqrt(dx * dx + dy * dy + dz * dz)
            val st = 3.6f * dt
            if (d <= st) { mx = a[0]; mBaseY = a[1]; mz = a[2]; wpi++ }
            else { mx += dx / d * st; mBaseY += dy / d * st; mz += dz / d * st }
            mYaw = atan2(dx, dz) * DEG
        }
        if (dist(px, pz, mx, mz) < 1.1f && abs(mBaseY - py) < 1.3f) die("Монстр дістав тебе")
    }

    private fun fireShot() {
        Audio.play("shot", 1f); flash = 1f
        if (mm == MM.STAIRRUN && dist(px, pz, mx, mz) < 16f && facing(mx, mz) > 0.15f) {
            mm = MM.STUN; stunDone = true; Audio.play("scream", 1f); say("Монстр зупинився! Тікай вниз!")
        }
    }

    // ---------------- двері під'їзду: синій монстр рятує нас ----------------
    private fun rescueAt(s0: Float): FloatArray {
        val n = rescuePath.size
        val s = max(0f, min(rescueCum[n - 1], s0))
        var i = 1
        while (i < n - 1 && rescueCum[i] < s) i++
        val a = rescuePath[i - 1]; val b = rescuePath[i]
        val seg = max(0.001f, rescueCum[i] - rescueCum[i - 1])
        val t = (s - rescueCum[i - 1]) / seg
        return floatArrayOf(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t, atan2(b[0] - a[0], b[2] - a[2]) * DEG)
    }

    private fun lookAtPoint(tx: Float, ty: Float, tz: Float, k: Float) {
        val wy = atan2(tx - px, tz - pz) * DEG
        var dy = wy - yaw
        while (dy > 180f) dy -= 360f
        while (dy < -180f) dy += 360f
        yaw += dy * k
        val hd = max(0.1f, sqrt((tx - px) * (tx - px) + (tz - pz) * (tz - pz)))
        val wp = atan2(ty - (py + 1.6f), hd) * DEG
        pitch += (wp - pitch) * k
    }

    private fun startRescue() {
        cut = true; phase = Phase.CUT; cutStep = 4; cutT = 0f; rescueSub = 0; rs = 0f
        canShoot = false; gunLevel = 0f; nDoorOpen = false; bVisible = false
        yaw = 180f; pitch = 0f; wk1 = false
        val a = rescueAt(0f)
        mx = a[0]; mBaseY = a[1]; mz = a[2]; mm = MM.STAIRRUN
        Audio.play("scream", 0.8f)
    }

    private fun cutRescue(dt: Float) {
        val l6 = rescueCum[6]; val le = rescueCum[rescuePath.size - 1]
        val k3 = min(1f, dt * 3f); val k4 = min(1f, dt * 4f)
        when (rescueSub) {
            0 -> {
                yaw = 180f
                if (cutT >= 1.3f) { rescueSub = 1; Audio.play("scream", 1f) }
            }
            1 -> {
                rs += 6.0f * dt
                val a = rescueAt(rs); mx = a[0]; mBaseY = a[1]; mz = a[2]; mYaw = a[3]; mm = MM.STAIRRUN
                lookAtPoint(mx, mBaseY + 1.3f, mz, k4)
                if (rs >= l6 - 3.2f) {
                    rescueSub = 2; rescueMark = cutT; bVisible = true; mm = MM.EARS
                    Audio.play("scare", 0.9f); Audio.play("scream", 1f)
                }
            }
            2 -> {
                rs -= 2.4f * dt
                val a = rescueAt(rs); mx = a[0]; mBaseY = a[1]; mz = a[2]; mYaw = a[3]
                val b = rescueAt(rs - 0.9f); bx = b[0]; bBaseY = b[1]; bz = b[2]; bYaw = a[3]; bPitch = 8f
                lookAtPoint(mx, mBaseY + 1.3f, mz, k4)
                if (!wk1 && cutT - rescueMark > 1.0f) { wk1 = true; Audio.play("scream", 0.8f) }
                if (cutT - rescueMark >= 2.3f) { rescueSub = 3; rescueMark = cutT; mm = MM.FALLEN; Audio.play("thud"); flash = 0.8f }
            }
            3 -> {
                bYaw = atan2(px - bx, pz - bz) * DEG; bPitch = 0f
                mYaw = rescueAt(rs)[3] + 180f
                lookAtPoint(bx, bBaseY + 1.5f, bz, k3)
                if (cutT - rescueMark >= 1.6f) { rescueSub = 4; rescueMark = cutT; rb = rs - 0.9f }
            }
            4 -> {
                rb += 4.5f * dt
                val b = rescueAt(rb); bx = b[0]; bBaseY = b[1]; bz = b[2]; bYaw = b[3]; bPitch = 12f
                lookAtPoint(bx, bBaseY + 1.3f, bz, k3)
                if (rb >= rs - 0.1f) rescueSub = 5
            }
            5 -> {
                rs += 3.0f * dt
                val a = rescueAt(rs); mx = a[0]; mBaseY = a[1]; mz = a[2]; mYaw = a[3] + 180f
                val b = rescueAt(rs + 0.9f); bx = b[0]; bBaseY = b[1]; bz = b[2]; bYaw = b[3]; bPitch = 12f
                lookAtPoint(bx, bBaseY + 1.3f, bz, k3)
                nDoorOpen = bz < 1.2f && mz > -0.9f
                if (rs > le - 0.2f || mz < -0.9f) {
                    rescueSub = 6; rescueMark = cutT; nDoorOpen = false; bVisible = false; mm = MM.GONE
                    Audio.play("thud", 0.7f)
                }
            }
            else -> {
                yaw += (180f - yaw) * k3; pitch += (0f - pitch) * k3
                if (cutT - rescueMark >= 1.2f) { cut = false; phase = Phase.DOORHIT; doorHits = 0; nDoorOpen = false }
            }
        }
    }

    private fun hitDoor() {
        doorHits++
        Audio.play("thud", 1f); flash = 0.35f; say("Бий! " + doorHits + "/4")
        if (doorHits >= 4) { Audio.play("break"); toStreetT = 1.6f; streetTele = false }
    }

    private fun updateToStreet(dt: Float) {
        toStreetT -= dt
        if (toStreetT > 0.8f) fade = (1.6f - toStreetT) / 0.8f
        else {
            if (!streetTele) {
                streetTele = true
                Audio.stopAll(); Audio.loop("drone", 0.5f)
                scene = 0; phase = Phase.STREET2; px = 0f; pz = -1.3f; py = 0f; yaw = 180f; pitch = 0f
                mm = MM.GONE; mBaseY = 0f; hasTaser = false; canTaser = false; burst = false; stunT = 0f; chaseVisible = true; jumpT = 0f
                bVisible = false; nDoorOpen = false; canShoot = false; gunLevel = 0f
                doorAng = 0f; doorTarget = 0f
            }
            fade = max(0f, toStreetT / 0.8f)
        }
        if (toStreetT <= 0f) { toStreetT = 0f; fade = 0f }
    }

    // ---------------- вулиця наліво: електрошокер ----------------
    private fun updateStreet2(dt: Float, sh: Boolean) {
        canTaser = hasTaser
        if (hasTaser && !burst && px < -16f) {
            burst = true; mx = 0f; mz = -0.9f; mBaseY = 0f; mm = MM.CHASE
            Audio.play("break"); Audio.play("scream", 1f); flash = 0.6f; say("Він вибив двері!")
        }
        if (sh && hasTaser) { if (burst && px < -27f) startJumpKick() else useTaser() }
        if (mm == MM.STUN) {
            stunT -= dt; mYaw = atan2(px - mx, pz - mz) * DEG
            if (stunT <= 0f) { mm = MM.CHASE; say("Монстр знову біжить!") }
        }
    }

    private fun useTaser() {
        Audio.play("shock", 1f); flash = 0.7f
        if (mm == MM.CHASE && dist(px, pz, mx, mz) < 14f && facing(mx, mz) > 0.2f) {
            mm = MM.STUN; stunT = 10f; say("Шокер! Монстр зупинився на 10 с. Тікай!")
        } else say("Шокер не влучив")
    }

    // ================= ЕТАП 2: стрибок, удар ногою, квартира, гонитва =================
    private fun startJumpKick() {
        cut = true; phase = Phase.CUT; cutStep = 5; cutT = 0f; cutShock = false
        jx0 = px; yaw = 270f; pitch = 8f
        mx = px + 9f; mz = pz; mBaseY = 0f; mm = MM.TURBO
        Audio.play("scream", 0.9f)
    }

    private fun cutJumpKick(dt: Float) {
        val t = cutT
        mYaw = 270f
        if (t < 0.8f) {
            val k = t / 0.8f
            px = jx0 - 2.4f * k; py = 1.25f * sin(PI * 0.5f * k)
            mx = jx0 + 9f - 10.2f * k; mBaseY = sin(PI * 0.5f * k)
        } else if (t < 2.0f) {
            val k2 = (t - 0.8f) / 1.2f
            if (!cutShock) { cutShock = true; flash = 1f; Audio.play("thud"); Audio.play("shock", 0.6f) }
            px += 5.0f * dt; py = max(0f, 1.25f * (1f - k2 * 1.6f)); camRoll = 75f * min(1f, k2 * 2f); pitch = -25f
            mx -= 2.5f * dt; mBaseY = max(0f, mBaseY - 2.0f * dt)
        } else {
            eyes = min(1f, (t - 2.0f) / 1.4f)
            if (eyes >= 1f) toApartment()
        }
    }

    private fun toApartment() {
        Audio.stopAll(); Audio.loop("drone", 0.5f)
        scene = 0; chaseVisible = false
        px = 0f; pz = 0.9f; py = 0f; yaw = 0f; pitch = -15f; camRoll = 75f; camLift = -1.2f; flash = 0f; fade = 0f
        mm = MM.GONE; bVisible = true; bx = 0f; bz = 3.4f; bBaseY = 0f; bYaw = 180f; bPitch = 0f
        doorAng = 0f; doorTarget = 0f; doorSpeed = 160f
        cutStep = 6; cutT = 0f; wk1 = false
    }

    private fun cutWakeBlue() {
        eyes = max(0f, 1f - cutT / 2.2f)
        val k = max(0f, min(1f, (cutT - 1.2f) / 3.0f)); val sm = k * k * (3f - 2f * k)
        camLift = -1.2f * (1f - sm); camRoll = 75f * (1f - sm); pitch = -15f * (1f - sm)
        bYaw = 180f + sin(cutT * 6f) * 14f; bPitch = sin(cutT * 5f) * 6f
        if (!wk1 && cutT >= 3.0f) { wk1 = true; bigText = "За мною!"; bigT = 2.4f; Audio.play("scare", 0.5f) }
        if (cutT >= 5.0f) { cutStep = 7; cutT = 0f }
    }

    private fun cutBlueDoor(dt: Float) {
        bYaw = 180f; bPitch = 10f
        bz -= 2.6f * dt
        if (bz <= 0.5f) { Audio.play("break"); doorSpeed = 600f; doorTarget = 100f; flash = 0.5f; cutStep = 8; cutT = 0f }
    }

    private fun cutBlueOut(dt: Float) {
        bz -= 6f * dt; bPitch = 12f
        if (bz < -2.5f) {
            cut = false; phase = Phase.CHASE2; chaseState = 0; chaseT = 0f; chaseVisible = true
            bx = 2f; bz = -3.2f; bYaw = 90f; bPitch = 12f
            mx = -8f; mz = -3f; mm = MM.EARS; mBaseY = 0f
            yaw = 180f; pitch = 0f; camLift = 0f; camRoll = 0f; eyes = 0f; jumpT = 0f; canJump = false
            say("Монстр зліва! Тікай ПРАВОРУЧ!")
        }
    }

    private fun fenceArc(x: Float): Float {
        for (f in ChaseData.fences) { val d = abs(x - f); if (d < 1.6f) return 1.1f * cos(d / 1.6f * PI * 0.5f) }
        return 0f
    }

    private fun updateChase2(dt: Float, sh: Boolean) {
        if (jumpT > 0f) { jumpT -= dt; py = if (jumpT > 0f) 1.5f * sin(PI * (1f - jumpT / 0.8f)) else 0f }
        bVisible = true
        if (chaseState == 0) {
            if (pz < -1.2f) { chaseState = 1; chaseT = 0f; say("ТІКАЙ ПРАВОРУЧ!"); Audio.loop("tense", 0.8f) }
        } else {
            chaseT += dt
            if (chaseState == 1 && chaseT >= 3f) { chaseState = 2; mm = MM.TURBO; Audio.play("scream", 1f) }
        }
        // синій біжить попереду
        if (bx < px + 9f && bx < ChaseData.LAB_DOOR_X) bx += 5.4f * dt
        var lz = -6f
        for (l in ChaseData.lanes) if (bx >= l[0] && bx <= l[1]) lz = l[2]
        bz += (lz - bz) * min(1f, dt * 4f)
        bYaw = 90f; bPitch = 12f; bBaseY = fenceArc(bx)
        // монстр трохи повільніший за гравця
        if (mm == MM.TURBO) {
            val dx = px - mx; val dz = pz - mz; val d = max(0.01f, sqrt(dx * dx + dz * dz))
            mx += dx / d * 4.8f * dt; mz += dz / d * 4.8f * dt
            mYaw = atan2(dx, dz) * DEG; mBaseY = fenceArc(mx)
            if (d < 1.0f && abs(py - mBaseY) < 1.0f) die("Монстр тебе дістав")
        }
        // стрибок через загородження
        var near = false
        for (f in ChaseData.fences) if (f > px && f - px < 3.5f) near = true
        canJump = near && jumpT <= 0f
        if (sh && canJump) { jumpT = 0.8f; Audio.play("step", 1f) }
        if (px > ChaseData.LAB_DOOR_X - 2f) startLab()
    }

    // ================= ЕТАП 3: лабораторія =================
    private fun labPos(s0: Float): FloatArray {
        val r = LabData.route; val n = r.size
        val s = max(0f, min(labCum[n - 1], s0))
        var i = 1
        while (i < n - 1 && labCum[i] < s) i++
        val a = r[i - 1]; val b = r[i]
        val seg = max(0.001f, labCum[i] - labCum[i - 1]); val t = (s - labCum[i - 1]) / seg
        return floatArrayOf(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, atan2(b[0] - a[0], b[1] - a[1]) * DEG)
    }

    private fun labProgress(x: Float, z: Float): Float {
        val r = LabData.route; var best = 0f; var bd = 1e9f
        for (i in 1 until r.size) {
            val a = r[i - 1]; val b = r[i]
            val dx = b[0] - a[0]; val dz = b[1] - a[1]; val l2 = dx * dx + dz * dz
            val t = max(0f, min(1f, ((x - a[0]) * dx + (z - a[1]) * dz) / max(l2, 0.0001f)))
            val cx = a[0] + dx * t; val cz = a[1] + dz * t
            val d = (x - cx) * (x - cx) + (z - cz) * (z - cz)
            if (d < bd) { bd = d; best = labCum[i - 1] + t * sqrt(l2) }
        }
        return best
    }

    private fun stopS(): Float = labCum[6] + (LabData.STOP_X - LabData.route[6][0])

    private fun startLab() {
        Audio.stopAll(); Audio.loop("drone", 0.6f)
        scene = 2; phase = Phase.LAB; labState = 0
        px = LabData.SPAWN_X; pz = LabData.SPAWN_Z; py = 0f; yaw = 180f; pitch = 0f
        ms = -24f; mm = MM.GONE; bs = 7f; bVisible = true
        hasSyringe = false; frozen = false; zapping = false; gibOn = false
        zapT = 0f; riseT = 0f; gibT = 0f
        canShoot = false; gunLevel = 0f; chaseVisible = false; jumpT = 0f; canJump = false
        fade = 0f; flash = 0.6f
        say("Біжи за синім!")
    }

    private fun updateLab(dt: Float, sh: Boolean) {
        val ps = labProgress(px, pz)
        val target = min(labCum[labCum.size - 1], ps + 8f)
        if (bs < target) bs += 5.3f * dt
        val bp = labPos(bs); bx = bp[0]; bz = bp[1]; bBaseY = 0f; bYaw = bp[2]; bPitch = 12f; bVisible = true
        zapping = labState == 2
        when (labState) {
            0 -> {
                ms += 4.8f * dt
                if (ms >= 0f) {
                    mm = MM.TURBO
                    val mp = labPos(ms); mx = mp[0]; mz = mp[1]; mBaseY = 0f; mYaw = mp[2]
                    if (ms >= stopS()) {
                        labState = 1; haltT = 3f; mm = MM.EARS
                        Audio.play("scream", 1f); say("Червона кнопка! Праворуч!")
                    } else if (dist(px, pz, mx, mz) < 1.0f) die("Монстр тебе дістав")
                }
            }
            1 -> {
                haltT -= dt
                if (haltT <= 0f) die("Не встиг натиснути кнопку")
            }
            2 -> {
                zapT += dt
                if (zapT >= 5f) { labState = 3; mm = MM.FALLEN; Audio.stopLoop("zap"); say("Монстр знепритомнів. Знайди синій шприц!") }
            }
            4 -> {
                if (sh && hasTaser) { if (dist(px, pz, mx, mz) < 3.2f) startRise() else say("Підійди ближче до монстра") }
            }
            5 -> {
                riseT += dt
                if (riseT >= 2.0f) {
                    labState = 6; gibT = 0f; spawnGibs(); mm = MM.GONE; flash = 1f
                    Audio.play("scare", 1f); Audio.play("splat", 1f); Audio.play("end", 1f)
                }
            }
            6 -> {
                gibT += dt; updateGibs(dt)
                if (gibT >= 3.0f) startMutant()
            }
        }
    }

    // ================= ЕТАП 4: монстр збирається в мутанта =================
    private fun startMutant() {
        cut = true; phase = Phase.CUT; cutStep = 9; cutT = 0f
        mutantOn = false; mutantScale = 0f; mutantSpikes = 0; wk1 = false; wk2 = false
        Audio.play("drone", 0.6f)
    }

    private fun cutMutant(dt: Float) {
        val t = cutT
        lookAtPoint(mx, 1.6f, mz, min(1f, dt * 2f))
        if (t < 2.8f) {
            val k = min(1f, dt * (1.2f + t))
            val sw = 0.4f * (1f - t / 2.8f)
            for (i in 0 until GIBN) {
                val o = i * 6
                val ang = t * 5f + i * 0.5f
                gib[o] += (mx + cos(ang) * sw - gib[o]) * k
                gib[o + 1] += (1.5f - gib[o + 1]) * k
                gib[o + 2] += (mz + sin(ang) * sw - gib[o + 2]) * k
            }
            if (!wk1 && t > 0.6f) { wk1 = true; Audio.play("shock", 0.6f) }
        } else {
            if (!mutantOn) { mutantOn = true; gibOn = false; flash = 0.8f; Audio.play("scare", 1f); Audio.play("end", 1f) }
            val k = max(0f, min(1f, (t - 2.8f) / 2.5f)); val sm = k * k * (3f - 2f * k)
            mutantScale = 0.15f + 0.85f * sm
            yaw += sin(time * 40f) * 0.25f
            val sp = if (t >= 4.6f) 3 else if (t >= 3.9f) 2 else if (t >= 3.2f) 1 else 0
            if (sp != mutantSpikes) { mutantSpikes = sp; Audio.play("splat", 0.8f); flash = 0.4f }
            if (!wk2 && t >= 4.6f) { wk2 = true; Audio.play("scream", 1f) }
            if (t >= 6.8f) startConfront()
        }
    }

    // ================= ЕТАП 5: мутант, тупик, бійка, квартира, діалог, двері =================
    private fun startDialogue(lines: List<Pair<Int, String>>, auto: Boolean) {
        dlgQ.clear(); dlgQ.addAll(lines); dlgAuto = auto; dlgActive = true; nextLine()
    }

    private fun nextLine() {
        if (dlgQ.isEmpty()) { dlgActive = false; dlgSpeaker = 0; dlgFull = ""; dlgDone = false; return }
        val l = dlgQ.removeAt(0)
        dlgSpeaker = l.first; dlgFull = l.second; dlgShown = 0f; dlgDone = false; dlgWait = 0f
    }

    private fun updateDialogue(dt: Float) {
        val np = nextPressed; nextPressed = false
        if (!dlgActive) return
        if (!dlgDone) {
            val before = dlgShown.toInt()
            dlgShown += 30f * dt
            if (np) dlgShown = dlgFull.length.toFloat()
            if (dlgShown.toInt() / 3 != before / 3) Audio.play("beep", 0.1f)
            if (dlgShown >= dlgFull.length) { dlgShown = dlgFull.length.toFloat(); dlgDone = true; dlgWait = 0f }
        } else {
            dlgWait += dt
            if (np || (dlgAuto && dlgWait > 1.3f)) nextLine()
        }
    }

    fun dialogueText(): String = dlgFull.substring(0, max(0, min(dlgFull.length, dlgShown.toInt())))

    private fun startConfront() {
        cutStep = 10; cutT = 0f; confSub = 0; cutMark = 0f; cutShock = false; wk1 = false; wk2 = false
        px = 36.0f; pz = 10.5f; py = 0f; yaw = 270f; pitch = 0f; camRoll = 0f; camLift = 0f; eyes = 0f
        mx = 31.5f; mz = 10.5f
        bx = 27.5f; bz = 10.5f; bBaseY = 0f; bYaw = 90f; bPitch = 0f; bVisible = true
        mutantOn = true; mutantScale = 1f; mutantSpikes = 3; gibOn = false
        hasTaser = true; dropOn = false; caveOn = false; zapping = false
        Audio.stopAll(); Audio.loop("drone", 0.5f)
    }

    private fun cutConfront(dt: Float) {
        val t = cutT
        when (confSub) {
            0 -> {
                px -= 2.0f * dt
                lookAtPoint(mx, 2.2f, mz, min(1f, dt * 3f))
                if (px <= mx + 2.4f) { confSub = 1; cutMark = t; Audio.play("shock", 1f); flash = 1f }
            }
            1 -> {
                lookAtPoint(mx, 2.2f, mz, min(1f, dt * 3f))
                if (t - cutMark > 0.7f) {
                    confSub = 2; hasTaser = false; dropOn = true; dropX = px - 0.9f; dropZ = pz + 0.35f
                    Audio.play("thud", 0.7f)
                    startDialogue(listOf(2 to "На мене це більше не діє.", 2 to "Тікай. Рахую до 3."), true)
                }
            }
            2 -> { if (!dlgActive) { confSub = 3; cutMark = t; bigText = "1"; bigT = 0.9f; Audio.play("beep", 0.4f) } }
            3 -> {
                if (bx > 23.0f) { bx -= 6.0f * dt; bYaw = 270f; bPitch = 14f } else bPitch = 0f
                val c3 = t - cutMark
                if (c3 > 1.0f && !wk1) { wk1 = true; bigText = "2"; bigT = 0.9f; Audio.play("beep", 0.4f) }
                if (c3 > 2.0f && !wk2) { wk2 = true; bigText = "3"; bigT = 0.9f; Audio.play("beep", 0.4f) }
                if (c3 >= 3.0f) { confSub = 4; cutMark = t; Audio.play("scream", 0.8f) }
            }
            4 -> {
                if (bx > 23.0f) { bx -= 6.0f * dt; bYaw = 270f; bPitch = 14f } else bPitch = 0f
                if (mx < 32.6f) mx += 2.4f * dt
                if (mx >= 32.6f) { confSub = 5; cutMark = t; jx0 = px; Audio.play("step", 1f) }
            }
            5 -> {
                val k = min(1f, (t - cutMark) / 0.9f)
                px = jx0 - (jx0 - 30.8f) * k; py = 3.4f * sin(PI * k)
                pitch = 25f - 50f * k
                if (k >= 0.5f && !cutShock) { cutShock = true; flash = 0.5f; Audio.play("thud", 0.5f) }
                if (k >= 1f) { confSub = 6; cutMark = t; py = 0f; pitch = 0f }
            }
            6 -> {
                if (px > 24.4f) px -= 5.0f * dt
                if (px <= 26.5f && !caveOn) { caveOn = true; Audio.play("break", 1f); flash = 0.8f }
                if (px <= 24.4f) { confSub = 7; cutMark = t }
            }
            7 -> {
                if (mx - px > 1.3f) mx -= 6.0f * dt
                else { confSub = 8; cutMark = t; Audio.play("scream", 1f); flash = 0.6f }
            }
            8 -> {
                val g8 = t - cutMark
                py = min(0.6f, g8 * 0.6f); pitch = 14f; camRoll = sin(time * 28f) * 2f
                if (g8 >= 1.6f) { confSub = 9; cutMark = t; Audio.play("thud", 1f); flash = 1f }
            }
            9 -> {
                val g9 = t - cutMark
                px = max(22.6f, px - 4f * dt); py = max(0f, 0.6f * (1f - g9 / 0.5f)); camRoll = 70f * min(1f, g9 / 0.4f); pitch = -20f
                if (g9 >= 0.8f) { confSub = 10; cutMark = t; lastHit = 0f; Audio.play("scream", 0.8f) }
            }
            else -> cutFight(dt)
        }
    }

    private fun cutFight(dt: Float) {
        val f = cutT - cutMark
        val tx = px + 1.7f + sin(time * 9f) * 0.25f
        mx += (tx - mx) * min(1f, dt * 2f)
        bx += (mx - 0.9f - bx) * min(1f, dt * 4f); bz = pz + sin(time * 13f) * 0.35f
        bYaw = 90f + sin(time * 12f) * 30f; bPitch = sin(time * 10f) * 16f
        if (f - lastHit > 0.55f) { lastHit = f; Audio.play(if (((f * 3f).toInt() % 2) == 0) "scream" else "thud", 0.7f) }
        eyes = if (f < 0.8f) f / 0.8f * 0.9f
        else if (f < 1.5f) 0.9f * (1f - (f - 0.8f) / 0.7f)
        else if (f < 2.3f) (f - 1.5f) / 0.8f * 0.9f
        else if (f < 3.0f) 0.9f * (1f - (f - 2.3f) / 0.7f)
        else min(1f, 0.0f + (f - 3.0f) / 2.0f)
        if (f >= 6.0f) toApartment2()
    }

    private fun toApartment2() {
        Audio.stopAll(); Audio.loop("drone", 0.5f)
        scene = 0; chaseVisible = false; mutantOn = false; caveOn = false; dropOn = false; gibOn = false
        px = 0f; pz = 2.6f; py = 0f; yaw = 0f; pitch = -15f; camRoll = 75f; camLift = -1.2f; flash = 0f; fade = 0f
        mm = MM.GONE
        bVisible = true; bx = 1.2f; bz = 3.6f; bBaseY = 0.18f; bYaw = 60f; bPitch = -90f
        hasTaser = true
        doorAng = 0f; doorTarget = 0f; doorSpeed = 160f
        cutStep = 11; cutT = 0f
    }

    private fun cutAptWake() {
        eyes = max(0f, 1f - cutT / 2.2f)
        val k = max(0f, min(1f, (cutT - 1.2f) / 3.0f)); val sm = k * k * (3f - 2f * k)
        camLift = -1.2f * (1f - sm); camRoll = 75f * (1f - sm); pitch = -15f * (1f - sm)
        if (cutT >= 5.0f) {
            cut = false; phase = Phase.APT5; apState = 0; camLift = 0f; camRoll = 0f; eyes = 0f; pitch = 0f
            say("Синій без свідомості. Вдар його шокером")
        }
    }

    private fun reviveBlue() {
        Audio.play("shock", 1f); flash = 0.8f
        cut = true; phase = Phase.CUT; cutStep = 12; cutT = 0f; cutSub = 0
    }

    private fun cutRevive(dt: Float) {
        val t = cutT
        when (cutSub) {
            0 -> {
                val k = min(1f, t / 1.4f)
                bPitch = -90f * (1f - k); bBaseY = 0.18f * (1f - k)
                lookAtPoint(bx, 1.0f, bz, min(1f, dt * 3f))
                if (t >= 1.8f) { cutSub = 1; cutMark = t }
            }
            1 -> {
                val dx = 0.1f - bx; val dz = 1.0f - bz; val d = max(0.01f, sqrt(dx * dx + dz * dz))
                if (d > 0.08f) { bx += dx / d * 0.9f * dt; bz += dz / d * 0.9f * dt }
                bYaw = atan2(dx, dz) * DEG + sin(time * 3f) * 8f; bPitch = sin(time * 3f) * 6f
                lookAtPoint(bx, 1.4f, bz, min(1f, dt * 2f))
                if (d <= 0.08f || t - cutMark > 6f) { cutSub = 2; cutMark = t }
            }
            2 -> {
                var dy = 0f - bYaw
                while (dy > 180f) dy -= 360f
                while (dy < -180f) dy += 360f
                bYaw += dy * min(1f, dt * 4f); bPitch *= 0.9f
                lookAtPoint(bx, 1.5f, bz, min(1f, dt * 2f))
                if (t - cutMark > 1.0f) {
                    cutSub = 3
                    startDialogue(listOf(
                        1 to "Він мене покалічив...",
                        1 to "Коли ти нарешті прокинувся, я хотів підійти до тебе. З останніх сил я дотягнувся.",
                        1 to "Він побіг до твого іншого сусіда. Він уже вбив увесь будинок.",
                        1 to "Поліція його розслідує.",
                        1 to "Наша задача: прикінчити його. Раз і назавжди."
                    ), false)
                }
            }
            else -> {
                if (!dlgActive) {
                    cut = false; phase = Phase.APT5; apState = 1; apT = 0f; apKnock = 0f; bYaw = 0f; bPitch = 0f
                    say("Щось б'є у двері...")
                }
            }
        }
    }

    private fun updateApt5(dt: Float) {
        apT += dt
        if (apState == 1) {
            doorAng = 4f * sin(time * 35f) * min(1f, apT / 2f)
            if (apT - apKnock > 1.1f) { apKnock = apT; Audio.play("knock", 1f) }
        }
    }

    private fun startHold() {
        cut = true; phase = Phase.CUT; cutStep = 14; cutT = 0f; cutSub = 0; cutMark = 0f
        Audio.play("thud", 0.6f)
    }

    private fun cutDoor(dt: Float) {
        val t = cutT
        if (t < 2.8f) {
            doorAng = 6f * sin(time * 40f) * (0.4f + t / 2.8f)
            camRoll = sin(time * 33f) * 1.5f; pitch = 0f
            pz = max(1.4f, pz - 0.5f * dt)
            lookAtPoint(0f, 1.3f, 0f, min(1f, dt * 3f))
            if (t - cutMark > 0.5f) { cutMark = t; Audio.play("knock", 1f) }
        } else if (cutSub == 0) {
            cutSub = 1; cutMark = t
            doorSpeed = 600f; doorTarget = 100f; Audio.play("break", 1f); flash = 1f
            bPitch = -90f; bBaseY = 0.2f; bx = 0.1f; bz = 0.9f
            mutantOn = true; mutantScale = 0.85f; mutantSpikes = 3; mx = 0f; mz = -1.2f; mm = MM.GONE
            Audio.play("scream", 1f)
        } else if (cutSub == 1) {
            if (pz - mz > 1.1f) mz += 7f * dt
            else { cutSub = 2; cutMark = t; Audio.play("scare", 1f) }
        } else {
            val g2 = t - cutMark
            py = min(0.6f, g2 * 0.7f); pitch = 16f; camRoll = sin(time * 28f) * 2f
            if (g2 > 0.8f) fade = min(1f, (g2 - 0.8f) / 1.0f)
            if (g2 >= 2.0f) { Audio.stopAll(); cut = false; mutantOn = false; endMsg = "Чекайте оновлення"; phase = Phase.ENDED; endT = 0f }
        }
    }

    private fun pressRed() {
        labState = 2; zapT = 0f; mm = MM.EARS
        Audio.play("shock", 1f); Audio.loop("zap", 0.8f); flash = 0.6f
        say("Котушки б'ють по монстру!")
    }

    private fun inject() {
        labState = 4; frozen = true
        Audio.play("splat", 0.7f); say("Монстр заморозився! Вдар його шокером")
    }

    private fun startRise() {
        labState = 5; riseT = 0f; frozen = false; mm = MM.EARS
        Audio.play("shock", 1f); Audio.play("scream", 1f); flash = 0.8f
    }

    private fun spawnGibs() {
        for (i in 0 until GIBN) {
            val o = i * 6
            gib[o] = mx + (rnd.nextFloat() - 0.5f) * 0.5f; gib[o + 1] = 0.3f + rnd.nextFloat() * 1.9f; gib[o + 2] = mz + (rnd.nextFloat() - 0.5f) * 0.5f
            val a = rnd.nextFloat() * 6.2832f; val sp = 2f + rnd.nextFloat() * 4f
            gib[o + 3] = cos(a) * sp; gib[o + 4] = 2f + rnd.nextFloat() * 4f; gib[o + 5] = sin(a) * sp
        }
        gibOn = true
    }

    private fun updateGibs(dt: Float) {
        for (i in 0 until GIBN) {
            val o = i * 6
            gib[o + 4] -= 9.8f * dt
            gib[o] += gib[o + 3] * dt; gib[o + 1] += gib[o + 4] * dt; gib[o + 2] += gib[o + 5] * dt
            if (gib[o + 1] < 0.12f) { gib[o + 1] = 0.12f; gib[o + 4] = -gib[o + 4] * 0.3f; gib[o + 3] *= 0.7f; gib[o + 5] *= 0.7f }
        }
    }

    private fun finishStairs() {
        Audio.stopAll()
        canShoot = false; gunLevel = 0f
        endMsg = "Чекайте оновлення"
        phase = Phase.ENDED; endT = 0f
    }

    private fun updateMonsterOnly(dt: Float) {
        if (gunT > 0f) return
        if (!monsterVisible && mm != MM.GONE) return
        val d = dist(px, pz, mx, mz)
        val tg = pathTarget()
        val tx = tg[0] - mx; val tz = tg[1] - mz
        val l = max(0.01f, sqrt(tx * tx + tz * tz))
        when (mm) {
            MM.WATCH -> {
                mYaw = atan2(tx, tz) * DEG
                if (!isSeen() && !dead) {
                    mx += tx / l * Tweak.watchSpeed * dt; mz += tz / l * Tweak.watchSpeed * dt
                }
                if (d < 1.0f && grabT <= 0f && !dead) startGrab()
            }
            MM.RUSH -> {
                mYaw = atan2(tx, tz) * DEG
                mx += tx / l * Tweak.rushSpeed * dt; mz += tz / l * Tweak.rushSpeed * dt
                if (d < 1.0f) die("Монстр тебе дістав")
            }
            MM.CHASE -> {
                mYaw = atan2(tx, tz) * DEG
                val cs = if (phase == Phase.STREET2) 2.3f else Tweak.chaseSpeed
                mx += tx / l * cs * dt; mz += tz / l * cs * dt
                if (d < 0.95f) die("Монстр тебе спіймав")
            }
            MM.EARS, MM.KNEEL -> { mYaw = atan2(tx, tz) * DEG }
            MM.HIT -> { mYaw = atan2(tx, tz) * DEG }
            else -> {}
        }
    }

    private fun updatePhone(k: Char) {
        if (k == ' ') return
        if (callState != 0) return
        if (k == 'B') { if (phoneNum.isNotEmpty()) phoneNum = phoneNum.dropLast(1); return }
        if (k == 'C') {
            if (phoneNum == "911") { callMode = 911; callState = 1; callT = 0f; etaT = 0f; callLine = 0; phoneLines.clear(); Audio.play("ring") }
            else { say("Такого номера немає"); phoneNum = "" }
            return
        }
        if (phoneNum.length < 6) { phoneNum += k; Audio.play("beep", 0.6f) }
    }

    private fun updateCall(dt: Float) {
        etaT += dt
        val callScript = script911
        val breakAt = 14f
        if (callState == 1) {
            callT += dt
            while (callLine < callScript.size && callT >= callScript[callLine].first) { phoneLines.add(callScript[callLine].second); callLine++ }
            if (callT >= 9.6f) { callState = 2; phoneOpen = false; say("Ти нічого не зрозумів і поклав слухавку") }
        }
        if (!broke && etaT >= breakAt) {
            broke = true; Audio.play("break"); Audio.play("scare", 0.6f)
            doorSpeed = 600f; doorTarget = 100f
            mx = 0f; mz = 0.8f; mm = MM.CHASE; flash = 0.5f
        } else if (!broke && etaT >= breakAt - 4f && etaT < breakAt - 3.9f) Audio.play("knock")
    }

    private fun doInteract() {
        when (cType) {
            1 -> { if (transT <= 0f) { transT = 1.4f; teleported = false; Audio.play("thud", 0.6f) } }
            2 -> { fridgeOpen = true; Audio.play("thud", 0.5f); say("У холодильнику лежать кавуни") }
            3 -> { holding = true; melons--; say("Кавун у руках. Затисни кнопку кидка") }
            4 -> { val i = cIdx; cabOpen[i] = !cabOpen[i]; if (cabOpen[i]) say(CAB_TEXT[i]) }
            5 -> { hasKey = true; keyVisible = false; say("Ключ! Швидше до дверей!") }
            7 -> startRescue()
            8 -> hitDoor()
            9 -> { hasTaser = true; canTaser = true; Audio.play("shock"); say("Електрошокер! Кнопка ШОКЕР зупиняє монстра на 10 с") }
            10 -> pressRed()
            11 -> { hasSyringe = true; Audio.play("thud", 0.5f); say("Синій шприц! Вколи монстра") }
            12 -> inject()
            13 -> reviveBlue()
            14 -> startHold()
            6 -> {
                if (!hasKey) say("Двері замкнено")
                else {
                    doorSpeed = 160f; doorTarget = 100f; phase = Phase.OUTSIDE; keyTimer = -1f
                    Audio.stopLoop("drone"); Audio.loop("tense", 0.7f); screamT = 2f; Audio.play("scream", 0.6f)
                    if (mm == MM.RUSH) mm = MM.HIT
                }
            }
        }
    }
}
