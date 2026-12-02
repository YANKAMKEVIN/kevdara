package dev.kevin.kevdara

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevdara.di.appModules
import dev.kevin.kevdara.domain.ai.Search
import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.domain.campaign.Daily
import dev.kevin.kevdara.domain.model.Board
import dev.kevin.kevdara.domain.model.MatchConfig
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Progress
import dev.kevin.kevdara.domain.repository.ProgressRepository
import dev.kevin.kevdara.domain.session.SavedRun
import dev.kevin.kevdara.domain.session.Session
import dev.kevin.kevdara.domain.solver.Solver
import dev.kevin.kevdara.domain.usecase.TodayUseCase
import dev.kevin.kevdara.presentation.AppConfig
import dev.kevin.kevdara.presentation.home.HomeViewModel
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau, écran de téléphone en portrait) : du premier lancement au
 * premier coffre, avec coup refusé, échec puis partie rejouée, pause, reprise, défi du jour, partie à
 * deux, carnet et réglages. Chaque coup se choisit sur la partie relue depuis la sauvegarde (elle est
 * écrite à chaque coup) : le test et l'écran restent d'accord sans rejouer l'adversaire. Puis les
 * contrôles d'ergonomie de la grille QA : écrans avant de jouer, taille des cibles, place du bouton
 * principal, aucun toucher sans effet.
 */
@Suppress("TooManyFunctions")
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(frenchStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    /** Le parcours se joue en français, quelle que soit la langue du poste. */
    private fun frenchStore() = MemoryStore().also { LanguagePreference(it).select(AppLanguage.FRENCH) }

    private val progress: Progress
        get() =
            GlobalContext
                .get()
                .get<ProgressRepository>()
                .progress.value

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.enabled(tag: String) = onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) {
        try {
            waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Throwable,
        ) {
            throw AssertionError("« $tag » toujours absent ; à l'écran : ${shown()}", e)
        }
    }

    /** Les écrans et fenêtres présents, pour expliquer un échec d'attente. */
    private fun ComposeUiTest.shown(): String = SCREENS.filter { exists(it) }.joinToString().ifEmpty { "rien de connu" }

    private fun ComposeUiTest.waitGone(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { !exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.tapCell(cell: Int) = tap("trou-$cell")

    private fun ComposeUiTest.over() = exists("victoire") || exists("echec")

    /** La partie en cours, relue depuis la sauvegarde ([run] : celle du défi, du jour ou de la table). */
    private fun session(
        config: MatchConfig,
        run: SavedRun?,
    ) = Session(config, run ?: SavedRun())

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
        return assertNotNull(Search(SEARCH_DEPTH, SEARCH_BUDGET).best(s.position)).move
    }

    /** Fait un coup à l'écran : toucher le trou (pose), ou le pion puis le trou, puis le pion à prendre s'il le faut. */
    private fun ComposeUiTest.perform(
        move: Move,
        saved: () -> SavedRun?,
    ) {
        if (move.isPlacement) {
            tapCell(move.to)
            return
        }
        val before = saved()?.moves?.size ?: 0
        tapCell(move.from)
        tapCell(move.to)
        if (move.captures && !over() && (saved()?.moves?.size ?: 0) == before) tapCell(move.capture)
    }

    /**
     * Joue la partie [config] à l'écran avec [policy] jusqu'à la victoire ou l'échec, ou pendant [limit]
     * coups du joueur ; [saved] lit sa sauvegarde. Renvoie vrai si la partie est gagnée.
     */
    private fun ComposeUiTest.play(
        config: MatchConfig,
        saved: () -> SavedRun? = { progress.run },
        limit: Int = Int.MAX_VALUE,
        policy: (Session) -> Move = ::best,
    ): Boolean {
        var moves = 0
        while (moves < limit) {
            waitUntil(timeoutMillis = TIMEOUT) { over() || enabled("indice") }
            if (over()) break
            perform(policy(session(config, saved())), saved)
            moves++
        }
        if (moves >= limit) return false
        return exists("victoire")
    }

    /** Un glissé du doigt d'un trou à l'autre, sur le plateau. */
    private fun ComposeUiTest.drag(
        from: Int,
        to: Int,
    ) {
        val board = onNodeWithTag("plateau").fetchSemanticsNode().boundsInRoot.topLeft
        val start = onNodeWithTag("trou-$from").fetchSemanticsNode().boundsInRoot.center - board
        val end = onNodeWithTag("trou-$to").fetchSemanticsNode().boundsInRoot.center - board
        onNodeWithTag("plateau").performTouchInput { swipe(Offset(start.x, start.y), Offset(end.x, end.y), SWIPE_MS) }
        waitForIdle()
    }

    @Test
    fun `du premier lancement au premier coffre - puis defi du jour - partie a deux - carnet et reglages`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            firstChallenges()
            loseThenReplay()
            placementLesson()
            pauseThenResume()
            reachFirstChest()
            dailyRun()
            duoTable()
            albumAndSettings()
        }

    /** Un écran, un bouton : le premier défi se gagne d'un seul glissé, celui que montre la main fantôme. */
    private fun ComposeUiTest.firstChallenges() {
        waitTag("ecran-accueil")
        assertFalse(enabled("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        assertTrue(exists("conseil"))
        val script = assertNotNull(Campaign.challenge(1).tutorial).script
        assertEquals(1, script.size)
        drag(script.single().from, script.single().to)
        waitTag("victoire")
        assertEquals(2, progress.level)
        assertEquals(listOf(3), progress.stars)
        next()
    }

    /**
     * Défi 2 : un pion d'en face ne se joue pas (le bandeau dit pourquoi) ; quatre alignés font échouer,
     * et l'on rejoue d'un toucher.
     */
    private fun ComposeUiTest.loseThenReplay() {
        val two = Campaign.challenge(2)
        val theirs = Board.cells(two.config.start.stones(1)).first()
        tapCell(theirs)
        assertTrue(exists("conseil"))
        assertNull(progress.run)
        tapCell(Board.cell(3, 1))
        tapCell(Board.cell(3, 2))
        waitTag("echec")
        assertTrue(exists("graine"))
        tap("rejouer")
        waitGone("echec")
        assertTrue(progress.run?.moves.isNullOrEmpty())
        assertTrue(play(two.config))
        next()
    }

    /** Défi 3 : à la pose, les trous interdits restent sans effet ; on pose là où la leçon le montre, puis on prend. */
    private fun ComposeUiTest.placementLesson() {
        val three = Campaign.challenge(3)
        val script = assertNotNull(three.tutorial).script
        tapCell(script.first().to)
        assertTrue(play(three.config))
        next()
    }

    /**
     * Défi 4 (un problème en un coup : le premier coup le termine), puis défi 5, la première partie
     * complète : un coup, pause, accueil ; la partie est gardée et reprend là où elle en était.
     */
    private fun ComposeUiTest.pauseThenResume() {
        assertTrue(play(Campaign.challenge(4).config))
        next()
        val config = Campaign.challenge(PAUSED).config
        play(config, limit = 1)
        assertFalse(over(), "défi $PAUSED fini dès le premier coup")
        tap("pause")
        waitTag("pause-fenetre")
        tap("reprendre")
        waitGone("pause-fenetre")
        tap("pause")
        tap("accueil")
        waitTag("ecran-accueil")
        assertEquals(progress.level > HomeViewModel.DAILY_FROM, enabled("jour"))
        val kept = assertNotNull(progress.run).moves
        assertTrue(kept.isNotEmpty())
        tap("jouer")
        waitTag("ecran-partie")
        waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
        tap("indice")
        waitUntil(timeoutMillis = TIMEOUT) { progress.run?.hints == 1 }
        assertEquals(kept, progress.run?.moves?.take(kept.size))
        assertTrue(play(config))
        assertTrue(progress.stars.last() <= 2)
        next()
    }

    /** Jusqu'au défi 10 (la seconde partie complète contre Issa), puis le coffre de la première étape s'ouvre. */
    private fun ComposeUiTest.reachFirstChest() {
        for (n in FIRST_FREE..Campaign.STAGE) {
            assertTrue(play(Campaign.challenge(n).config), "défi $n")
            if (n < Campaign.STAGE) next()
        }
        assertTrue(exists("coffre"))
        assertEquals(Campaign.STAGE + 1, progress.level)
        tap("victoire-accueil")
        waitTag("ecran-accueil")
    }

    /** Défi du jour : une victoire fait naître la série, puis il se ferme jusqu'à demain. */
    private fun ComposeUiTest.dailyRun() {
        val day = GlobalContext.get().get<TodayUseCase>()()
        assertTrue(enabled("jour"))
        tap("jour")
        waitTag("ecran-partie")
        assertTrue(play(Daily.config(day), { progress.daily.run }))
        assertEquals(1, progress.daily.streak)
        tap("suivant")
        waitTag("ecran-accueil")
        assertFalse(enabled("jour"))
    }

    /** À deux : chacun pose à son tour sur le même écran, et la partie est gardée. */
    private fun ComposeUiTest.duoTable() {
        tap("deux")
        waitTag("ecran-table")
        tap("lancer")
        waitTag("ecran-partie")
        waitUntil(timeoutMillis = TIMEOUT) { enabled("indice") }
        tapCell(0)
        waitUntil(timeoutMillis = TIMEOUT) {
            progress.table
                ?.run
                ?.moves
                ?.size == 1
        }
        tapCell(Board.CELLS - 1)
        waitUntil(timeoutMillis = TIMEOUT) {
            progress.table
                ?.run
                ?.moves
                ?.size == 2
        }
        tap("annuler")
        waitUntil(timeoutMillis = TIMEOUT) {
            (
                progress.table
                    ?.run
                    ?.moves
                    ?.size ?: 0
            ) < 2
        }
        tap("pause")
        tap("accueil")
        waitTag("ecran-accueil")
    }

    private fun ComposeUiTest.albumAndSettings() {
        tap("carnet")
        waitTag("ecran-carnet")
        assertTrue(exists("etape-0"))
        tap("plateau-1")
        assertEquals(1, progress.board)
        tap("retour")
        waitTag("ecran-accueil")
        tap("reglages")
        waitTag("ecran-reglages")
        tap("vibrations")
        assertFalse(progress.settings.haptics)
        tap("retour")
        waitTag("ecran-accueil")
    }

    private fun ComposeUiTest.next() {
        tap("suivant")
        waitGone("victoire")
    }

    @Test
    fun `ergonomie - un seul ecran avant de jouer - bouton principal sous le pouce - cibles d'au moins 44 dp`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")

            // Le bouton principal : au moins 240 x 52 dp, centré entre 72 et 79 % de la hauteur.
            val main = onNodeWithTag("jouer").fetchSemanticsNode()
            assertTrue(main.size.width >= MAIN_WIDTH && main.size.height >= MAIN_HEIGHT, "bouton principal : ${main.size}")
            val center = main.boundsInRoot.center.y / PHONE_HEIGHT
            assertTrue(center in MAIN_FROM..MAIN_TO, "bouton principal à ${center * PERCENT} % de la hauteur")
            assertTargets("accueil")

            // Un toucher, et on joue : le plateau est le deuxième écran, et un glissé suffit à gagner.
            tap("jouer")
            waitTag("ecran-partie")
            assertTargets("défi 1")
            tap("pause")
            waitTag("pause-fenetre")
            assertTargets("pause")
            tap("reprendre")
            val move = assertNotNull(Campaign.challenge(1).tutorial).script.single()
            drag(move.from, move.to)
            waitTag("victoire")
            assertTargets("victoire")
        }

    @Test
    fun `ergonomie - les cibles restent assez grandes en pleine partie et au choix de la prise`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            for (level in listOf(Campaign.STAGE * 2 + 5, Campaign.LEVELS)) {
                GlobalContext.get().get<ProgressRepository>().update { Progress(level = level, stars = List(level - 1) { 1 }) }
                waitForIdle()
                tap("jouer")
                waitTag("ecran-partie")
                assertTargets("défi $level")
                play(Campaign.challenge(level).config, limit = GROW_MOVES)
                assertTargets("défi $level, en cours")
                when {
                    exists("echec") -> tap("echec-accueil")
                    exists("victoire") -> tap("victoire-accueil")
                    else -> {
                        tap("pause")
                        tap("accueil")
                    }
                }
                waitTag("ecran-accueil")
            }
        }

    @Test
    fun `aucun toucher sans effet a l'accueil - chaque bouton mene quelque part`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            GlobalContext.get().get<ProgressRepository>().update { Progress(level = 12, stars = List(11) { 2 }) }
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            val clickable = onAllNodes(hasClickAction()).fetchSemanticsNodes().size
            val destinations =
                listOf(
                    "jouer" to "ecran-partie",
                    "jour" to "ecran-partie",
                    "libre" to "ecran-table",
                    "deux" to "ecran-table",
                    "carnet" to "ecran-carnet",
                    "reglages" to "ecran-reglages",
                )
            assertEquals(destinations.size, clickable)
            destinations.forEach { (button, screen) ->
                tap(button)
                waitTag(screen)
                if (screen == "ecran-partie") {
                    tap("pause")
                    tap("accueil")
                } else {
                    tap("retour")
                }
                waitTag("ecran-accueil")
            }
        }

    /** Toute cible tactile à l'écran mesure au moins 44 dp dans ses deux dimensions. */
    private fun ComposeUiTest.assertTargets(where: String) {
        waitForIdle()
        val nodes = onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty(), "$where : aucune cible")
        nodes.forEach { node ->
            val size = node.size
            assertTrue(size.width >= MIN_TARGET && size.height >= MIN_TARGET, "$where : cible de ${size.width} x ${size.height} dp")
        }
    }

    private companion object {
        const val TIMEOUT = 20_000L
        const val PAUSED = 5
        const val FIRST_FREE = 6
        val SCREENS =
            listOf("ecran-accueil", "ecran-partie", "ecran-table", "ecran-carnet", "ecran-reglages", "pause-fenetre", "victoire", "echec")
        const val GROW_MOVES = 5
        const val SEARCH_DEPTH = 6
        const val SEARCH_BUDGET = 300_000L
        const val SWIPE_MS = 300L
        const val MIN_TARGET = 44
        const val MAIN_WIDTH = 240
        const val MAIN_HEIGHT = 52
        const val MAIN_FROM = 0.72f
        const val MAIN_TO = 0.79f
        const val PERCENT = 100
        val TEST_TIMEOUT = 10.minutes
    }
}

private const val PHONE_WIDTH = 360
private const val PHONE_HEIGHT = 800

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** L'appli dans un petit écran de téléphone en portrait, 360 x 800 dp (densité 1 : un pixel vaut un dp). */
@Composable
private fun Phone(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.size(PHONE_WIDTH.dp, PHONE_HEIGHT.dp)) { content() }
    }
}
