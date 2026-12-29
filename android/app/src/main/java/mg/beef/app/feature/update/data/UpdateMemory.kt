package mg.beef.app.feature.update.data

import android.content.Context
import androidx.core.content.edit

private const val PREFERENCES = "updates"
private const val LAST_CHECKED = "last_checked"
private const val CACHED_MANIFEST = "cached_manifest"
private const val DISMISSED_VERSION = "dismissed_version"
private const val NEWS_SEEN_VERSION = "news_seen_version"

interface UpdateMemory {
    val lastCheckedAt: Long
    val cachedManifest: String?
    val dismissedVersionCode: Int?
    val newsSeenVersionCode: Int?

    fun markChecked(at: Long)
    fun saveManifest(raw: String)
    fun dismiss(versionCode: Int)
    fun markNewsSeen(versionCode: Int)
}

class PreferencesUpdateMemory(context: Context) : UpdateMemory {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    override val lastCheckedAt: Long get() = preferences.getLong(LAST_CHECKED, 0L)
    override val cachedManifest: String? get() = preferences.getString(CACHED_MANIFEST, null)
    override val dismissedVersionCode: Int? get() = preferences.getInt(DISMISSED_VERSION, -1).takeIf { it >= 0 }
    override val newsSeenVersionCode: Int?
        get() = preferences.getInt(NEWS_SEEN_VERSION, -1).takeIf { it >= 0 }

    override fun markChecked(at: Long) = preferences.edit { putLong(LAST_CHECKED, at) }

    override fun saveManifest(raw: String) = preferences.edit { putString(CACHED_MANIFEST, raw) }

    override fun dismiss(versionCode: Int) = preferences.edit { putInt(DISMISSED_VERSION, versionCode) }

    override fun markNewsSeen(versionCode: Int) = preferences.edit { putInt(NEWS_SEEN_VERSION, versionCode) }
}
