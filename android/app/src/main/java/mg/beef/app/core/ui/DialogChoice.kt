package mg.beef.app.core.ui

import androidx.annotation.StringRes

class DialogChoice(@get:StringRes val label: Int, val onChoose: () -> Unit)
