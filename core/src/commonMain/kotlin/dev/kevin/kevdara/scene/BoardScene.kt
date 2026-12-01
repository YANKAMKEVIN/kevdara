package dev.kevin.kevdara.scene

import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.MoveEvent

/** Durées des animations, en millisecondes. Tout à zéro en mode rapide (parcours automatisés). */
data class Timing(
    val placeMs: Long = 280,
    val slideMs: Long = 190,
    val linePauseMs: Long = 260,
    val lineMs: Long = 720,
    val captureMs: Long = 360,
    val shakeMs: Long = 300,
    /** Temps de réflexion visible d'un adversaire avant de jouer. */
    val thinkMs: Long = 420,
) {
    companion object {
        val INSTANT = Timing(0, 0, 0, 0, 0, 0, 0)
    }
}

enum class CueKind { PLACE, SLIDE, LINE, CAPTURE, PHASE }

/** Un son à jouer à l'instant [at]. */
data class Cue(
    val at: Long,
    val kind: CueKind,
)

/**
 * Où en est le pion d'une case à un instant donné : il arrive de [fromCell] (glissade) ou de la
 * réserve (pose, [fromHand]), [travel] va de 0 (au départ) à 1 (arrivé), [shake] de 0 à 1 pendant
 * qu'il tremble (coup refusé), sinon -1.
 */
data class PiecePose(
    val fromCell: Int,
    val fromHand: Boolean,
    val travel: Float,
    val shake: Float,
)

/** Un pion pris, qui rétrécit sur sa case puis s'envole vers la réserve de celui qui l'a pris. */
data class Ghost(
    val cell: Int,
    /** Propriétaire du pion pris. */
    val player: Int,
    /** Rang du pion dans la réserve des prises (0 pour la première). */
    val slot: Int,
    val progress: Float,
)

/** L'alignement qui brille, et son éclat (0..1, monte puis retombe). */
data class Glow(
    val cells: List<Int>,
    val player: Int,
    val intensity: Float,
)

/**
 * La scène animée du plateau, en Kotlin pur : elle transforme les événements des règles en une
 * chronologie (pose, glissade, ligne qui brille, pion pris qui s'envole) que l'écran lit à chaque
 * image. Le plateau ne redessine que tant que [animating] est vrai.
 */
class BoardScene(
    private val timing: Timing = Timing(),
) {
    private val arriveAt = LongArray(Board.CELLS) { NEVER }
    private val arriveFrom = IntArray(Board.CELLS) { NONE }
    private val arriveDuration = LongArray(Board.CELLS)
    private val shakeAt = LongArray(Board.CELLS) { NEVER }
    private val ghosts = ArrayList<Pair<Long, Ghost>>()
    private var glow: Glow? = null
    private var glowAt = NEVER

    /** Instant où toutes les animations lancées seront finies. */
    var settleAt: Long = PAST
        private set

    /** Fin du dernier geste (glissade, prise) : l'adversaire attend jusque-là pour répondre. */
    var busyUntil: Long = PAST
        private set

    /** Efface tout (nouvelle partie, retour en arrière, reprise). */
    fun reset() {
        arriveAt.fill(NEVER)
        arriveFrom.fill(NONE)
        shakeAt.fill(NEVER)
        ghosts.clear()
        glow = null
        glowAt = NEVER
        settleAt = PAST
        busyUntil = PAST
    }

    /**
     * Programme les animations d'un coup joué à l'instant [now] ; [taken] donne, pour chaque camp, le
     * nombre de pions déjà pris avant ce coup. Renvoie les sons à jouer, dans l'ordre.
     */
    fun apply(
        events: List<MoveEvent>,
        now: Long,
        taken: List<Int>,
    ): List<Cue> {
        ghosts.removeAll { (at, _) -> at + timing.captureMs < now }
        val cues = ArrayList<Cue>()
        var t = now
        for (event in events) {
            when (event) {
                is MoveEvent.Placed -> {
                    arrive(event.cell, HAND, now, timing.placeMs)
                    t = now + timing.placeMs
                    cues += Cue(t, CueKind.PLACE)
                }
                is MoveEvent.Moved -> {
                    arrive(event.to, event.from, now, timing.slideMs)
                    t = now + timing.slideMs
                    cues += Cue(now, CueKind.SLIDE)
                }
                is MoveEvent.Line -> {
                    glow = Glow(event.cells, event.player, 0f)
                    glowAt = t
                    settle(t + timing.lineMs)
                    cues += Cue(t, CueKind.LINE)
                    t += timing.linePauseMs
                }
                is MoveEvent.Captured -> {
                    val captor = 1 - event.player
                    ghosts += t to Ghost(event.cell, event.player, taken.getOrElse(captor) { 0 }, 0f)
                    t += timing.captureMs
                    settle(t)
                    cues += Cue(t - timing.captureMs, CueKind.CAPTURE)
                }
                MoveEvent.MovementBegins -> cues += Cue(t, CueKind.PHASE)
                is MoveEvent.Forfeited -> Unit
            }
        }
        busyUntil = maxOf(busyUntil, t)
        return cues
    }

    /** Glissade seule (le coup attend la prise que le joueur va choisir). */
    fun slide(
        from: Int,
        to: Int,
        now: Long,
    ) {
        arrive(to, from, now, timing.slideMs)
    }

    /** Le pion de [cell] tremble : coup refusé. */
    fun shake(
        cell: Int,
        now: Long,
    ) {
        if (cell !in 0 until Board.CELLS) return
        shakeAt[cell] = now
        settle(now + timing.shakeMs)
    }

    fun animating(now: Long): Boolean = now < settleAt

    /** La pose du pion de [cell] à l'instant [now]. */
    fun pose(
        cell: Int,
        now: Long,
    ): PiecePose {
        val at = arriveAt[cell]
        val travel = if (at == NEVER) 1f else ratio(now, at, arriveDuration[cell])
        val shake = if (shakeAt[cell] != NEVER && now < shakeAt[cell] + timing.shakeMs) ratio(now, shakeAt[cell], timing.shakeMs) else -1f
        val from = arriveFrom[cell]
        return PiecePose(if (from >= 0) from else cell, from == HAND && travel < 1f, travel, shake)
    }

    /** Les pions pris encore visibles à l'instant [now]. */
    fun ghosts(now: Long): List<Ghost> =
        ghosts.mapNotNull { (at, g) ->
            if (now < at) {
                g.copy(progress = 0f)
            } else if (now < at + timing.captureMs) {
                g.copy(progress = ratio(now, at, timing.captureMs))
            } else {
                null
            }
        }

    /** L'alignement qui brille à l'instant [now], ou `null`. */
    fun glow(now: Long): Glow? {
        val g = glow ?: return null
        if (now < glowAt || now >= glowAt + timing.lineMs) return null
        val r = ratio(now, glowAt, timing.lineMs)
        val intensity = if (r < RISE) r / RISE else 1f - (r - RISE) / (1f - RISE)
        return g.copy(intensity = intensity.coerceIn(0f, 1f))
    }

    private fun arrive(
        cell: Int,
        from: Int,
        now: Long,
        duration: Long,
    ) {
        arriveAt[cell] = now
        arriveFrom[cell] = from
        arriveDuration[cell] = duration
        settle(now + duration)
        busyUntil = maxOf(busyUntil, now + duration)
    }

    private fun settle(at: Long) {
        if (at > settleAt) settleAt = at
    }

    private fun ratio(
        now: Long,
        start: Long,
        duration: Long,
    ): Float = if (duration <= 0) 1f else ((now - start).toFloat() / duration).coerceIn(0f, 1f)

    private companion object {
        const val NEVER = Long.MAX_VALUE
        const val PAST = Long.MIN_VALUE / 4
        const val NONE = -2
        const val HAND = -1
        const val RISE = 0.25f
    }
}
