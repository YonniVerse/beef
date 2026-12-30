package mg.beef.app.feature.taste.domain

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlin.time.Duration.Companion.days

/** À une heure du matin, on parle encore de « ce soir ». */
private val EveningEnd = LocalTime.of(5, 0)

/** Au-delà, un « Pas ce soir » ne sert plus à rien. */
val SkipLifetime = 30.days

/** Fin de la soirée en cours, en millisecondes : le prochain 5 h du matin à l'heure du téléphone. */
fun findEveningEnd(now: Long, zone: ZoneId): Long {
    val moment = Instant.ofEpochMilli(now).atZone(zone)
    val today = moment.toLocalDate()
    val day = if (moment.toLocalTime() < EveningEnd) today else today.plusDays(1)
    return day.atTime(EveningEnd).atZone(zone).toInstant().toEpochMilli()
}
