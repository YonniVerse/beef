package mg.beef.app.feature.map.domain

enum class DistrictState {
    EMPTY,
    DELIVERY,
    ON_SITE
    ;

    fun next(): DistrictState = when (this) {
        EMPTY -> DELIVERY
        DELIVERY -> ON_SITE
        ON_SITE -> EMPTY
    }
}
