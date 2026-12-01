package dev.kevin.kevdara.game

import dev.kevin.kevdara.domain.campaign.Tutorial
import dev.kevin.kevdara.domain.rules.Rules
import dev.kevin.kevdara.domain.session.Session
import dev.kevin.kevdara.domain.solver.Solver

/**
 * La main fantôme des leçons : elle montre le geste du script s'il est encore possible, sinon le
 * coup qui gagne (d'après le solveur), et pendant le choix d'une prise, le pion à prendre.
 */
object Tutor {
    fun pointer(
        tutorial: Tutorial?,
        session: Session,
        pending: Pending?,
    ): Pointer? {
        val goal = tutorial?.goal
        val left = session.movesLeft
        if (goal == null || left == null || tutorial.position == null || !session.isHumanTurn) return null
        val p = session.position
        val winning = Solver.of(goal).winningMoves(p, left)
        if (pending != null) {
            val prey = winning.firstOrNull { it.from == pending.from && it.to == pending.to }?.capture
            return (prey ?: pending.prey.firstOrNull())?.let { Pointer.Tap(it) }
        }
        val legal = Rules.moves(p).map { it.withoutCapture() }
        val scripted = tutorial.script.getOrNull(session.attackerMoves)?.takeIf { it.withoutCapture() in legal }
        return (scripted ?: winning.firstOrNull())?.let { if (it.isPlacement) Pointer.Tap(it.to) else Pointer.Slide(it.from, it.to) }
    }
}
