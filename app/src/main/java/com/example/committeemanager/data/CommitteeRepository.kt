package com.example.committeemanager.data

import android.content.Context
import android.util.Log
import com.example.committeemanager.data.model.AvatarColorType
import com.example.committeemanager.data.model.Committee
import com.example.committeemanager.data.model.CommitteeMember
import com.example.committeemanager.data.model.IconType
import com.example.committeemanager.data.model.ProgressColorType
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class CommitteeRepository(context: Context) {

    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun getCommittees(): List<Committee> {
        val saved = preferences.getString(KEY_COMMITTEES, null)
        // Nothing is added until the user creates a committee.
        if (saved == null) return emptyList()

        return try {
            decodeCommittees(saved)
        } catch (exception: JSONException) {
            Log.e(TAG, "Saved committees could not be read", exception)
            emptyList()
        }
    }

    fun saveCommittee(committee: Committee) {
        val committees = getCommittees().toMutableList()
        val index = committees.indexOfFirst { it.id == committee.id }
        if (index == -1) {
            committees.add(0, committee)
        } else {
            committees[index] = committee
        }
        saveCommittees(committees)
    }

    /** Serialises every committee into a self-describing backup document. */
    fun exportBackupJson(createdAt: Long = System.currentTimeMillis()): String =
        JSONObject().apply {
            put(BACKUP_FORMAT_KEY, BACKUP_FORMAT)
            put("version", BACKUP_VERSION)
            put("createdAt", createdAt)
            put("committees", encodeCommittees(getCommittees()))
        }.toString()

    /**
     * Parses a backup document without touching stored data.
     * @throws IllegalArgumentException when [json] is not a valid backup.
     */
    fun parseBackupJson(json: String): List<Committee> = try {
        val root = JSONObject(json)
        require(root.optString(BACKUP_FORMAT_KEY) == BACKUP_FORMAT) { "Not a committee backup" }
        decodeCommittees(root.getJSONArray("committees").toString())
    } catch (exception: JSONException) {
        throw IllegalArgumentException("Backup could not be read", exception)
    }

    /** Replaces all stored committees with the ones in [json]. Returns how many were restored. */
    fun restoreBackupJson(json: String): Int {
        val committees = parseBackupJson(json)
        saveCommittees(committees)
        return committees.size
    }

    private fun saveCommittees(committees: List<Committee>) {
        preferences.edit().putString(KEY_COMMITTEES, encodeCommittees(committees).toString()).apply()
    }

    private fun encodeCommittees(committees: List<Committee>) = JSONArray().apply {
        committees.forEach { committee ->
            put(JSONObject().apply {
                put("id", committee.id)
                put("name", committee.name)
                put("monthlyAmount", committee.monthlyAmount)
                put("nextPayment", committee.nextPayment)
                put("progressPercent", committee.progressPercent)
                put("progressColorType", committee.progressColorType.name)
                put("iconType", committee.iconType.name)
                put("status", committee.status)
                put("durationMonths", committee.durationMonths)
                put("startDate", committee.startDate)
                put("endOfMonth", committee.endOfMonth)
                put("type", committee.type)
                put("members", JSONArray().apply {
                    committee.members.forEach { member ->
                        put(JSONObject().apply {
                            put("id", member.id)
                            put("name", member.name)
                            put("phone", member.phone)
                            put("avatarColorType", member.avatarColorType.name)
                            put("initial", member.initial)
                            put("active", member.isActive)
                        })
                    }
                })
                put("paymentDates", JSONObject().apply {
                    committee.paymentDates.forEach { (memberId, date) -> put(memberId, date) }
                })
                put("winnersByMonth", JSONObject().apply {
                    committee.winnersByMonth.forEach { (month, winner) -> put(month.toString(), winner) }
                })
                put("paidOutMonths", JSONArray().apply {
                    committee.paidOutMonths.forEach(::put)
                })
                put("payoutDates", JSONObject().apply {
                    committee.payoutDates.forEach { (month, time) -> put(month.toString(), time) }
                })
            })
        }
    }

    private fun decodeCommittees(json: String): List<Committee> {
        val array = JSONArray(json)
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            val members = item.getJSONArray("members")
            val paymentDatesJson = item.optJSONObject("paymentDates") ?: JSONObject()
            val winnersJson = item.optJSONObject("winnersByMonth") ?: JSONObject()
            val paidOutJson = item.optJSONArray("paidOutMonths") ?: JSONArray()
            Committee(
                id = item.getString("id"),
                name = item.getString("name"),
                monthlyAmount = item.getString("monthlyAmount"),
                nextPayment = item.optString("nextPayment", "Next: 5 Jan"),
                progressPercent = item.optInt("progressPercent", 0),
                progressColorType = enumValue(item.optString("progressColorType"), ProgressColorType.YELLOW),
                iconType = enumValue(item.optString("iconType"), IconType.FAMILY),
                status = item.optString("status", "Active"),
                durationMonths = item.optString("durationMonths", "12"),
                startDate = item.optString("startDate", "5 Jan 2027"),
                endOfMonth = item.optString("endOfMonth", "5th of each month"),
                type = item.optString("type", "Family Welfare"),
                members = List(members.length()) { memberIndex ->
                    val member = members.getJSONObject(memberIndex)
                    CommitteeMember(
                        id = member.getString("id"),
                        name = member.getString("name"),
                        phone = member.optString("phone", ""),
                        avatarColorType = enumValue(member.optString("avatarColorType"), AvatarColorType.YELLOW),
                        initial = member.optString("initial", member.getString("name").take(1).uppercase()),
                        isActive = member.optBoolean("active", true),
                    )
                },
                paymentDates = paymentDatesJson.keys().asSequence().associateWith(paymentDatesJson::getLong),
                winnersByMonth = winnersJson.keys().asSequence().associate { it.toInt() to winnersJson.getString(it) },
                paidOutMonths = buildSet {
                    for (monthIndex in 0 until paidOutJson.length()) add(paidOutJson.getInt(monthIndex))
                },
                payoutDates = (item.optJSONObject("payoutDates") ?: JSONObject()).let { dates ->
                    dates.keys().asSequence().associate { it.toInt() to dates.getLong(it) }
                },
            )
        }
    }

    private inline fun <reified T : Enum<T>> enumValue(value: String, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == value } ?: fallback

    companion object {
        private const val TAG = "CommitteeRepository"
        private const val PREFERENCES_NAME = "committee_data"
        private const val KEY_COMMITTEES = "committees"
        private const val BACKUP_FORMAT_KEY = "format"
        private const val BACKUP_FORMAT = "committee-app-backup"
        private const val BACKUP_VERSION = 1
    }
}
