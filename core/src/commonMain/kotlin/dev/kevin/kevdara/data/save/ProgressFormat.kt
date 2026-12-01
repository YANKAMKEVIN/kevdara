package dev.kevin.kevdara.data.save

import dev.kevin.kevdara.domain.campaign.FreeTable
import dev.kevin.kevdara.domain.model.DailyProgress
import dev.kevin.kevdara.domain.model.GameSettings
import dev.kevin.kevdara.domain.model.Move
import dev.kevin.kevdara.domain.model.Opponent
import dev.kevin.kevdara.domain.model.Progress
import dev.kevin.kevdara.domain.model.SavedTable
import dev.kevin.kevdara.domain.model.Starter
import dev.kevin.kevdara.domain.model.TableSetup
import dev.kevin.kevdara.domain.session.SavedRun
import dev.kevin.kit.save.Lenient
import dev.kevin.kit.save.SaveFormat
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Format de la sauvegarde (version 1). Chaque champ est relu avec tolérance : une valeur absente
 * ou abîmée reprend sa valeur par défaut, jamais de plantage.
 */
object ProgressFormat : SaveFormat<Progress> {
    override val version: Int = 1

    override val migrations: Map<Int, (JsonObject) -> JsonObject> = emptyMap()

    private const val MAX_LEVEL = 100_000L
    private const val MAX_MOVES = 2_000
    private const val MAX_COUNT = 999_999L
    private const val MAX_DAY = 1_000_000L
    private const val MAX_SEED = 1_000_000_000_000L
    private const val MAX_WRITES = 1_000_000_000_000L

    override fun default(): Progress = Progress()

    override fun sanitize(raw: JsonObject): Progress {
        val defaults = Progress()
        val level = Lenient.int(raw["level"], 1, MAX_LEVEL, 1).toInt()
        val stars =
            (raw["stars"] as? JsonArray)
                .orEmpty()
                .map { Lenient.int(it, 1, 3, 1).toInt() }
                .take(level - 1)
        val settings = raw["settings"] as? JsonObject
        val daily = raw["daily"] as? JsonObject
        val beaten = (raw["beaten"] as? JsonArray).orEmpty().map { Lenient.int(it, 0, MAX_COUNT, 0).toInt() }
        val progress =
            Progress(
                level = level,
                // Les étoiles manquantes (sauvegarde tronquée) valent une étoile : le défi reste gagné.
                stars = stars + List(level - 1 - stars.size) { 1 },
                run = run(raw["run"]),
                daily =
                    DailyProgress(
                        runDay = Lenient.int(daily?.get("runDay"), 0, MAX_DAY, 0),
                        run = run(daily?.get("run")),
                        lastWin = Lenient.int(daily?.get("lastWin"), -1, MAX_DAY, -1),
                        streak = Lenient.int(daily?.get("streak"), 0, MAX_COUNT, 0).toInt(),
                        bestStreak = Lenient.int(daily?.get("bestStreak"), 0, MAX_COUNT, 0).toInt(),
                    ),
                table = table(raw["table"]),
                solo = setup(raw["solo"], defaults.solo).copy(duo = false),
                duo = setup(raw["duo"], defaults.duo).copy(duo = true),
                board = Lenient.int(raw["board"], 0, FreeTable.BOARDS - 1L, 0).toInt(),
                beaten = List(Opponent.entries.size) { beaten.getOrElse(it) { 0 } },
                tablePlayed = Lenient.int(raw["tablePlayed"], 0, MAX_COUNT, 0).toInt(),
                settings =
                    GameSettings(
                        music = Lenient.num(settings?.get("music"), 0.0, 1.0, defaults.settings.music),
                        sfx = Lenient.num(settings?.get("sfx"), 0.0, 1.0, defaults.settings.sfx),
                        haptics = Lenient.bool(settings?.get("haptics"), defaults.settings.haptics),
                    ),
                writes = Lenient.int(raw["writes"], 0, MAX_WRITES, 0),
            )
        return progress.copy(
            tablePlayed = maxOf(progress.tablePlayed, progress.tableWins),
            board = progress.board.coerceAtMost(FreeTable.boardsOpen(progress.won) - 1),
        )
    }

    private fun run(e: JsonElement?): SavedRun? {
        val o = e as? JsonObject ?: return null
        val moves =
            (o["moves"] as? JsonArray)?.mapNotNull { a ->
                Lenient.integer(a)?.toInt()?.takeIf { Move.isValid(it) }
            }
        val hints = Lenient.int(o["hints"], 0, MAX_COUNT, 0).toInt()
        val undos = Lenient.int(o["undos"], 0, MAX_COUNT, 0).toInt()
        val empty = moves?.isEmpty() == true && hints == 0 && undos == 0
        if (moves == null || moves.size > MAX_MOVES || empty) return null
        return SavedRun(moves, hints, undos)
    }

    private fun setup(
        e: JsonElement?,
        fallback: TableSetup,
    ): TableSetup {
        val o = e as? JsonObject ?: return fallback
        val opponent = Lenient.string(o["opponent"])?.let { name -> Opponent.entries.firstOrNull { it.name == name } } ?: fallback.opponent
        val starter = Lenient.string(o["starter"])?.let { name -> Starter.entries.firstOrNull { it.name == name } } ?: fallback.starter
        return TableSetup(opponent = opponent, duo = fallback.duo, starter = starter)
    }

    private fun table(e: JsonElement?): SavedTable? {
        val o = e as? JsonObject ?: return null
        val run = run(o["run"]) ?: return null
        val duo = Lenient.isTrue(o["duo"])
        val seed = Lenient.integer(o["seed"])?.takeIf { it in 0..MAX_SEED } ?: return null
        val setup = setup(o["setup"], if (duo) TableSetup.DUO else TableSetup())
        return SavedTable(setup, seed, run)
    }

    override fun encode(data: Progress): String =
        buildJsonObject {
            put("version", version)
            put("level", data.level)
            put("stars", JsonArray(data.stars.map { JsonPrimitive(it) }))
            data.run?.let { put("run", encodeRun(it)) }
            put(
                "daily",
                buildJsonObject {
                    put("runDay", data.daily.runDay)
                    data.daily.run?.let { put("run", encodeRun(it)) }
                    put("lastWin", data.daily.lastWin)
                    put("streak", data.daily.streak)
                    put("bestStreak", data.daily.bestStreak)
                },
            )
            data.table?.let { t ->
                put(
                    "table",
                    buildJsonObject {
                        put("duo", t.setup.duo)
                        put("seed", t.seed)
                        put("setup", encodeSetup(t.setup))
                        put("run", encodeRun(t.run))
                    },
                )
            }
            put("solo", encodeSetup(data.solo))
            put("duo", encodeSetup(data.duo))
            put("board", data.board)
            put("beaten", JsonArray(data.beaten.map { JsonPrimitive(it) }))
            put("tablePlayed", data.tablePlayed)
            put(
                "settings",
                buildJsonObject {
                    put("music", data.settings.music)
                    put("sfx", data.settings.sfx)
                    put("haptics", data.settings.haptics)
                },
            )
            put("writes", data.writes)
        }.toString()

    private fun encodeSetup(setup: TableSetup): JsonObject =
        buildJsonObject {
            put("opponent", setup.opponent.name)
            put("starter", setup.starter.name)
        }

    private fun encodeRun(run: SavedRun): JsonObject =
        buildJsonObject {
            put("moves", buildJsonArray { run.moves.forEach { add(JsonPrimitive(it)) } })
            put("hints", run.hints)
            put("undos", run.undos)
        }
}
