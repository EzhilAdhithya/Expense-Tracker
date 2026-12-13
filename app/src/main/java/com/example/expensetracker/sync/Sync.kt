package com.example.expensetracker.sync

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.example.expensetracker.data.Budget
import com.example.expensetracker.data.Category
import com.example.expensetracker.data.Goal
import com.example.expensetracker.data.RecurringRule
import com.example.expensetracker.data.Repo
import com.example.expensetracker.data.Snapshot
import com.example.expensetracker.data.SubCategory
import com.example.expensetracker.data.Tenant
import com.example.expensetracker.data.Txn
import com.example.expensetracker.data.Workspace
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Optional cloud sync. The phone database stays the main copy, so everything works offline.
 * Each item is one Firestore document under users/{uid}/items, holding its JSON and updatedAt.
 */
object Sync {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    /** False until app/google-services.json is added. */
    fun configured(ctx: Context) = FirebaseApp.getApps(ctx).isNotEmpty()

    fun user(ctx: Context): FirebaseUser? =
        if (configured(ctx)) FirebaseAuth.getInstance().currentUser else null

    suspend fun signInEmail(email: String, password: String) {
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email.trim(), password).await()
    }

    suspend fun createEmail(email: String, password: String) {
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email.trim(), password).await()
    }

    suspend fun signInGoogle(activity: Activity) {
        val id = activity.resources.getIdentifier("default_web_client_id", "string", activity.packageName)
        require(id != 0) { "Google sign-in is not set up in Firebase yet" }
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(activity.getString(id))
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val cred = CredentialManager.create(activity).getCredential(activity, request).credential
        require(cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            "Unexpected sign-in result"
        }
        val google = GoogleIdTokenCredential.createFrom(cred.data)
        FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)).await()
    }

    fun signOut() = FirebaseAuth.getInstance().signOut()

    private fun items(uid: String) =
        FirebaseFirestore.getInstance().collection("users").document(uid).collection("items")

    private fun flatten(s: Snapshot): List<Triple<String, String, Long>> = buildList {
        s.workspaces.forEach { add(Triple("ws_${it.id}", json.encodeToString(it), it.updatedAt)) }
        s.categories.forEach { add(Triple("cat_${it.id}", json.encodeToString(it), it.updatedAt)) }
        s.subs.forEach { add(Triple("sub_${it.id}", json.encodeToString(it), it.updatedAt)) }
        s.txns.forEach { add(Triple("txn_${it.id}", json.encodeToString(it), it.updatedAt)) }
        s.recurring.forEach { add(Triple("rec_${it.id}", json.encodeToString(it), it.updatedAt)) }
        s.goals.forEach { add(Triple("goal_${it.id}", json.encodeToString(it), it.updatedAt)) }
        s.budgets.forEach { add(Triple("bud_${it.id}", json.encodeToString(it), it.updatedAt)) }
        s.tenants.forEach { add(Triple("ten_${it.id}", json.encodeToString(it), it.updatedAt)) }
    }

    /** Sends local changes since [since], takes remote changes, and returns the time to remember. */
    suspend fun run(ctx: Context, repo: Repo, since: Long): Long {
        val user = user(ctx) ?: error("Not signed in")
        val started = System.currentTimeMillis()
        val from = maxOf(0L, since - 60_000) // a minute of overlap covers clock differences
        val col = items(user.uid)

        // Push
        flatten(repo.snapshotSince(from)).chunked(400).forEach { chunk ->
            val batch = FirebaseFirestore.getInstance().batch()
            chunk.forEach { (docId, body, at) ->
                batch.set(col.document(docId), mapOf("json" to body, "updatedAt" to at))
            }
            batch.commit().await()
        }

        // Pull
        val snap = col.whereGreaterThan("updatedAt", from).get().await()
        val cats = mutableListOf<Category>(); val subs = mutableListOf<SubCategory>()
        val txns = mutableListOf<Txn>(); val recs = mutableListOf<RecurringRule>()
        val goals = mutableListOf<Goal>(); val buds = mutableListOf<Budget>()
        val wss = mutableListOf<Workspace>(); val tens = mutableListOf<Tenant>()
        for (d in snap.documents) {
            val body = d.getString("json") ?: continue
            when (d.id.substringBefore('_')) {
                "ws" -> wss += json.decodeFromString<Workspace>(body)
                "cat" -> cats += json.decodeFromString<Category>(body)
                "sub" -> subs += json.decodeFromString<SubCategory>(body)
                "txn" -> txns += json.decodeFromString<Txn>(body)
                "rec" -> recs += json.decodeFromString<RecurringRule>(body)
                "goal" -> goals += json.decodeFromString<Goal>(body)
                "bud" -> buds += json.decodeFromString<Budget>(body)
                "ten" -> tens += json.decodeFromString<Tenant>(body)
            }
        }
        repo.apply(Snapshot(0, wss, cats, subs, txns, recs, goals, buds, tens))
        return started
    }

    /** Removes the cloud copy and the sign-in. Data on this phone is kept. */
    suspend fun deleteAccount(ctx: Context) {
        val user = user(ctx) ?: return
        val col = items(user.uid)
        while (true) {
            val docs = col.limit(400).get().await().documents
            if (docs.isEmpty()) break
            val batch = FirebaseFirestore.getInstance().batch()
            docs.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
        user.delete().await() // may ask the person to sign in again first
    }
}
