package mg.beef.app.feature.addplace.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.map.ui.CityMap
import mg.beef.app.feature.map.ui.CityMapEvents
import mg.beef.app.feature.map.ui.CityMapOptions
import mg.beef.app.feature.map.ui.MapCamera
import mg.beef.app.feature.place.domain.GeoPoint

/** Le repère reste au centre, c'est le plan qu'on déplace dessous. */
@Composable
fun LocationPicker(camera: MapCamera, start: GeoPoint, found: GeoPoint?, modifier: Modifier = Modifier) {
    // Une position trouvée après coup n'annule pas une correction faite à la main.
    var isPlacedByHand by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(camera.map, found) {
        if (found != null && !isPlacedByHand) camera.jumpTo(found)
    }
    Box(modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(26.dp)), contentAlignment = Alignment.Center) {
        CityMap(
            camera = camera,
            options = remember { CityMapOptions(start, isLayered = true) },
            events = CityMapEvents(onMovedByHand = { isPlacedByHand = true }),
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier
                .size(28.dp)
                .shadow(4.dp, CircleShape)
                .background(ColorPair.BODY.foreground)
                .border(4.dp, ColorPair.BODY.background, CircleShape)
        )
    }
}
