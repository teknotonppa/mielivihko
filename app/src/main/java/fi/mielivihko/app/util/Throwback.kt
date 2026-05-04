package fi.mielivihko.app.util

import fi.mielivihko.app.domain.Note
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlin.random.Random

private const val MIN_AGE_DAYS = 30L
private const val MAX_AGE_DAYS = 5L * 365L

data class Throwback(
    val note: Note,
    val ageBucket: AgeBucket,
)

enum class AgeBucket { ABOUT_MONTH, ABOUT_YEAR, EARLIER }

fun pickThrowback(
    notes: List<Note>,
    today: LocalDate = LocalDate.now(),
    nowMs: Long = System.currentTimeMillis(),
): Throwback? {
    val minMs = nowMs - TimeUnit.DAYS.toMillis(MAX_AGE_DAYS)
    val maxMs = nowMs - TimeUnit.DAYS.toMillis(MIN_AGE_DAYS)

    val candidates = notes.filter { note ->
        note.archivedAt == null && note.deletedAt == null &&
            note.createdAt in minMs..maxMs
    }
    if (candidates.isEmpty()) return null

    val seed = today.toEpochDay()
    val random = Random(seed)
    val pick = candidates[random.nextInt(candidates.size)]

    val ageDays = TimeUnit.MILLISECONDS.toDays(nowMs - pick.createdAt)
    val bucket = when {
        ageDays < 60L -> AgeBucket.ABOUT_MONTH
        ageDays in 300L..430L -> AgeBucket.ABOUT_YEAR
        else -> AgeBucket.EARLIER
    }
    return Throwback(note = pick, ageBucket = bucket)
}
