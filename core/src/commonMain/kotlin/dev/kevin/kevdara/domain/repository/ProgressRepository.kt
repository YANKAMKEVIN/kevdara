package dev.kevin.kevdara.domain.repository

import dev.kevin.kevdara.domain.model.Progress
import kotlinx.coroutines.flow.StateFlow

interface ProgressRepository {
    val progress: StateFlow<Progress>

    /** Applique [transform] et écrit ; renvoie faux si le système a refusé l'écriture. */
    fun update(transform: (Progress) -> Progress): Boolean

    fun reset()
}

/** Le jour courant, en jours depuis 1970 dans le fuseau du téléphone. */
fun interface Calendar {
    fun today(): Long
}

/** L'heure murale, en millisecondes depuis 1970 (sert à tirer la graine d'une nouvelle partie libre). */
fun interface WallClock {
    fun millis(): Long
}
