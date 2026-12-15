package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val currentUser = runCatching {
        if (com.google.firebase.FirebaseApp.getApps(com.google.firebase.FirebaseApp.getInstance().applicationContext).isNotEmpty()) {
            Firebase.auth.currentUser
        } else null
    }.getOrNull()
    val causes = generateSequence(exception) { it.cause }
    val firestoreException = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    val rootError = firestoreException
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("code", firestoreException?.code?.name ?: rootError.javaClass.simpleName)
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", JSONObject().apply {
            put("userId", currentUser?.uid)
            put("email", currentUser?.email)
            put("emailVerified", currentUser?.isEmailVerified)
            put("isAnonymous", currentUser?.isAnonymous)
            put("tenantId", currentUser?.tenantId)
            val providerArray = JSONArray()
            currentUser?.providerData?.forEach { profile ->
                providerArray.put(JSONObject().apply {
                    put("providerId", profile.providerId)
                    put("displayName", profile.displayName)
                    put("email", profile.email)
                    put("photoUrl", profile.photoUrl?.toString())
                })
            }
            put("providerInfo", providerArray)
        })
    }

    val jsonString = errorInfoJson.toString()
    Log.e("KchatFirestoreError", "Firestore Error: $jsonString")
    return jsonString
}
