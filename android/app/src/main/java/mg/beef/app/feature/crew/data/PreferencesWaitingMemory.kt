package mg.beef.app.feature.crew.data

import android.content.Context
import androidx.core.content.edit
import mg.beef.app.feature.crew.domain.WaitingMemory

private const val WAITED_KEY = "waited_crew"
private const val EXPLORED_KEY = "explored_crew"

class PreferencesWaitingMemory(context: Context) : WaitingMemory {
    private val preferences = context.getSharedPreferences("waiting", Context.MODE_PRIVATE)

    override var waitedCrewId: String?
        get() = preferences.getString(WAITED_KEY, null)
        set(value) = preferences.edit { putString(WAITED_KEY, value) }

    override var exploredCrewId: String?
        get() = preferences.getString(EXPLORED_KEY, null)
        set(value) = preferences.edit { putString(EXPLORED_KEY, value) }
}
