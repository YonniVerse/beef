package mg.beef.app.feature.map.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/** Où en est la fiche basse. */
@Stable
class PeekState {
    /** De 0, posée, à 1, sortie par le bas. Lu au dessin seulement. */
    internal val hidden = Animatable(1f)

    /** Hauteur de la fiche entière, en pixels. */
    var height by mutableIntStateOf(0)
        internal set

    /** Part de la fiche posée sur le plan, en pixels. Change à chaque image : à lire au dessin seulement. */
    val visibleHeight: Float get() = height * (1f - hidden.value)
}
