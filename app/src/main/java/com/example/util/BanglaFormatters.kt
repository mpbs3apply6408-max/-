package com.example.util

import com.example.data.model.Depositor
import com.example.data.model.Installment
import com.example.data.model.Loan
import com.example.data.model.Member
import com.example.data.model.SocietySummary
import com.example.data.model.SocietyTransaction
import com.example.data.model.SomitiConstants
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong
import kotlin.random.Random

object BanglaFormatters {
    private val banglaDigits = mapOf(
        '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
        '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
    )

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(banglaDigits[ch] ?: ch)
        }
        return sb.toString()
    }

    fun formatMoney(amount: Double): String {
        val rounded = (amount * 100.0).roundToLong() / 100.0
        val nf = NumberFormat.getNumberInstance(Locale("en", "IN"))
        nf.maximumFractionDigits = if (rounded % 1.0 == 0.0) 0 else 2
        return "৳ ${toBanglaDigits(nf.format(rounded))}"
    }

    fun formatCount(count: Int): String {
        val nf = NumberFormat.getIntegerInstance(Locale("en", "IN"))
        return toBanglaDigits(nf.format(count))
    }

    fun todayIsoDate(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    fun todayBanglaDisplay(): String {
        val locale = Locale("bn", "BD")
        val fmt = SimpleDateFormat("EEEE, d MMMM yyyy", locale)
        return "আজ: ${toBanglaDigits(fmt.format(Date()))}"
    }

    fun currentTimeBangla(): String {
        val fmt = SimpleDateFormat("hh:mm:ss a", Locale("bn", "BD"))
        return toBanglaDigits(fmt.format(Date()))
    }

    fun generateReadableId(prefix: String): String {
        val stamp = System.currentTimeMillis().toString(36).uppercase(Locale.US).takeLast(5)
        val rand = Random.nextInt(100, 999)
        return "$prefix-$stamp$rand"
    }

    private fun csvCell(value: Any?): String {
        val raw = value?.toString() ?: ""
        return "\"${raw.replace("\"", "\"\"")}\""
    }

    fun buildCsvReport(
        summary: SocietySummary,
        members: List<Member>,
        depositors: List<Depositor>,
        transactions: List<SocietyTransaction>,
        loans: List<Loan>,
        installments: List<Installment>,
        depositorFundLookup: (Depositor) -> Double,
        memberDueLookup: (String) -> Double,
        loanDueLookup: (Loan) -> Double,
        personNameLookup: (String, String) -> String,
    ): String {
        val lines = mutableListOf<String>()
        lines.add("\uFEFF${SomitiConstants.SOCIETY_NAME} — সম্পূর্ণ হিসাব রিপোর্ট")
        lines.add("তৈরির তারিখ:,${todayIsoDate()}")
        lines.add("মোট আমানত (ভর্তি ফিসহ):,${summary.totalDepositsWithAdmissionFee}")
        lines.add("মোট বকেয়া ঋণ:,${summary.totalDueLoans}")
        lines.add("নিট তহবিল (মোট আমানত - বকেয়া ঋণ):,${summary.netFundsAfterLoan}")
        lines.add("")

        lines.add("--- সদস্য তালিকা (ঋণগ্রহীতা সদস্য) ---")
        lines.add(listOf("আইডি", "নাম", "মোবাইল", "যোগদানের তারিখ", "ঠিকানা", "ভর্তি ফি", "বকেয়া ঋণ", "স্ট্যাটাস").joinToString(",") { csvCell(it) })
        members.forEach { m ->
            lines.add(
                listOf(
                    m.id, m.name, m.phone, m.joinDate, m.address,
                    m.admissionFee, memberDueLookup(m.id), m.status
                ).joinToString(",") { csvCell(it) }
            )
        }

        lines.add("")
        lines.add("--- আমানতকারী তালিকা (পরিচালনা ও আমানতকারী) ---")
        lines.add(listOf("আইডি", "নাম", "পরিচালনা ভূমিকা", "মোবাইল", "শুরুর তারিখ", "ঠিকানা", "শুরুর আমানত", "আমানত স্থিতি", "স্ট্যাটাস").joinToString(",") { csvCell(it) })
        depositors.forEach { d ->
            lines.add(
                listOf(
                    d.id, d.name, d.managementRole, d.phone, d.startDate, d.address,
                    d.initialDeposit, depositorFundLookup(d), d.status
                ).joinToString(",") { csvCell(it) }
            )
        }

        lines.add("")
        lines.add("--- জমা ও খরচ ---")
        lines.add(listOf("আইডি", "নাম", "বিভাগ", "ধরন", "খরচের খাত", "তারিখ", "জমা/খরচ", "মন্তব্য", "ব্যবহারকারী").joinToString(",") { csvCell(it) })
        transactions.forEach { t ->
            val kindLabel = if (t.personKind == SomitiConstants.KIND_DEPOSITOR) "আমানতকারী (পরিচালক)" else "সদস্য (ঋণগ্রহীতা)"
            lines.add(
                listOf(
                    t.id,
                    personNameLookup(t.personId, t.personName),
                    kindLabel,
                    t.type,
                    if (t.type == SomitiConstants.TXN_KHOROCH) t.expenseCategory else "",
                    t.date,
                    t.amount,
                    t.note,
                    t.createdByName
                ).joinToString(",") { csvCell(it) }
            )
        }

        lines.add("")
        lines.add("--- ঋণের হিসাব ---")
        lines.add(listOf("ঋণ আইডি", "ঋণগ্রহীতা সদস্য", "তারিখ", "মূল ঋণ", "মোট পরিশোধযোগ্য", "অবশিষ্ট বকেয়া", "স্ট্যাটাস").joinToString(",") { csvCell(it) })
        loans.forEach { l ->
            val due = loanDueLookup(l)
            lines.add(
                listOf(
                    l.id,
                    personNameLookup(l.personId, l.personName),
                    l.issueDate,
                    l.principal,
                    l.totalPayable,
                    due,
                    if (due <= 0.0) SomitiConstants.LOAN_PAID else SomitiConstants.LOAN_ONGOING
                ).joinToString(",") { csvCell(it) }
            )
        }

        lines.add("")
        lines.add("--- কিস্তি আদায় ---")
        lines.add(listOf("কিস্তি আইডি", "ঋণ আইডি", "সদস্যের নাম", "তারিখ", "কিস্তির টাকা", "আদায়কারী").joinToString(",") { csvCell(it) })
        installments.forEach { i ->
            lines.add(
                listOf(
                    i.id, i.loanId, personNameLookup(i.personId, i.personName),
                    i.date, i.amount, i.createdByName
                ).joinToString(",") { csvCell(it) }
            )
        }

        return lines.joinToString("\r\n")
    }

    fun buildJsonBackup(
        members: List<Member>,
        depositors: List<Depositor>,
        transactions: List<SocietyTransaction>,
        loans: List<Loan>,
        installments: List<Installment>,
    ): String {
        val ledgerJson = JSONObject().apply {
            put("members", JSONArray().apply {
                members.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("name", m.name)
                        put("phone", m.phone)
                        put("joinDate", m.joinDate)
                        put("address", m.address)
                        put("admissionFee", m.admissionFee)
                        put("status", m.status)
                        put("createdByName", m.createdByName)
                    })
                }
            })
            put("depositors", JSONArray().apply {
                depositors.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("name", d.name)
                        put("managementRole", d.managementRole)
                        put("phone", d.phone)
                        put("startDate", d.startDate)
                        put("address", d.address)
                        put("initialDeposit", d.initialDeposit)
                        put("status", d.status)
                        put("createdByName", d.createdByName)
                    })
                }
            })
            put("transactions", JSONArray().apply {
                transactions.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("personId", t.personId)
                        put("personName", t.personName)
                        put("personKind", t.personKind)
                        put("type", t.type)
                        put("expenseCategory", t.expenseCategory)
                        put("date", t.date)
                        put("amount", t.amount)
                        put("note", t.note)
                        put("initialDepositEntry", t.initialDepositEntry)
                        put("createdByName", t.createdByName)
                    })
                }
            })
            put("loans", JSONArray().apply {
                loans.forEach { l ->
                    put(JSONObject().apply {
                        put("id", l.id)
                        put("personId", l.personId)
                        put("personName", l.personName)
                        put("issueDate", l.issueDate)
                        put("principal", l.principal)
                        put("totalPayable", l.totalPayable)
                        put("status", l.status)
                        put("createdByName", l.createdByName)
                    })
                }
            })
            put("installments", JSONArray().apply {
                installments.forEach { i ->
                    put(JSONObject().apply {
                        put("id", i.id)
                        put("loanId", i.loanId)
                        put("personId", i.personId)
                        put("personName", i.personName)
                        put("date", i.date)
                        put("amount", i.amount)
                        put("createdByName", i.createdByName)
                    })
                }
            })
        }

        return JSONObject().apply {
            put("app", "somobay_somiti_app")
            put("version", 4)
            put("exportedAt", todayIsoDate())
            put("ledger", ledgerJson)
        }.toString(2)
    }

    data class ParsedBackup(
        val members: List<Member>,
        val depositors: List<Depositor>,
        val transactions: List<SocietyTransaction>,
        val loans: List<Loan>,
        val installments: List<Installment>,
    )

    fun parseJsonBackup(rawJson: String): ParsedBackup {
        val root = JSONObject(rawJson)
        val source = if (root.has("ledger") && root.optJSONObject("ledger") != null) {
            root.getJSONObject("ledger")
        } else {
            root
        }

        val membersArr = source.getJSONArray("members")
        val depositorsArr = source.getJSONArray("depositors")
        val txnsArr = source.getJSONArray("transactions")
        val loansArr = source.getJSONArray("loans")
        val instArr = source.getJSONArray("installments")

        val members = (0 until membersArr.length()).map { idx ->
            val o = membersArr.getJSONObject(idx)
            val rawStatus = o.optString("status", SomitiConstants.STATUS_ACTIVE)
            val status = if (rawStatus == "Inactive" || rawStatus == SomitiConstants.STATUS_INACTIVE) {
                SomitiConstants.STATUS_INACTIVE
            } else {
                SomitiConstants.STATUS_ACTIVE
            }
            Member(
                id = o.optString("id").ifBlank { generateReadableId("MEM") },
                name = o.optString("name"),
                phone = o.optString("phone"),
                joinDate = o.optString("joinDate").ifBlank { todayIsoDate() },
                address = o.optString("address").ifBlank { "ঠিকানা নেই" },
                admissionFee = o.optDouble("admissionFee", 0.0).coerceAtLeast(0.0),
                status = status,
                createdByName = o.optString("createdByName"),
            )
        }

        val depositors = (0 until depositorsArr.length()).map { idx ->
            val o = depositorsArr.getJSONObject(idx)
            val rawStatus = o.optString("status", SomitiConstants.STATUS_ACTIVE)
            val status = if (rawStatus == "Inactive" || rawStatus == SomitiConstants.STATUS_INACTIVE) {
                SomitiConstants.STATUS_INACTIVE
            } else {
                SomitiConstants.STATUS_ACTIVE
            }
            Depositor(
                id = o.optString("id").ifBlank { generateReadableId("DEP") },
                name = o.optString("name"),
                managementRole = o.optString("managementRole").ifBlank { "পরিচালক ও আমানতকারী" },
                phone = o.optString("phone"),
                startDate = o.optString("startDate").ifBlank { todayIsoDate() },
                address = o.optString("address").ifBlank { "ঠিকানা নেই" },
                initialDeposit = o.optDouble("initialDeposit", 0.0).coerceAtLeast(0.0),
                status = status,
                createdByName = o.optString("createdByName"),
            )
        }

        val transactions = (0 until txnsArr.length()).map { idx ->
            val o = txnsArr.getJSONObject(idx)
            val rawType = o.optString("type", SomitiConstants.TXN_JOMA)
            val type = if (rawType == SomitiConstants.TXN_KHOROCH || rawType == "Withdrawal" || rawType == "Expense") {
                SomitiConstants.TXN_KHOROCH
            } else {
                SomitiConstants.TXN_JOMA
            }
            val rawKind = o.optString("personKind", SomitiConstants.KIND_DEPOSITOR)
            val kind = if (rawKind.equals(SomitiConstants.KIND_MEMBER, ignoreCase = true)) {
                SomitiConstants.KIND_MEMBER
            } else {
                SomitiConstants.KIND_DEPOSITOR
            }
            val amt = if (o.has("jomaKhoroch")) o.optDouble("jomaKhoroch", 0.0) else o.optDouble("amount", 0.0)
            val rawCat = o.optString("expenseCategory")
            val expenseCategory = if (type == SomitiConstants.TXN_KHOROCH) {
                rawCat.ifBlank { SomitiConstants.EXPENSE_CATEGORIES.last() }
            } else {
                ""
            }
            SocietyTransaction(
                id = o.optString("id").ifBlank { generateReadableId("TXN") },
                personId = o.optString("personId"),
                personName = o.optString("personName").ifBlank { "সদস্য/আমানতকারী" },
                personKind = kind,
                type = type,
                expenseCategory = expenseCategory,
                date = o.optString("date").ifBlank { todayIsoDate() },
                amount = amt.coerceAtLeast(1.0),
                note = o.optString("note"),
                initialDepositEntry = o.optBoolean("isInitialDeposit", o.optBoolean("initialDepositEntry", false)),
                createdByName = o.optString("createdByName"),
            )
        }

        val loans = (0 until loansArr.length()).map { idx ->
            val o = loansArr.getJSONObject(idx)
            val principal = o.optDouble("principal", 0.0).coerceAtLeast(1.0)
            val payable = o.optDouble("totalPayable", principal).coerceAtLeast(principal)
            Loan(
                id = o.optString("id").ifBlank { generateReadableId("LN") },
                personId = o.optString("personId"),
                personName = o.optString("personName").ifBlank { "সদস্য" },
                issueDate = o.optString("issueDate").ifBlank { todayIsoDate() },
                principal = principal,
                totalPayable = payable,
                status = if (o.optString("status") == SomitiConstants.LOAN_PAID) SomitiConstants.LOAN_PAID else SomitiConstants.LOAN_ONGOING,
                createdByName = o.optString("createdByName"),
            )
        }

        val installments = (0 until instArr.length()).map { idx ->
            val o = instArr.getJSONObject(idx)
            Installment(
                id = o.optString("id").ifBlank { generateReadableId("INS") },
                loanId = o.optString("loanId"),
                personId = o.optString("personId"),
                personName = o.optString("personName").ifBlank { "সদস্য" },
                date = o.optString("date").ifBlank { todayIsoDate() },
                amount = o.optDouble("amount", 0.0).coerceAtLeast(1.0),
                createdByName = o.optString("createdByName"),
            )
        }

        return ParsedBackup(members, depositors, transactions, loans, installments)
    }
}
