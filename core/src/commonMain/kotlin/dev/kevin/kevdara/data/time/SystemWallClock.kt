package dev.kevin.kevdara.data.time

import dev.kevin.kevdara.domain.repository.WallClock
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** Heure du téléphone. */
class SystemWallClock : WallClock {
    @OptIn(ExperimentalTime::class)
    override fun millis(): Long = Clock.System.now().toEpochMilliseconds()
}
