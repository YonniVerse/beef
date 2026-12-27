package mg.beef.app.feature.map.data

import android.content.res.AssetManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import mg.beef.app.feature.map.domain.District

fun interface DistrictRepository {
    suspend fun loadDistricts(): List<District>
}

class AssetDistrictRepository(private val assets: AssetManager, private val ioDispatcher: CoroutineDispatcher) :
    DistrictRepository {
    override suspend fun loadDistricts(): List<District> = withContext(ioDispatcher) {
        parseDistricts(assets.open("districts.geojson").bufferedReader().use { it.readText() })
    }
}
