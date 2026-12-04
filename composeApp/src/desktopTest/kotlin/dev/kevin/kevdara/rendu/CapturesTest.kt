package dev.kevin.kevdara.rendu

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runSkikoComposeUiTest
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevdara.App
import dev.kevin.kevdara.di.appModules
import dev.kevin.kevdara.domain.campaign.Campaign
import dev.kevin.kevdara.presentation.AppConfig
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Captures de référence de l'habillage : l'accueil, les réglages, la partie libre, le carnet, une
 * partie avec sa consigne et ses outils, la pause et la victoire, sur un téléphone en portrait (360 x 800 dp, deux pixels par dp).
 * Les images sont écrites dans `build/reports/captures/` (la CI les publie avec les rapports) : elles
 * se relisent à l'œil à chaque changement d'habillage.
 */
@OptIn(ExperimentalTestApi::class)
class CapturesTest {
    @BeforeTest
    fun start() {
        stopKoin()
        val store = MemoryStore().also { LanguagePreference(it).select(AppLanguage.FRENCH) }
        startKoin {
            modules(
                appModules(PlatformServices(store, NoHaptics, NoSounds, edgeSwipeBack = false), AppConfig(fast = true, version = "test")),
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

    /** Écrit l'écran présent dans `build/reports/captures/[name].png`. */
    private fun ComposeUiTest.capture(name: String) {
        waitForIdle()
        val image = onRoot().captureToImage().toAwtImage()
        assertTrue(image.width >= WIDTH * SCALE && image.height >= HEIGHT * SCALE, "$name : ${image.width} x ${image.height}")
        val dir = File("build/reports/captures").apply { mkdirs() }
        val bytes = ByteArrayOutputStream().also { ImageIO.write(image, "png", it) }.toByteArray()
        File(dir, "$name.png").writeBytes(bytes)
        // Provisoire : l'image passe aussi par le journal de la CI, le temps de la mise au point.
        Base64
            .getEncoder()
            .encodeToString(bytes)
            .chunked(CHUNK)
            .forEach { println("@@CAP $name $it") }
        println("@@FIN $name ${bytes.size}")
    }

    @Test
    fun `captures de reference - accueil, reglages, table, carnet, partie, pause, victoire`() =
        runSkikoComposeUiTest(size = Size(WIDTH * SCALE, HEIGHT * SCALE), density = Density(SCALE)) {
            setContent { CapturePhone { App() } }
            waitTag("ecran-accueil")
            capture("01-accueil")
            tap("reglages")
            waitTag("ecran-reglages")
            capture("02-reglages")
            tap("retour")
            tap("libre")
            waitTag("ecran-table")
            capture("06-table")
            tap("retour")
            tap("carnet")
            waitTag("ecran-carnet")
            capture("07-carnet")
            tap("retour")
            tap("jouer")
            waitTag("ecran-partie")
            capture("03-partie")
            tap("pause")
            waitTag("pause-fenetre")
            capture("04-pause")
            tap("reprendre")
            val move = assertNotNull(Campaign.challenge(1).tutorial).script.single()
            val board = onNodeWithTag("plateau").fetchSemanticsNode().boundsInRoot.topLeft
            val start = onNodeWithTag("trou-${move.from}").fetchSemanticsNode().boundsInRoot.center - board
            val end = onNodeWithTag("trou-${move.to}").fetchSemanticsNode().boundsInRoot.center - board
            onNodeWithTag("plateau").performTouchInput { swipe(Offset(start.x, start.y), Offset(end.x, end.y), SWIPE_MS) }
            waitTag("victoire")
            capture("05-victoire")
        }

    private companion object {
        const val WIDTH = 360
        const val HEIGHT = 800
        const val SCALE = 2f
        const val TIMEOUT = 20_000L
        const val SWIPE_MS = 300L
        const val CHUNK = 1000
    }
}

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class CaptureOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** L'appli dans un écran de téléphone en portrait de 360 x 800 dp. */
@Composable
private fun CapturePhone(content: @Composable () -> Unit) {
    val owner = remember { CaptureOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.size(360.dp, 800.dp)) { content() }
    }
}
