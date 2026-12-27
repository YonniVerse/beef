package mg.beef.app.feature.map.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Position en mètres autour du point touché. */
data class PlanePoint(val x: Float, val y: Float)

/** Tache d'encre au bord irrégulier, centrée sur le point touché. */
class InkBlob(outlines: List<List<PlanePoint>>) {
    // Le bord le plus en retrait doit dépasser le sommet le plus éloigné, sinon un coin resterait sans encre.
    private val coveringRadius =
        outlines.flatten().maxOf { hypot(it.x, it.y) } / (1f - EDGE_IRREGULARITY)

    /** Contour de la tache pour une [fraction] de 0 (rien) à 1 (quartier couvert). */
    fun outline(fraction: Float): List<PlanePoint> = List(POINT_COUNT) { index ->
        val angle = 2 * PI.toFloat() * index / POINT_COUNT
        val radius = coveringRadius * fraction * (1f + EDGE_IRREGULARITY * edgeWave(angle))
        PlanePoint(radius * cos(angle), radius * sin(angle))
    }

    private fun edgeWave(angle: Float): Float =
        EdgeWaves.sumOf { (it.amplitude * sin(it.lobes * angle + it.phase)).toDouble() }.toFloat()

    private class Wave(val amplitude: Float, val lobes: Int, val phase: Float)

    private companion object {
        const val POINT_COUNT = 96
        const val EDGE_IRREGULARITY = 0.14f

        // Les amplitudes totalisent 1 : le bord ne s'écarte jamais plus que EDGE_IRREGULARITY.
        val EdgeWaves = listOf(Wave(0.5f, 3, 0.6f), Wave(0.3f, 7, 2.1f), Wave(0.2f, 13, 0f))
    }
}
