package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object SomitiConstants {
    const val SOCIETY_NAME = "পিবিএস সমবায় সমিতি"
    const val ROLE_ADMIN = "Admin"
    const val ROLE_COLLECTOR = "Collector"

    const val STATUS_ACTIVE = "সক্রিয়"
    const val STATUS_INACTIVE = "নিষ্ক্রিয়"

    const val TXN_JOMA = "জমা"
    const val TXN_KHOROCH = "খরচ"

    const val KIND_DEPOSITOR = "Depositor"
    const val KIND_MEMBER = "Member"

    const val LOAN_ONGOING = "Ongoing"
    const val LOAN_PAID = "Paid"

    val EXPENSE_CATEGORIES = listOf(
        "অফিস ভাড়া ও ইউটিলিটি",
        "বেতন ও ভাতা",
        "স্টেশনারি ও ছাপা",
        "আপ্যায়ন ও মিটিং",
        "আসবাবপত্র ও মেরামত",
        "সঞ্চয়/আমানত উত্তোলন",
        "মুনাফা/লভ্যাংশ প্রদান",
        "বিবিধ ও কল্যাণ তহবিল",
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val societyName: String = SomitiConstants.SOCIETY_NAME,
    val activeRole: String = SomitiConstants.ROLE_ADMIN,
    val societyAddress: String = "",
    val societyPhone: String = "",
    val defaultLoanProfitPercent: Double = 10.0,
    val activeOperatorId: String = "",
    val activeOperatorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StaffUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val identifier: String = "",
    val phone: String = "",
    val designation: String = "",
    val role: String = SomitiConstants.ROLE_COLLECTOR,
    val status: String = SomitiConstants.STATUS_ACTIVE,
    val notes: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Member(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val joinDate: String = "",
    val address: String = "",
    val admissionFee: Double = 0.0,
    val status: String = SomitiConstants.STATUS_ACTIVE,
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Depositor(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val managementRole: String = "পরিচালক ও আমানতকারী",
    val phone: String = "",
    val startDate: String = "",
    val address: String = "",
    val initialDeposit: Double = 0.0,
    val status: String = SomitiConstants.STATUS_ACTIVE,
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SocietyTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val personId: String = "",
    val personName: String = "",
    val personKind: String = SomitiConstants.KIND_DEPOSITOR,
    val type: String = SomitiConstants.TXN_JOMA,
    val expenseCategory: String = "",
    val date: String = "",
    val amount: Double = 0.0,
    val note: String = "",
    val initialDepositEntry: Boolean = false,
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Loan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val personId: String = "",
    val personName: String = "",
    val issueDate: String = "",
    val principal: Double = 0.0,
    val totalPayable: Double = 0.0,
    val status: String = SomitiConstants.LOAN_ONGOING,
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Installment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val loanId: String = "",
    val personId: String = "",
    val personName: String = "",
    val date: String = "",
    val amount: Double = 0.0,
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class SocietySummary(
    val totalMembers: Int = 0,
    val totalDepositors: Int = 0,
    val totalAdmissionFees: Double = 0.0,
    val totalInitialDeposits: Double = 0.0,
    val totalJoma: Double = 0.0,
    val totalKhoroch: Double = 0.0,
    val totalDepositsWithAdmissionFee: Double = 0.0,
    val totalDueLoans: Double = 0.0,
    val netFundsAfterLoan: Double = 0.0,
    val totalInstallmentsCollected: Double = 0.0,
)
