package dev.kevin.kevdara.outils

import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.domain.campaign.Tutorials
import dev.kevin.kevdara.domain.solver.PuzzleGenerator
import kotlin.test.Test

/**
 * Outil de conception : choisit la graine de chaque problème de la campagne (la première, à partir
 * de `défi × 1000`, qui donne un bon problème : solution unique, en exactement le nombre de coups
 * annoncé). À lancer avec `KEV_GRAINES=1`, puis recopier la table dans `Campaign.SEEDS`.
 */
class ChoisirGraines {
    @Test
    fun `choisit les graines des problèmes`() {
        if (System.getenv("KEV_GRAINES") == null) return
        val seeds =
            (1..Campaign.LEVELS).map { number ->
                if (Campaign.isMatch(number) || Tutorials.BY_NUMBER[number]?.position != null) {
                    0L
                } else {
                    val spec = Campaign.spec(number)
                    val from = number * SPAN
                    (from until from + SPAN).first { PuzzleGenerator.fits(PuzzleGenerator.draw(spec, it), spec.goal) }
                }
            }
        println("GRAINES " + seeds.joinToString(", "))
    }

    private companion object {
        const val SPAN = 1_000L
    }
}
