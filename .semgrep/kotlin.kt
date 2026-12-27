fun sample(user: User?, token: String) {
    // ruleid: no-sensitive-log
    Log.d("Auth", "token=$token")
    // ok: no-sensitive-log
    Log.d("Sync", "lot envoyé")

    // ruleid: no-double-bang
    val name = user!!.name
    // ok: no-double-bang
    val safeName = user?.name ?: "inconnu"

    // ruleid: no-global-scope
    GlobalScope.launch { sync() }
}
