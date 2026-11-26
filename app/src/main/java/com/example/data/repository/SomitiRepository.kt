package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Depositor
import com.example.data.model.Installment
import com.example.data.model.Loan
import com.example.data.model.Member
import com.example.data.model.SocietyTransaction
import com.example.data.model.SomitiConstants
import com.example.data.model.StaffUser
import com.example.data.model.UserProfile
import com.example.util.BanglaFormatters
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SomitiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    companion object {
        fun createConfiguredFirestore(appContext: Context): FirebaseFirestore {
            val databaseId = appContext.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(databaseId)
            try {
                firestore.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                }
            } catch (_: IllegalStateException) {
                // Firestore instance already started with settings; ignore
            }
            return firestore
        }

        fun observeNetworkConnectivity(context: Context): Flow<Boolean> = callbackFlow {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            if (cm == null) {
                trySend(true)
                awaitClose { }
                return@callbackFlow
            }

            fun checkConnected(): Boolean {
                val network = cm.activeNetwork ?: return false
                val caps = cm.getNetworkCapabilities(network) ?: return false
                return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }

            trySend(checkConnected())

            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    trySend(true)
                }

                override fun onLost(network: Network) {
                    trySend(checkConnected())
                }

                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    trySend(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
                }
            }

            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
            awaitClose {
                try {
                    cm.unregisterNetworkCallback(callback)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারী Google দিয়ে সাইন ইন করা নেই।")
    }

    private fun userDoc(uid: String): DocumentReference =
        db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        userDoc(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                handleStreamError(error, OperationType.GET, path, userId)
            }
            .collect { emit(it) }
    }

    fun observeStaffUsers(userId: String): Flow<List<StaffUser>> = flow {
        val path = "users/$userId/staffUsers"
        userDoc(userId).collection("staffUsers")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(StaffUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
            }
            .collect { emit(it) }
    }

    fun observeMembers(userId: String): Flow<List<Member>> = flow {
        val path = "users/$userId/members"
        userDoc(userId).collection("members")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Member::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
            }
            .collect { emit(it) }
    }

    fun observeDepositors(userId: String): Flow<List<Depositor>> = flow {
        val path = "users/$userId/depositors"
        userDoc(userId).collection("depositors")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Depositor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
            }
            .collect { emit(it) }
    }

    fun observeTransactions(userId: String): Flow<List<SocietyTransaction>> = flow {
        val path = "users/$userId/transactions"
        userDoc(userId).collection("transactions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(SocietyTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
            }
            .collect { emit(it) }
    }

    fun observeLoans(userId: String): Flow<List<Loan>> = flow {
        val path = "users/$userId/loans"
        userDoc(userId).collection("loans")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Loan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
            }
            .collect { emit(it) }
    }

    fun observeInstallments(userId: String): Flow<List<Installment>> = flow {
        val path = "users/$userId/installments"
        userDoc(userId).collection("installments")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Installment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, userId)
            }
            .collect { emit(it) }
    }

    private fun handleStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String,
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    suspend fun ensureUserProfile(displayName: String?, email: String?): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName?.trim()?.take(100).orEmpty().ifBlank { "সমিতি অ্যাডমিন" }
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "societyName" to SomitiConstants.SOCIETY_NAME,
                    "activeRole" to SomitiConstants.ROLE_ADMIN,
                    "societyAddress" to "",
                    "societyPhone" to "",
                    "defaultLoanProfitPercent" to 10.0,
                    "activeOperatorId" to "",
                    "activeOperatorName" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                val safeEmail = email?.trim()?.take(160)
                if (!safeEmail.isNullOrBlank()) {
                    payload["email"] = safeEmail
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateActiveRole(role: String): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            require(role == SomitiConstants.ROLE_ADMIN || role == SomitiConstants.ROLE_COLLECTOR) {
                "Invalid role"
            }
            docPath = "users/$uid"
            userDoc(uid).update(
                mapOf(
                    "activeRole" to role,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSocietySettings(
        displayName: String,
        societyName: String,
        societyAddress: String,
        societyPhone: String,
        defaultLoanProfitPercent: Double,
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val safeDisplay = displayName.trim().take(100)
            val safeSociety = societyName.trim().take(120)
            val safeAddress = societyAddress.trim().take(250)
            val safePhone = societyPhone.trim().take(30)
            val safeProfit = defaultLoanProfitPercent.coerceIn(0.0, 100.0)

            require(safeDisplay.isNotEmpty() && safeSociety.isNotEmpty()) {
                "অপারেটরের নাম ও সমিতির নাম আবশ্যক।"
            }

            userDoc(uid).update(
                mapOf(
                    "displayName" to safeDisplay,
                    "societyName" to safeSociety,
                    "societyAddress" to safeAddress,
                    "societyPhone" to safePhone,
                    "defaultLoanProfitPercent" to safeProfit,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun switchActiveOperator(
        operatorId: String,
        operatorName: String,
        role: String,
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val safeRole = if (role == SomitiConstants.ROLE_COLLECTOR) SomitiConstants.ROLE_COLLECTOR else SomitiConstants.ROLE_ADMIN
            docPath = "users/$uid"
            userDoc(uid).update(
                mapOf(
                    "activeOperatorId" to operatorId.trim().take(128),
                    "activeOperatorName" to operatorName.trim().take(100),
                    "activeRole" to safeRole,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveStaffUser(
        editId: String?,
        fullName: String,
        identifier: String,
        phone: String,
        designation: String,
        role: String,
        status: String,
        notes: String,
        createdByName: String,
    ): Result<Unit> {
        val docId = editId?.takeIf { it.isNotBlank() } ?: BanglaFormatters.generateReadableId("USR")
        var docPath = "users/unknown/staffUsers/$docId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/staffUsers/$docId"
            val safeName = fullName.trim().take(100)
            val safeIdentifier = identifier.trim().take(120)
            val safePhone = phone.trim().take(30)
            val safeDesignation = designation.trim().take(100)
            val safeRole = if (role == SomitiConstants.ROLE_ADMIN) SomitiConstants.ROLE_ADMIN else SomitiConstants.ROLE_COLLECTOR
            val safeStatus = if (status == SomitiConstants.STATUS_INACTIVE) SomitiConstants.STATUS_INACTIVE else SomitiConstants.STATUS_ACTIVE
            val safeNotes = notes.trim().take(250)

            require(safeName.isNotEmpty() && safeIdentifier.isNotEmpty()) {
                "ইউজারের নাম এবং ইমেইল বা ইউজার আইডি আবশ্যক।"
            }

            val ref = userDoc(uid).collection("staffUsers").document(docId)
            if (editId.isNullOrBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to safeName,
                    "identifier" to safeIdentifier,
                    "phone" to safePhone,
                    "designation" to safeDesignation,
                    "role" to safeRole,
                    "status" to safeStatus,
                    "notes" to safeNotes,
                    "createdByName" to createdByName.trim().take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            } else {
                val updates = mapOf(
                    "fullName" to safeName,
                    "identifier" to safeIdentifier,
                    "phone" to safePhone,
                    "designation" to safeDesignation,
                    "role" to safeRole,
                    "status" to safeStatus,
                    "notes" to safeNotes,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (editId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStaffUser(staffId: String): Result<Unit> {
        var docPath = "users/unknown/staffUsers/$staffId"
        return try {
            val uid = requireUserId()
            require(staffId.isNotBlank())
            docPath = "users/$uid/staffUsers/$staffId"
            userDoc(uid).collection("staffUsers").document(staffId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveMember(
        editId: String?,
        name: String,
        phone: String,
        joinDate: String,
        address: String,
        admissionFee: Double,
        status: String,
        createdByName: String,
    ): Result<Unit> {
        val docId = editId?.takeIf { it.isNotBlank() } ?: BanglaFormatters.generateReadableId("MEM")
        var docPath = "users/unknown/members/$docId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/members/$docId"
            val trimmedName = name.trim().take(100)
            val trimmedPhone = phone.trim().take(30)
            val trimmedDate = joinDate.trim().ifBlank { BanglaFormatters.todayIsoDate() }.take(20)
            val trimmedAddress = address.trim().take(250)
            val safeFee = admissionFee.coerceAtLeast(0.0)
            val safeStatus = if (status == SomitiConstants.STATUS_INACTIVE) SomitiConstants.STATUS_INACTIVE else SomitiConstants.STATUS_ACTIVE

            require(trimmedName.isNotEmpty() && trimmedPhone.isNotEmpty() && trimmedAddress.isNotEmpty()) {
                "নাম, মোবাইল ও ঠিকানা আবশ্যক।"
            }

            val ref = userDoc(uid).collection("members").document(docId)
            if (editId.isNullOrBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to trimmedName,
                    "phone" to trimmedPhone,
                    "joinDate" to trimmedDate,
                    "address" to trimmedAddress,
                    "admissionFee" to safeFee,
                    "status" to safeStatus,
                    "createdByName" to createdByName.trim().take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            } else {
                val updates = mapOf(
                    "name" to trimmedName,
                    "phone" to trimmedPhone,
                    "joinDate" to trimmedDate,
                    "address" to trimmedAddress,
                    "admissionFee" to safeFee,
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (editId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(memberId: String): Result<Unit> {
        var docPath = "users/unknown/members/$memberId"
        return try {
            val uid = requireUserId()
            require(memberId.isNotBlank())
            docPath = "users/$uid/members/$memberId"
            userDoc(uid).collection("members").document(memberId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveDepositor(
        editId: String?,
        name: String,
        managementRole: String,
        phone: String,
        startDate: String,
        address: String,
        initialDeposit: Double,
        status: String,
        createdByName: String,
    ): Result<Unit> {
        val docId = editId?.takeIf { it.isNotBlank() } ?: BanglaFormatters.generateReadableId("DEP")
        var docPath = "users/unknown/depositors/$docId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/depositors/$docId"
            val trimmedName = name.trim().take(100)
            val trimmedRole = managementRole.trim().ifBlank { "পরিচালক ও আমানতকারী" }.take(100)
            val trimmedPhone = phone.trim().take(30)
            val trimmedDate = startDate.trim().ifBlank { BanglaFormatters.todayIsoDate() }.take(20)
            val trimmedAddress = address.trim().take(250)
            val safeDeposit = initialDeposit.coerceAtLeast(0.0)
            val safeStatus = if (status == SomitiConstants.STATUS_INACTIVE) SomitiConstants.STATUS_INACTIVE else SomitiConstants.STATUS_ACTIVE

            require(trimmedName.isNotEmpty() && trimmedPhone.isNotEmpty() && trimmedAddress.isNotEmpty()) {
                "নাম, মোবাইল ও ঠিকানা আবশ্যক।"
            }

            val depRef = userDoc(uid).collection("depositors").document(docId)
            if (editId.isNullOrBlank()) {
                val batch = db.batch()
                val depPayload = mapOf(
                    "userId" to uid,
                    "name" to trimmedName,
                    "managementRole" to trimmedRole,
                    "phone" to trimmedPhone,
                    "startDate" to trimmedDate,
                    "address" to trimmedAddress,
                    "initialDeposit" to safeDeposit,
                    "status" to safeStatus,
                    "createdByName" to createdByName.trim().take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(depRef, depPayload)

                if (safeDeposit > 0.0) {
                    val txnId = BanglaFormatters.generateReadableId("TXN")
                    val txnRef = userDoc(uid).collection("transactions").document(txnId)
                    val txnPayload = mapOf(
                        "userId" to uid,
                        "personId" to docId,
                        "personName" to trimmedName,
                        "personKind" to SomitiConstants.KIND_DEPOSITOR,
                        "type" to SomitiConstants.TXN_JOMA,
                        "expenseCategory" to "",
                        "date" to trimmedDate,
                        "amount" to safeDeposit,
                        "note" to "শুরুর আমানত ($trimmedRole)".take(300),
                        "initialDepositEntry" to true,
                        "createdByName" to createdByName.trim().take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    batch.set(txnRef, txnPayload)
                }
                batch.commit().await()
            } else {
                val updates = mapOf(
                    "name" to trimmedName,
                    "managementRole" to trimmedRole,
                    "phone" to trimmedPhone,
                    "startDate" to trimmedDate,
                    "address" to trimmedAddress,
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                depRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (editId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDepositor(depositorId: String): Result<Unit> {
        var docPath = "users/unknown/depositors/$depositorId"
        return try {
            val uid = requireUserId()
            require(depositorId.isNotBlank())
            docPath = "users/$uid/depositors/$depositorId"
            userDoc(uid).collection("depositors").document(depositorId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTransaction(
        editId: String?,
        personId: String,
        personName: String,
        personKind: String,
        type: String,
        expenseCategory: String,
        date: String,
        amount: Double,
        note: String,
        createdByName: String,
    ): Result<Unit> {
        val docId = editId?.takeIf { it.isNotBlank() } ?: BanglaFormatters.generateReadableId("TXN")
        var docPath = "users/unknown/transactions/$docId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/transactions/$docId"
            val safeKind = if (personKind == SomitiConstants.KIND_MEMBER) SomitiConstants.KIND_MEMBER else SomitiConstants.KIND_DEPOSITOR
            val safeType = if (type == SomitiConstants.TXN_KHOROCH) SomitiConstants.TXN_KHOROCH else SomitiConstants.TXN_JOMA
            val safeCategory = if (safeType == SomitiConstants.TXN_KHOROCH) {
                expenseCategory.trim().ifBlank { SomitiConstants.EXPENSE_CATEGORIES.first() }.take(100)
            } else {
                ""
            }
            val safeDate = date.trim().ifBlank { BanglaFormatters.todayIsoDate() }.take(20)
            val safePersonName = personName.trim().ifBlank { "সদস্য/আমানতকারী" }.take(100)
            val safeNote = note.trim().take(300)

            require(personId.isNotBlank()) { "ব্যক্তি নির্বাচন করুন।" }
            require(amount > 0.0) { "পরিমাণ ০-এর বেশি হতে হবে।" }

            val ref = userDoc(uid).collection("transactions").document(docId)
            if (editId.isNullOrBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "personId" to personId.trim().take(128),
                    "personName" to safePersonName,
                    "personKind" to safeKind,
                    "type" to safeType,
                    "expenseCategory" to safeCategory,
                    "date" to safeDate,
                    "amount" to amount,
                    "note" to safeNote,
                    "initialDepositEntry" to false,
                    "createdByName" to createdByName.trim().take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.set(payload).await()
            } else {
                val updates = mapOf(
                    "personId" to personId.trim().take(128),
                    "personName" to safePersonName,
                    "personKind" to safeKind,
                    "type" to safeType,
                    "expenseCategory" to safeCategory,
                    "date" to safeDate,
                    "amount" to amount,
                    "note" to safeNote,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (editId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(txnId: String): Result<Unit> {
        var docPath = "users/unknown/transactions/$txnId"
        return try {
            val uid = requireUserId()
            require(txnId.isNotBlank())
            docPath = "users/$uid/transactions/$txnId"
            userDoc(uid).collection("transactions").document(txnId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createLoan(
        memberId: String,
        memberName: String,
        issueDate: String,
        principal: Double,
        totalPayable: Double,
        createdByName: String,
    ): Result<Unit> {
        val docId = BanglaFormatters.generateReadableId("LN")
        var docPath = "users/unknown/loans/$docId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/loans/$docId"
            require(memberId.isNotBlank()) { "ঋণগ্রহীতা সদস্য নির্বাচন করুন।" }
            require(principal > 0.0 && totalPayable >= principal) {
                "সঠিক মূল ঋণ এবং মোট পরিশোধযোগ্য টাকা দিন।"
            }

            val payload = mapOf(
                "userId" to uid,
                "personId" to memberId.trim().take(128),
                "personName" to memberName.trim().ifBlank { "সদস্য" }.take(100),
                "issueDate" to issueDate.trim().ifBlank { BanglaFormatters.todayIsoDate() }.take(20),
                "principal" to principal,
                "totalPayable" to totalPayable,
                "status" to SomitiConstants.LOAN_ONGOING,
                "createdByName" to createdByName.trim().take(100),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            userDoc(uid).collection("loans").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLoan(loanId: String, associatedInstallmentIds: List<String>): Result<Unit> {
        var docPath = "users/unknown/loans/$loanId"
        return try {
            val uid = requireUserId()
            require(loanId.isNotBlank())
            docPath = "users/$uid/loans/$loanId"
            val batch = db.batch()
            batch.delete(userDoc(uid).collection("loans").document(loanId))
            associatedInstallmentIds.forEach { instId ->
                if (instId.isNotBlank()) {
                    batch.delete(userDoc(uid).collection("installments").document(instId))
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun collectInstallment(
        loan: Loan,
        currentRemainingDue: Double,
        amount: Double,
        date: String,
        createdByName: String,
    ): Result<Unit> {
        val instId = BanglaFormatters.generateReadableId("INS")
        var docPath = "users/unknown/installments/$instId"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/installments/$instId"
            require(amount > 0.0) { "কিস্তির পরিমাণ ০-এর বেশি হতে হবে।" }
            require(amount <= currentRemainingDue + 0.001) { "কিস্তির টাকা অবশিষ্ট বকেয়ার চেয়ে বেশি হতে পারবে না।" }

            val newRemaining = (currentRemainingDue - amount).coerceAtLeast(0.0)
            val newStatus = if (newRemaining <= 0.0) SomitiConstants.LOAN_PAID else SomitiConstants.LOAN_ONGOING

            val batch = db.batch()
            val instRef = userDoc(uid).collection("installments").document(instId)
            batch.set(
                instRef,
                mapOf(
                    "userId" to uid,
                    "loanId" to loan.id,
                    "personId" to loan.personId,
                    "personName" to loan.personName.ifBlank { "সদস্য" }.take(100),
                    "date" to date.trim().ifBlank { BanglaFormatters.todayIsoDate() }.take(20),
                    "amount" to amount,
                    "createdByName" to createdByName.trim().take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val loanRef = userDoc(uid).collection("loans").document(loan.id)
            batch.update(
                loanRef,
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteInstallment(
        installment: Installment,
        loan: Loan?,
        remainingAfterDelete: Double,
    ): Result<Unit> {
        var docPath = "users/unknown/installments/${installment.id}"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid/installments/${installment.id}"
            val batch = db.batch()
            batch.delete(userDoc(uid).collection("installments").document(installment.id))
            if (loan != null) {
                val newStatus = if (remainingAfterDelete <= 0.0) SomitiConstants.LOAN_PAID else SomitiConstants.LOAN_ONGOING
                batch.update(
                    userDoc(uid).collection("loans").document(loan.id),
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun importJsonBackup(parsed: BanglaFormatters.ParsedBackup): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val root = userDoc(uid)

            // Phase 1: Members and Depositors
            val phase1Ops = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()
            parsed.members.forEach { m ->
                phase1Ops.add(
                    root.collection("members").document(m.id) to mapOf(
                        "userId" to uid,
                        "name" to m.name.ifBlank { "সদস্য" }.take(100),
                        "phone" to m.phone.ifBlank { "000" }.take(30),
                        "joinDate" to m.joinDate.take(20),
                        "address" to m.address.take(250),
                        "admissionFee" to m.admissionFee.coerceAtLeast(0.0),
                        "status" to m.status,
                        "createdByName" to m.createdByName.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            parsed.depositors.forEach { d ->
                phase1Ops.add(
                    root.collection("depositors").document(d.id) to mapOf(
                        "userId" to uid,
                        "name" to d.name.ifBlank { "আমানতকারী" }.take(100),
                        "managementRole" to d.managementRole.take(100),
                        "phone" to d.phone.ifBlank { "000" }.take(30),
                        "startDate" to d.startDate.take(20),
                        "address" to d.address.take(250),
                        "initialDeposit" to d.initialDeposit.coerceAtLeast(0.0),
                        "status" to d.status,
                        "createdByName" to d.createdByName.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            commitSetChunks(phase1Ops)

            // Phase 2: Transactions and Loans (depend on Members/Depositors)
            val phase2Ops = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()
            parsed.transactions.forEach { t ->
                phase2Ops.add(
                    root.collection("transactions").document(t.id) to mapOf(
                        "userId" to uid,
                        "personId" to t.personId.take(128),
                        "personName" to t.personName.take(100),
                        "personKind" to t.personKind,
                        "type" to t.type,
                        "expenseCategory" to t.expenseCategory.take(100),
                        "date" to t.date.take(20),
                        "amount" to t.amount.coerceAtLeast(1.0),
                        "note" to t.note.take(300),
                        "initialDepositEntry" to t.initialDepositEntry,
                        "createdByName" to t.createdByName.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            parsed.loans.forEach { l ->
                phase2Ops.add(
                    root.collection("loans").document(l.id) to mapOf(
                        "userId" to uid,
                        "personId" to l.personId.take(128),
                        "personName" to l.personName.take(100),
                        "issueDate" to l.issueDate.take(20),
                        "principal" to l.principal.coerceAtLeast(1.0),
                        "totalPayable" to l.totalPayable.coerceAtLeast(l.principal),
                        "status" to l.status,
                        "createdByName" to l.createdByName.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            commitSetChunks(phase2Ops)

            // Phase 3: Installments (depend on Loans)
            val phase3Ops = parsed.installments.map { i ->
                root.collection("installments").document(i.id) to mapOf(
                    "userId" to uid,
                    "loanId" to i.loanId.take(128),
                    "personId" to i.personId.take(128),
                    "personName" to i.personName.take(100),
                    "date" to i.date.take(20),
                    "amount" to i.amount.coerceAtLeast(1.0),
                    "createdByName" to i.createdByName.take(100),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            }
            commitSetChunks(phase3Ops)

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun commitSetChunks(ops: List<Pair<DocumentReference, Map<String, Any>>>) {
        ops.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { (ref, data) -> batch.set(ref, data) }
            batch.commit().await()
        }
    }

    suspend fun resetSocietyLedger(
        memberIds: List<String>,
        depositorIds: List<String>,
        txnIds: List<String>,
        loanIds: List<String>,
        installmentIds: List<String>,
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            docPath = "users/$uid"
            val root = userDoc(uid)
            val refs = buildList {
                installmentIds.forEach { add(root.collection("installments").document(it)) }
                loanIds.forEach { add(root.collection("loans").document(it)) }
                txnIds.forEach { add(root.collection("transactions").document(it)) }
                depositorIds.forEach { add(root.collection("depositors").document(it)) }
                memberIds.forEach { add(root.collection("members").document(it)) }
            }
            refs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncPendingWrites(): Result<Unit> {
        return try {
            requireUserId()
            db.waitForPendingWrites().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
