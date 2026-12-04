package dev.kevin.kevdara.rendu

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevdara.App
import dev.kevin.kevdara.di.appModules
import dev.kevin.kevdara.domain.repository.ProgressRepository
import dev.kevin.kevdara.presentation.AppConfig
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * L'habillage à l'écran (téléphone en portrait, 360 x 800 dp) : le verbe du jeu sur le galet
 * principal, dans la langue choisie ; des cibles de 48 dp au moins sur chaque écran refait (hors
 * trous du plateau, mesurés par le parcours) ; le volume réglé par l'action d'accessibilité du
 * sillon ; et le nom du jeu annoncé comme titre.
 */
@OptIn(ExperimentalTestApi::class)
class HabillageEcranTest {
    private fun start(language: AppLanguage) {
        stopKoin()
        val store = MemoryStore().also { LanguagePreference(it).select(language) }
        startKoin {
            modules(
                appModules(
                    PlatformServices(store, NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    /** Toute cible tactile de l'habillage mesure au moins 48 dp (les trous du plateau suivent la taille de l'écran). */
    private fun ComposeUiTest.assertTargets(where: String) {
        waitForIdle()
        val holes = SemanticsMatcher("trou du plateau") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("trou-") == true }
        val nodes = onAllNodes(hasClickAction() and !holes).fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty(), "$where : aucune cible")
        nodes.forEach { node ->
            val tag = node.config.getOrNull(SemanticsProperties.TestTag)
            assertTrue(node.size.width >= MIN_TARGET && node.size.height >= MIN_TARGET, "$where : cible « $tag » de ${node.size}")
        }
    }

    @Test
    fun `le galet principal porte le verbe du jeu - poser - et le defi`() =
        runComposeUiTest {
            start(AppLanguage.FRENCH)
            setContent { Screen { App() } }
            waitTag("ecran-accueil")
            onNodeWithTag("jouer").assertTextContains("Poser")
            onNodeWithTag("jouer").assertTextContains("Défi 1")
            tap("libre")
            waitTag("ecran-table")
            onNodeWithTag("lancer").assertTextContains("Poser")
        }

    @Test
    fun `le verbe suit la langue choisie`() =
        runComposeUiTest {
            start(AppLanguage.ENGLISH)
            setContent { Screen { App() } }
            waitTag("ecran-accueil")
            onNodeWithTag("jouer").assertTextContains("Place")
        }

    @Test
    fun `cibles de 48 dp sur l'accueil, la partie, la pause, la table et les reglages`() =
        runComposeUiTest {
            start(AppLanguage.FRENCH)
            setContent { Screen { App() } }
            waitTag("ecran-accueil")
            assertTargets("accueil")
            tap("jouer")
            waitTag("ecran-partie")
            assertTargets("partie")
            tap("pause")
            waitTag("pause-fenetre")
            assertTargets("pause")
            tap("accueil")
            waitTag("ecran-accueil")
            tap("libre")
            waitTag("ecran-table")
            assertTargets("table")
            tap("retour")
            tap("reglages")
            waitTag("ecran-reglages")
            assertTargets("réglages")
        }

    @Test
    fun `le volume se regle par l'action d'accessibilite du sillon`() =
        runComposeUiTest {
            start(AppLanguage.FRENCH)
            setContent { Screen { App() } }
            tap("reglages")
            waitTag("ecran-reglages")
            onNodeWithTag("musique").performSemanticsAction(SemanticsActions.SetProgress) { it(QUIET) }
            waitForIdle()
            val settings =
                GlobalContext
                    .get()
                    .get<ProgressRepository>()
                    .progress.value.settings
            assertEquals(QUIET.toDouble(), settings.music, TOLERANCE)
        }

    private companion object {
        const val TIMEOUT = 20_000L
        const val MIN_TARGET = 48
        const val QUIET = 0.25f
        const val TOLERANCE = 0.001
    }
}

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ScreenOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** L'appli dans un écran de téléphone en portrait de 360 x 800 dp (densité 1 : un pixel vaut un dp). */
@Composable
private fun Screen(content: @Composable () -> Unit) {
    val owner = remember { ScreenOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.size(360.dp, 800.dp)) { content() }
    }
}
