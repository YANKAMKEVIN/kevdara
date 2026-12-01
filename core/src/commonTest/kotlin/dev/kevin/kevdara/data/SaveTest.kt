package dev.kevin.kevdara.data

import dev.kevin.kevdara.data.repository.ProgressRepositoryImpl
import dev.kevin.kevdara.data.repository.SAVE_KEY
import dev.kevin.kevdara.data.save.ProgressFormat
import dev.kevin.kevdara.data.time.SystemCalendar
import dev.kevin.kevdara.data.time.SystemWallClock
import dev.kevin.kevdara.domain.model.DailyProgress
import dev.kevin.kevdara.domain.model.GameSettings
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Progress
import dev.kevin.kevdara.domain.model.SavedTable
import dev.kevin.kevdara.domain.model.Starter
import dev.kevin.kevdara.domain.model.TableSetup
import dev.kevin.kevdara.domain.session.SavedRun
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.SaveSource
import dev.kevin.kit.save.VersionedSave
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SaveTest {
    private val step = Move.step(7, 8, 3).code

    private val full =
        Progress(
            level = 14,
            stars = List(13) { 1 + it % 3 },
            run = SavedRun(listOf(Move.place(4).code, step), hints = 2, undos = 1),
            daily =
                DailyProgress(
                    runDay = 20_800,
                    run = SavedRun(listOf(Move.place(5).code)),
                    lastWin = 20_799,
                    streak = 4,
                    bestStreak = 9,
                ),
            table = SavedTable(TableSetup(Opponent.SEYDOU, starter = Starter.THEM), 123_456, SavedRun(listOf(Move.place(7).code))),
            solo = TableSetup(Opponent.MARIAMA, starter = Starter.ME),
            duo = TableSetup(duo = true, starter = Starter.THEM),
            board = 1,
            beaten = listOf(3, 2, 1, 0),
            tablePlayed = 9,
            settings = GameSettings(music = 0.0, sfx = 0.5, haptics = false),
            writes = 12,
        )

    private fun parse(json: String): JsonObject = VersionedSave.JSON.parseToJsonElement(json).jsonObject

    @Test
    fun `l aller retour conserve tout`() {
        assertEquals(full, ProgressFormat.sanitize(parse(ProgressFormat.encode(full))))
        assertEquals(Progress(), ProgressFormat.sanitize(parse(ProgressFormat.encode(Progress()))))
        val duoTable = full.copy(table = SavedTable(TableSetup.DUO, 9, SavedRun(listOf(Move.place(1).code))))
        assertEquals(duoTable, ProgressFormat.sanitize(parse(ProgressFormat.encode(duoTable))))
        assertEquals(6, full.tableWins)
    }

    @Test
    fun `le format est stable octet pour octet`() {
        assertEquals(
            """{"version":1,"level":1,"stars":[],"daily":{"runDay":0,"lastWin":-1,"streak":0,"bestStreak":0},""" +
                """"solo":{"opponent":"AWA","starter":"DRAW"},"duo":{"opponent":"AWA","starter":"DRAW"},""" +
                """"board":0,"beaten":[0,0,0,0],"tablePlayed":0,"settings":{"music":0.45,"sfx":0.8,"haptics":true},"writes":0}""",
            ProgressFormat.encode(Progress()),
        )
    }

    @Test
    fun `une sauvegarde abimee reprend les valeurs par defaut champ par champ`() {
        val p =
            ProgressFormat.sanitize(
                parse(
                    """{"level":"x","stars":[3,9,"a"],"run":{"moves":[$step,"z",9999999,2.5],"hints":-4},"daily":7,""" +
                        """"table":{"seed":-5,"run":{"moves":[1]}},""" +
                        """"solo":{"opponent":"ZORRO","starter":"PILE"},""" +
                        """"board":42,"beaten":[9,"x"],"tablePlayed":2,""" +
                        """"settings":{"music":3,"sfx":"fort","haptics":"oui"},"writes":-1}""",
                ),
            )
        assertEquals(1, p.level)
        assertEquals(emptyList(), p.stars)
        assertEquals(SavedRun(listOf(step), 0), p.run)
        assertEquals(DailyProgress(), p.daily)
        assertNull(p.table)
        assertEquals(TableSetup(), p.solo)
        assertEquals(0, p.board)
        assertEquals(listOf(9, 0, 0, 0), p.beaten)
        assertEquals(9, p.tablePlayed)
        assertEquals(GameSettings(music = 1.0), p.settings)
        assertEquals(0, p.writes)
    }

    @Test
    fun `les etoiles suivent toujours le nombre de defis gagnes`() {
        val missing = ProgressFormat.sanitize(parse("""{"level":5,"stars":[3]}"""))
        assertEquals(listOf(3, 1, 1, 1), missing.stars)
        val extra = ProgressFormat.sanitize(parse("""{"level":2,"stars":[2,3,3]}"""))
        assertEquals(listOf(2), extra.stars)
        assertEquals(1, extra.won)
        assertEquals(2, extra.totalStars)
        assertEquals(3, ProgressFormat.sanitize(parse("""{"level":31,"board":5}""")).board)
    }

    @Test
    fun `une partie en cours vide ou trop longue est ignoree`() {
        assertNull(ProgressFormat.sanitize(parse("""{"run":{"moves":[]}}""")).run)
        assertEquals(SavedRun(emptyList(), 0, 2), ProgressFormat.sanitize(parse("""{"run":{"moves":[],"undos":2}}""")).run)
        assertNull(ProgressFormat.sanitize(parse("""{"run":{"moves":[${List(2_001) { 1 }.joinToString(",")}]}}""")).run)
        assertNull(ProgressFormat.sanitize(parse("""{"run":[1,2]}""")).run)
        assertNull(ProgressFormat.sanitize(parse("""{"table":{"seed":3,"run":{"moves":[]}}}""")).table)
        assertNull(ProgressFormat.sanitize(parse("""{"table":{"seed":3}}""")).table)
        assertNull(ProgressFormat.sanitize(parse("""{"table":7}""")).table)
    }

    @Test
    fun `le depot ecrit a chaque changement et relit au demarrage`() {
        val store = MemoryStore()
        val repo = ProgressRepositoryImpl(store)
        assertEquals(SaveSource.FRESH, repo.source)
        assertTrue(repo.update { it.copy(level = 7, stars = List(6) { 3 }) })
        assertEquals(1, repo.progress.value.writes)
        val again = ProgressRepositoryImpl(store)
        assertEquals(SaveSource.MAIN, again.source)
        assertEquals(7, again.progress.value.level)
        assertEquals(18, again.progress.value.totalStars)
    }

    @Test
    fun `une sauvegarde corrompue retombe sur la copie de secours`() {
        val store = MemoryStore()
        val repo = ProgressRepositoryImpl(store)
        repo.update { it.copy(level = 3, stars = listOf(3, 3)) }
        repo.update { it.copy(level = 4, stars = listOf(3, 3, 2)) }
        store.write(SAVE_KEY, """{"sum":"00000000","data":"{}"}""")
        val again = ProgressRepositoryImpl(store)
        assertEquals(SaveSource.BACKUP, again.source)
        assertEquals(3, again.progress.value.level)
        store.write(SAVE_KEY, "pas du json")
        store.write("$SAVE_KEY.bak", """{"sum":1}""")
        assertEquals(SaveSource.FRESH, ProgressRepositoryImpl(store).source)
    }

    @Test
    fun `effacer repart de zero`() {
        val store = MemoryStore()
        val repo = ProgressRepositoryImpl(store)
        repo.update { it.copy(level = 3, stars = listOf(3, 3)) }
        repo.reset()
        assertEquals(Progress(), repo.progress.value)
        assertEquals(SaveSource.FRESH, ProgressRepositoryImpl(store).source)
    }

    @Test
    fun `le calendrier du telephone donne un jour plausible`() {
        // Entre 2025 et 2100, en jours depuis 1970.
        assertTrue(SystemCalendar().today() in 20_000L..47_500L)
        assertTrue(SystemWallClock().millis() > 1_700_000_000_000L)
    }
}
