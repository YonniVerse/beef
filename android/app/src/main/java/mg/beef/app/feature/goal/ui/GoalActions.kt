package mg.beef.app.feature.goal.ui

import mg.beef.app.feature.goal.domain.Goal
import mg.beef.app.feature.goal.domain.GoalPlan

/** [onSave] sans objectif en choisit un nouveau. */
class GoalActions(val onSave: (Goal?, GoalPlan) -> Unit, val onRemove: (Goal) -> Unit)
