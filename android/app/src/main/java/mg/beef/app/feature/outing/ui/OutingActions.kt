package mg.beef.app.feature.outing.ui

import mg.beef.app.feature.outing.domain.OutingAnswer

class OutingActions(
    val onClose: () -> Unit,
    val onAnswer: (OutingAnswer) -> Unit,
    val onChange: () -> Unit,
    val onCancel: () -> Unit,
    val onRecordMeal: () -> Unit
)
