package mg.beef.app.core.ui

/**
 * Où on en est dans une saisie en plusieurs pages. [number] commence à un. [canStop] : rien ne se perd en partant, la
 * croix reste donc à chaque page.
 */
class PageStep(val number: Int, val count: Int, val canStop: Boolean = false)
