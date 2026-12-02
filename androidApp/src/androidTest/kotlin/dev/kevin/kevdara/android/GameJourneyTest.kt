package dev.kevin.kevdara.android

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevdara.domain.ai.Search
import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.MatchConfig
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Progress
import dev.kevin.kevdara.domain.repository.ProgressRepository
import dev.kevin.kevdara.domain.session.SavedRun
import dev.kevin.kevdara.domain.session.Session
import dev.kevin.kevdara.domain.solver.Solver
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.ui.AndroidStore
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import java.io.File

/**
 * Parcours complet sur un vrai Android : accueil, premier défi gagné d'un glissé, défis suivants joués
 * au mieux (chaque coup choisi sur la partie relue depuis la sauvegarde), coup refusé, échec puis
 * partie rejouée, retour système (pause), reprise après fermeture, carnet et réglages. Mesure le temps
 * jusqu'au premier geste et prend une capture à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private var launchedAt = 0L

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevdara", 0)
            .edit()
            .clear()
            .commit()
        // Le parcours ne dépend pas de la langue (repères de test), mais les captures restent en français.
        LanguagePreference(AndroidStore(context, "kevdara")).select(AppLanguage.FRENCH)
        launchedAt = SystemClock.elapsedRealtime()
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true))
    }

    @After
    fun close() = scenario.close()

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.enabled(tag: String) = onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(tag: String) {
        try {
            waitUntil(TIMEOUT) { exists(tag) }
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Throwable,
        ) {
            val shown = SCREENS.filter { exists(it) }.joinToString().ifEmpty { "rien de connu" }
            throw AssertionError("« $tag » toujours absent ; à l'écran : $shown", e)
        }
    }

    private fun ComposeTestRule.waitGone(tag: String) = waitUntil(TIMEOUT) { !exists(tag) }

    private fun ComposeTestRule.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    private val progress: Progress
        get() =
            GlobalContext
                .get()
                .get<ProgressRepository>()
                .progress.value

    private fun ComposeTestRule.over() = exists("victoire") || exists("echec")

    /** Le bon coup : la solution d'un problème, sinon une recherche qui voit six demi-coups. */
    private fun best(s: Session): Move {
        val goal = s.config.goal
        val left = s.movesLeft
        if (goal != null && left != null) {
            Solver
                .of(goal)
                .winningMoves(s.position, left)
                .firstOrNull()
                ?.let { return it }
        }
        return checkNotNull(Search(SEARCH_DEPTH, SEARCH_BUDGET).best(s.position)).move
    }

    /** Fait un coup à l'écran : toucher le trou (pose), ou le pion puis le trou, puis le pion à prendre s'il le faut. */
    private fun perform(move: Move) {
        if (move.isPlacement) {
            rule.tap("trou-${move.to}")
            return
        }
        val before = progress.run?.moves?.size ?: 0
        rule.tap("trou-${move.from}")
        rule.tap("trou-${move.to}")
        if (move.captures && !rule.over() && (progress.run?.moves?.size ?: 0) == before) rule.tap("trou-${move.capture}")
    }

    /** Joue le défi [config] au mieux, relu à chaque coup depuis la sauvegarde, jusqu'à la fin ou [limit] coups. */
    private fun play(
        config: MatchConfig,
        limit: Int = Int.MAX_VALUE,
    ) {
        var moves = 0
        while (moves < limit) {
            rule.waitUntil(TIMEOUT) { rule.over() || rule.enabled("indice") }
            if (rule.over()) break
            perform(best(Session(config, progress.run ?: SavedRun())))
            moves++
        }
    }

    /** Un glissé du doigt d'un trou à l'autre, sur le plateau. */
    private fun drag(
        from: Int,
        to: Int,
    ) {
        val board =
            rule
                .onNodeWithTag("plateau")
                .fetchSemanticsNode()
                .boundsInRoot.topLeft
        val start =
            rule
                .onNodeWithTag("trou-$from")
                .fetchSemanticsNode()
                .boundsInRoot.center - board
        val end =
            rule
                .onNodeWithTag("trou-$to")
                .fetchSemanticsNode()
                .boundsInRoot.center - board
        rule.onNodeWithTag("plateau").performTouchInput { swipe(Offset(start.x, start.y), Offset(end.x, end.y), SWIPE_MS) }
        rule.waitForIdle()
    }

    private fun win(number: Int) {
        play(Campaign.challenge(number).config)
        rule.waitTag("victoire")
        rule.tap("suivant")
        rule.waitGone("victoire")
    }

    @Test
    fun deLAccueilAuCinquiemeDefi() {
        // Premier geste : accueil, un bouton, le plateau. Moins de dix secondes, deux écrans.
        rule.waitTag("ecran-accueil")
        capture("01-accueil")
        rule.tap("jouer")
        val first = checkNotNull(Campaign.challenge(1).tutorial).script.single()
        rule.waitTag("trou-${first.from}")
        val firstGesture = SystemClock.elapsedRealtime() - launchedAt
        assertTrue("Premier geste possible après $firstGesture ms", firstGesture < FIRST_GESTURE_MS)
        capture("02-defi-1")
        drag(first.from, first.to)
        rule.waitTag("victoire")
        capture("03-victoire")
        rule.tap("suivant")
        rule.waitGone("victoire")

        // Défi 2 : un pion d'en face ne se joue pas, le bandeau dit pourquoi ; quatre alignés font échouer.
        rule.tap(
            "trou-${Board.cells(
                Campaign
                    .challenge(2)
                    .config.start
                    .stones(1),
            ).first()}",
        )
        capture("04-refus")
        rule.tap("trou-${Board.cell(3, 1)}")
        rule.tap("trou-${Board.cell(3, 2)}")
        rule.waitTag("echec")
        capture("05-echec")
        rule.tap("rejouer")
        rule.waitGone("echec")
        win(2)
        capture("06-defi-3")
        win(3)
        win(4)

        // Défi 5, la première partie complète (les problèmes d'avant finissent dès le premier coup) :
        // un coup, retour système (pause), puis l'appli se ferme et reprend la partie.
        val five = Campaign.challenge(5).config
        play(five, limit = 1)
        assertTrue("Le défi 5 ne doit pas finir dès le premier coup", !rule.over())
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("pause-fenetre")
        capture("07-pause")
        rule.tap("accueil")
        rule.waitTag("ecran-accueil")
        capture("08-accueil-en-cours")
        scenario.recreate()
        rule.waitTag("ecran-accueil")
        rule.tap("jouer")
        rule.waitTag("ecran-partie")
        capture("09-reprise")
        play(five)
        rule.waitTag("victoire")
        rule.tap("victoire-accueil")
        rule.waitTag("ecran-accueil")

        // Partie libre, carnet et réglages.
        rule.tap("libre")
        rule.waitTag("ecran-table")
        capture("10-partie-libre")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("carnet")
        rule.waitTag("ecran-carnet")
        capture("11-carnet")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("reglages")
        rule.waitTag("ecran-reglages")
        capture("12-reglages")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val PNG_QUALITY = 100
        const val FIRST_GESTURE_MS = 10_000L
        const val SEARCH_DEPTH = 6
        const val SEARCH_BUDGET = 300_000L
        const val SWIPE_MS = 300L
        val SCREENS =
            listOf("ecran-accueil", "ecran-partie", "ecran-table", "ecran-carnet", "ecran-reglages", "pause-fenetre", "victoire", "echec")
    }
}
