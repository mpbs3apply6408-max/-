package com.example.data.firebase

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

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = Firebase.auth.currentUser
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun friendlyErrorMessage(exception: Throwable): String {
    val causes = generateSequence(exception) { it.cause }
    val firestoreException = causes.firstOrNull { it is FirebaseFirestoreException } as? FirebaseFirestoreException
    if (firestoreException != null) {
        return when (firestoreException.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "অনুমতি ত্রুটি: এই কাজটি করার অনুমতি নেই বা তথ্য সঠিক নয়।"
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "সার্ভারের সাথে সংযোগ নেই — অফলাইনে সংরক্ষিত হয়েছে, অনলাইনে এলে সিঙ্ক হবে।"
            FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                "দৈনিক ফ্রি কোটা শেষ হয়েছে। আগামীকাল পুনরায় রিসেট হবে।"
            else -> firestoreException.localizedMessage ?: "ডেটাবেস সমস্যা হয়েছে।"
        }
    }
    return exception.localizedMessage ?: "অপ্রত্যাশিত ত্রুটি ঘটেছে।"
}
