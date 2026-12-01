package dev.kevin.kevdara.presentation.feedback

import dev.kevin.kevdara.domain.model.GameSettings
import dev.kevin.kevdara.game.BoardFeedback
import dev.kevin.kevdara.scene.CueKind
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer

/** Noms des sons de la banque (synthétisés par `outils/sons.py`). */
object Sounds {
    const val MUSIC = "musique"
    const val PLACE = "pose"
    const val SLIDE = "glisse"
    const val LINE = "ligne"
    const val CAPTURE = "prise"
    const val PHASE = "deplacement"
    const val SELECT = "choix"
    const val REFUSED = "refus"
    const val HINT = "indice"
    const val UI = "interface"
    const val VICTORY = "victoire"
    const val DEFEAT = "echec"
    const val CHEST = "coffre"

    fun star(i: Int) = "etoile_$i"

    /** Le son de chaque temps fort du plateau. */
    fun of(kind: CueKind): String =
        when (kind) {
            CueKind.PLACE -> PLACE
            CueKind.SLIDE -> SLIDE
            CueKind.LINE -> LINE
            CueKind.CAPTURE -> CAPTURE
            CueKind.PHASE -> PHASE
        }

    val ALL: List<String> =
        listOf(MUSIC, PLACE, SLIDE, LINE, CAPTURE, PHASE, SELECT, REFUSED, HINT, UI, VICTORY, DEFEAT, CHEST) +
            (0..2).map(::star)
}

/** Sons et vibrations du jeu, selon les réglages du joueur. */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val settings: () -> GameSettings,
) : BoardFeedback {
    private val sfx: Float get() = settings().sfx.toFloat()
    private val hapticsOn: Boolean get() = settings().haptics

    override fun cue(kind: CueKind) {
        sounds.play(Sounds.of(kind), sfx)
        if (!hapticsOn) return
        when (kind) {
            CueKind.PLACE, CueKind.SLIDE -> haptics.tick()
            CueKind.CAPTURE -> haptics.thud(CAPTURE_THUD)
            CueKind.LINE, CueKind.PHASE -> haptics.click()
        }
    }

    override fun refused() {
        sounds.play(Sounds.REFUSED, sfx)
        if (hapticsOn) haptics.thud(REFUSED_THUD)
    }

    override fun hint() {
        sounds.play(Sounds.HINT, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun select() {
        sounds.play(Sounds.SELECT, sfx * SELECT_VOLUME)
        if (hapticsOn) haptics.tick()
    }

    override fun win() {
        sounds.play(Sounds.VICTORY, sfx)
        if (hapticsOn) haptics.success()
    }

    override fun lose() {
        sounds.play(Sounds.DEFEAT, sfx)
        if (hapticsOn) haptics.failure()
    }

    fun ui() {
        sounds.play(Sounds.UI, sfx)
        if (hapticsOn) haptics.tick()
    }

    fun star(i: Int) {
        sounds.play(Sounds.star(i.coerceIn(0, 2)), sfx)
        if (hapticsOn) haptics.click()
    }

    fun chest() {
        sounds.play(Sounds.CHEST, sfx)
        if (hapticsOn) haptics.success()
    }

    /** Musique d'ambiance (coupée si le volume est nul). */
    fun music() {
        val v = settings().music.toFloat()
        if (v <= 0f) sounds.stopLoop() else sounds.loop(Sounds.MUSIC, v)
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)

    private companion object {
        const val CAPTURE_THUD = 0.6f
        const val REFUSED_THUD = 0.8f
        const val SELECT_VOLUME = 0.6f
    }
}
