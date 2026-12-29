package mg.beef.app.core.data.api

/** Appels décrits dans `backend/openapi.yaml` pour le compte, la bande et la réception. */
class BeefApi(private val client: ApiClient) {
    suspend fun signIn(idToken: String): ApiResult<SessionPayload> {
        val body = BeefJson.encodeToString(GoogleSignInPayload(idToken))
        return client.send(client.request("auth/google").post(body.toJsonBody())) { BeefJson.decodeFromString(it) }
    }

    suspend fun closeSession(token: String): ApiResult<Unit> =
        client.send(client.request("auth/session").delete(), token) { }

    /** [newToken] sert pendant la connexion, avant que la session ne soit gardée. */
    suspend fun currentCrew(newToken: String? = null): ApiResult<CrewPayload> {
        val request = client.request("crews/current")
        return if (newToken == null) {
            client.sendSignedIn(request, ::readCrew)
        } else {
            client.send(request, newToken, ::readCrew)
        }
    }

    suspend fun createCrew(crew: NewCrewPayload): ApiResult<CrewPayload> =
        client.sendSignedIn(client.request("crews").post(BeefJson.encodeToString(crew).toJsonBody()), ::readCrew)

    suspend fun joinCrew(code: String): ApiResult<CrewPayload> {
        val body = BeefJson.encodeToString(InviteCodePayload(code))
        return client.sendSignedIn(client.request("crews/join").post(body.toJsonBody()), ::readCrew)
    }

    suspend fun renameCrew(name: String): ApiResult<CrewPayload> {
        val body = BeefJson.encodeToString(NamePayload(name))
        return client.sendSignedIn(client.request("crews/current").patch(body.toJsonBody()), ::readCrew)
    }

    suspend fun removeCrewMember(memberId: String): ApiResult<Unit> =
        client.sendSignedIn(client.request("crews/current/members/$memberId").delete()) { }

    /** Rejouable : partir deux fois donne le même résultat. */
    suspend fun leaveCrew(): ApiResult<Unit> =
        client.sendSignedIn(client.request("crews/current/membership").delete()) { }

    /** Rejouée après une suppression réussie, la demande répond que la session n'existe plus. */
    suspend fun deleteAccount(): ApiResult<Unit> = client.sendSignedIn(client.request("profile").delete()) { }

    suspend fun sync(cursor: String?): ApiResult<SyncPayload> =
        client.sendSignedIn(client.request("sync") { cursor?.let { addQueryParameter("cursor", it) } }) {
            BeefJson.decodeFromString(it)
        }
}

private fun readCrew(json: String): CrewPayload = BeefJson.decodeFromString<Envelope<CrewPayload>>(json).data
