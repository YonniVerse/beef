package mg.beef.app.feature.map.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mg.beef.app.feature.map.domain.District
import mg.beef.app.feature.map.domain.DistrictState
import mg.beef.app.feature.map.domain.GeoPoint

enum class InkKind(val key: String) { HATCHED("hatched"), FULL("full") }

private data class InkId(val districtId: String, val kind: InkKind)

/**
 * Fait couler l'encre vers l'état de chaque quartier. Un nouvel appui la reprend là où elle est, avec sa vitesse.
 *
 * La portée doit venir de `rememberCoroutineScope`, qui transmet la durée d'animation du système : l'encre se pose
 * d'un coup quand les animations sont coupées.
 */
class InkAnimator(private val layers: InkLayers, private val scope: CoroutineScope) {
    private val inks = mutableStateMapOf<InkId, Ink>()

    init {
        scope.launch { snapshotFlow { settledInks() }.collect(layers::showSettled) }
        scope.launch { snapshotFlow { movingInks() }.collect(layers::showMoving) }
    }

    /** Pose l'encre sans animation, par exemple après une rotation de l'écran. */
    fun settle(state: MapUiState) {
        state.districts.forEach { district ->
            InkKind.entries.filter { it.isPresentIn(state.stateOf(district)) }.forEach { kind ->
                inks[InkId(district.id, kind)] = Ink(district, district.label, initialFraction = 1f)
            }
        }
    }

    /** Sans effet si l'encre du quartier va déjà vers cet état. */
    fun animate(touch: DistrictTouch) {
        InkKind.entries.forEach { kind ->
            val id = InkId(touch.district.id, kind)
            val isPresent = kind.isPresentIn(touch.state)
            val ink = inks[id]
            when {
                isPresent && ink == null -> start(id, Ink(touch.district, touch.point), isPresent)
                ink != null && isPresent != ink.isWanted -> start(id, ink, isPresent)
            }
        }
    }

    private fun start(id: InkId, ink: Ink, isPresent: Boolean) {
        inks[id] = ink
        ink.isWanted = isPresent
        ink.job?.cancel()
        val isHidden = id.kind == InkKind.HATCHED && inks[id.copy(kind = InkKind.FULL)]?.isSettled == true
        ink.job = scope.launch {
            // Des hachures cachées sous l'aplat disparaissent d'un coup, sinon elles le suivraient dans son retrait.
            if (isPresent || !isHidden) ink.flowTo(isPresent)
            if (!isPresent) inks.remove(id)
        }
    }

    private fun settledInks() = inks.filterValues { it.isSettled }.map { (id, ink) ->
        SettledInk(ink.district, id.kind)
    }

    private fun movingInks() = inks.filterValues { it.isMoving }.map { (id, ink) ->
        MovingInk(ink.shape, id.kind, ink.fraction.value)
    }
}

private class Ink(val district: District, origin: GeoPoint, initialFraction: Float = 0f) {
    val shape = InkShape(district, origin)
    val fraction = Animatable(initialFraction, visibilityThreshold = 0.002f)
    var isSettled by mutableStateOf(initialFraction == 1f)
    var isMoving by mutableStateOf(false)
    var isWanted = initialFraction == 1f
    var job: Job? = null

    // MapLibre met les deux couches à jour séparément : elles se recouvrent un instant pour éviter un clignotement.
    suspend fun flowTo(isPresent: Boolean) {
        isMoving = true
        if (isSettled) {
            delay(LAYER_OVERLAP_MILLIS)
            isSettled = false
        }
        fraction.animateTo(if (isPresent) 1f else 0f, if (isPresent) SpreadSpring else WithdrawSpring)
        isSettled = isPresent
        delay(LAYER_OVERLAP_MILLIS)
        isMoving = false
    }
}

private fun InkKind.isPresentIn(state: DistrictState): Boolean = when (this) {
    // Sur place, les hachures restent sous l'aplat : l'encre pleine les recouvre au lieu de les effacer.
    InkKind.HATCHED -> state != DistrictState.EMPTY

    InkKind.FULL -> state == DistrictState.ON_SITE
}

private const val LAYER_OVERLAP_MILLIS = 80L

// Sans rebond : l'encre part vite, ralentit en s'étalant et se retire un peu plus vite qu'elle n'arrive.
private val SpreadSpring = spring(Spring.DampingRatioNoBouncy, stiffness = 60f, visibilityThreshold = 0.002f)
private val WithdrawSpring = spring(Spring.DampingRatioNoBouncy, stiffness = 110f, visibilityThreshold = 0.002f)
