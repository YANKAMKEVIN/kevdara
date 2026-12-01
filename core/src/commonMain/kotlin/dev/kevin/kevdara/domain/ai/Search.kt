package dev.kevin.kevdara.domain.ai

import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Position
import dev.kevin.kevdara.domain.rules.Rules

/** Le meilleur coup trouvé, sa note (pour le joueur au trait) et la profondeur entièrement explorée. */
data class Found(
    val move: Move,
    val score: Int,
    val depth: Int,
    val nodes: Long,
)

/**
 * Recherche alpha-bêta (negamax) par approfondissement itératif. Elle s'arrête à [maxDepth], après
 * [budget] positions visitées (limite déterministe : même position, même coup) ou quand [timeUp]
 * répond vrai (limite de temps, filet de sécurité sur un téléphone lent). On garde alors le coup de
 * la dernière profondeur entièrement explorée.
 */
class Search(
    private val maxDepth: Int,
    private val budget: Long = Long.MAX_VALUE,
    private val timeUp: () -> Boolean = { false },
) {
    private var nodes = 0L
    private var stopped = false
    private val buffers = Array(maxDepth + QUIESCE + 1) { IntArray(Rules.MAX_MOVES) }

    /** Le meilleur coup pour le joueur au trait, ou `null` s'il n'en a aucun. */
    fun best(p: Position): Found? {
        val root = buffers[0]
        val count = Rules.fill(p, root)
        if (count == 0) return null
        var best = Found(Move(root[0]), 0, 0, 0)
        if (count == 1) return best
        // Prises d'abord : à note égale, on prend tout de suite plutôt que de remettre à plus tard.
        orderCapturesFirst(root, count)
        val order = IntArray(count) { root[it] }
        val rootScores = IntArray(count)
        for (depth in 1..maxDepth) {
            var alpha = -INF
            var bestIndex = 0
            for (i in 0 until count) {
                // Une prise tout de suite vaut un peu plus qu'une prise remise à plus tard (horizon) :
                // on la cherche avec une fenêtre décalée d'autant.
                val bonus = if (Move(order[i]).captures) CAPTURE_NOW else 0
                val score = bonus - negamax(Rules.play(p, Move(order[i])), depth - 1, -INF, -(alpha - bonus), 1)
                if (stopped) break
                rootScores[i] = score
                if (score > alpha) {
                    alpha = score
                    bestIndex = i
                }
            }
            if (stopped) break
            best = Found(Move(order[bestIndex]), alpha, depth, nodes)
            if (alpha >= WIN - MAX_PLY) break
            sortByScore(order, rootScores, count)
        }
        return best.copy(nodes = nodes)
    }

    /** Note d'une position pour le joueur au trait, à [depth] demi-coups. */
    fun score(
        p: Position,
        depth: Int,
    ): Int = negamax(p, depth.coerceAtMost(maxDepth), -INF, INF, 0)

    private fun negamax(
        p: Position,
        depth: Int,
        alphaIn: Int,
        beta: Int,
        ply: Int,
    ): Int {
        nodes++
        if (nodes > budget || (nodes and CHECK_MASK) == 0L && timeUp()) stopped = true
        if (stopped) return 0
        terminal(p, ply)?.let { return it }
        if (depth == 0) return quiesce(p, alphaIn, beta, ply, QUIESCE)
        val buf = buffers[ply]
        val count = Rules.fill(p, buf)
        orderCapturesFirst(buf, count)
        var alpha = alphaIn
        for (i in 0 until count) {
            val score = -negamax(Rules.play(p, Move(buf[i])), depth - 1, -beta, -alpha, ply + 1)
            if (stopped) return 0
            if (score > alpha) {
                alpha = score
                if (alpha >= beta) break
            }
        }
        return alpha
    }

    /** Au bout de la profondeur, on laisse se finir les prises en cours avant d'estimer la position. */
    private fun quiesce(
        p: Position,
        alphaIn: Int,
        beta: Int,
        ply: Int,
        left: Int,
    ): Int {
        val stand = Evaluator.evaluate(p)
        if (left == 0 || p.placing || ply >= buffers.size) return stand
        var alpha = maxOf(alphaIn, stand)
        if (alpha >= beta) return alpha
        val buf = buffers[ply]
        val count = Rules.fill(p, buf)
        for (i in 0 until count) {
            val m = Move(buf[i])
            if (!m.captures) continue
            nodes++
            val child = Rules.play(p, m)
            val score = terminal(child, ply + 1)?.let { -it } ?: -quiesce(child, -beta, -alpha, ply + 1, left - 1)
            if (score > alpha) {
                alpha = score
                if (alpha >= beta) break
            }
        }
        return alpha
    }

    private fun terminal(
        p: Position,
        ply: Int,
    ): Int? {
        val me = p.turn
        return when {
            p.count(me) < Board.MIN_PIECES -> -WIN + ply
            p.count(1 - me) < Board.MIN_PIECES -> WIN - ply
            !Rules.hasMove(p) -> -WIN + ply
            p.quiet >= Board.QUIET_LIMIT -> 0
            else -> null
        }
    }

    private fun orderCapturesFirst(
        buf: IntArray,
        count: Int,
    ) {
        var front = 0
        for (i in 0 until count) {
            if (Move(buf[i]).captures) {
                val t = buf[front]
                buf[front] = buf[i]
                buf[i] = t
                front++
            }
        }
    }

    private fun sortByScore(
        order: IntArray,
        values: IntArray,
        count: Int,
    ) {
        val idx = (0 until count).sortedByDescending { values[it] }
        val moves = idx.map { order[it] }
        val sorted = idx.map { values[it] }
        for (i in 0 until count) {
            order[i] = moves[i]
            values[i] = sorted[i]
        }
    }

    companion object {
        const val WIN = 100_000
        const val INF = 1_000_000
        private const val MAX_PLY = 64
        private const val CHECK_MASK = 1023L
        private const val QUIESCE = 2
        private const val CAPTURE_NOW = 25
    }
}
