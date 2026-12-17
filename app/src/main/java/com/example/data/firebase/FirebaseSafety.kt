package com.example.data.firebase

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

fun safeFirebaseAuth(context: Context? = null): FirebaseAuth? {
    return try {
        if (context != null && FirebaseApp.getApps(context.applicationContext).isEmpty()) {
            return null
        }
        FirebaseApp.getInstance()
        Firebase.auth
    } catch (_: IllegalStateException) {
        null
    }
}

fun safeFirestore(context: Context): FirebaseFirestore? {
    return try {
        val appContext = context.applicationContext
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            return null
        }
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    } catch (_: Exception) {
        null
    }
}
