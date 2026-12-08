package com.example.auth

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType { CREATE, UPDATE, DELETE, LIST, GET, WRITE }

fun handleFirestoreError(
    e: Exception,
    operationType: OperationType,
    path: String?
): Nothing {
    val user = Firebase.auth.currentUser
    val errInfo = JSONObject().apply {
        put("error", e.message ?: e.toString())
        put("operationType", operationType.name.lowercase())
        put("path", path ?: JSONObject.NULL)
        put("authInfo", JSONObject().apply {
            put("userId", user?.uid ?: JSONObject.NULL)
            put("phoneNumber", user?.phoneNumber ?: JSONObject.NULL)
            put("email", user?.email ?: JSONObject.NULL)
            put("providerInfo", JSONArray().apply {
                user?.providerData?.forEach { p ->
                    put(JSONObject().apply {
                        put("providerId", p.providerId)
                        put("displayName", p.displayName ?: JSONObject.NULL)
                        put("email", p.email ?: JSONObject.NULL)
                    })
                }
            })
        })
    }
    Log.e("FirestoreError", errInfo.toString(), e)
    throw e
}
