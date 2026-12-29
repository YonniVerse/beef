package mg.beef.app.feature.notification

import mg.beef.app.core.data.USER_ID
import mg.beef.app.feature.notification.domain.DeviceScheduler
import mg.beef.app.feature.notification.domain.PushSource
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.domain.Session

fun inCrew(id: String = "c1"): Session.InCrew {
    val members = listOf(CrewMember(USER_ID, "Ana"), CrewMember("u2", "Ben"))
    return Session.InCrew(Crew(id, "Bande", checkNotNull(InviteCode.parse("BEEF2345")), true, members, USER_ID))
}

class FakePushSource : PushSource {
    override val isAvailable = true
    var isReachable = true
    var registerCount = 0
    var unregisterCount = 0

    /** Firebase rend l'identifiant à part, une fois l'enregistrement réussi. */
    var onRegistered: () -> Unit = { }

    override suspend fun register(): Boolean {
        registerCount++
        if (isReachable) onRegistered()
        return isReachable
    }

    override suspend fun unregister() {
        unregisterCount++
    }
}

class CountingDeviceScheduler : DeviceScheduler {
    var isRequested = false

    override fun request() {
        isRequested = true
    }

    override fun cancel() {
        isRequested = false
    }
}
