package com.haji2027.feature.tracking.storage

import android.content.Context
import android.content.SharedPreferences
import com.haji2027.feature.tracking.ui.TrackedPersonItem
import com.haji2027.feature.tracking.ui.TrackerConsentItem
import org.json.JSONArray
import org.json.JSONObject

/**
 * Penyimpanan persisten lokal untuk daftar keluarga yang dilacak (SCR-05)
 * dan daftar tracker yang diberi izin (SCR-06).
 * Berbasis SharedPreferences dan JSON agar tidak memerlukan migrasi schema database SQLite.
 */
open class TrackedFamilyStorage(context: Context? = null) {

    private val prefs: SharedPreferences? = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun isLegacyPerson(targetUserId: String): Boolean {
        return targetUserId.startsWith("target_ayah") || targetUserId.startsWith("target_ibu")
    }

    private fun isLegacyTracker(trackerUserId: String): Boolean {
        return trackerUserId.startsWith("tracker_fatimah") || trackerUserId.startsWith("tracker_dahlan")
    }

    open fun loadTrackedPersons(): List<TrackedPersonItem> {
        val jsonString = prefs?.getString(KEY_TRACKED_PERSONS, null) ?: return emptyList()
        return try {
            val jsonArray = JSONArray(jsonString)
            val list = mutableListOf<TrackedPersonItem>()
            var foundLegacy = false
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val targetUserId = obj.getString("targetUserId")
                if (isLegacyPerson(targetUserId)) {
                    foundLegacy = true
                    continue
                }
                list.add(
                    TrackedPersonItem(
                        targetUserId = targetUserId,
                        name = obj.getString("name"),
                        relationship = obj.optString("relationship", obj.getString("name")),
                        latitude = obj.getDouble("latitude"),
                        longitude = obj.getDouble("longitude"),
                        locationName = if (obj.has("locationName") && !obj.isNull("locationName")) obj.getString("locationName") else null,
                        isGeocoding = false,
                        lastUpdatedEpochMs = obj.optLong("lastUpdatedEpochMs", System.currentTimeMillis()),
                        distanceMeters = if (obj.has("distanceMeters") && !obj.isNull("distanceMeters")) obj.getDouble("distanceMeters").toFloat() else null,
                        accuracyMeters = obj.optDouble("accuracyMeters", 5.0).toFloat()
                    )
                )
            }
            if (foundLegacy) {
                saveTrackedPersons(list)
            }
            list
        } catch (_: Throwable) {
            emptyList()
        }
    }

    open fun saveTrackedPersons(persons: List<TrackedPersonItem>) {
        val p = prefs ?: return
        val jsonArray = JSONArray()
        for (item in persons) {
            if (isLegacyPerson(item.targetUserId)) continue
            val obj = JSONObject().apply {
                put("targetUserId", item.targetUserId)
                put("name", item.name)
                put("relationship", item.relationship)
                put("latitude", item.latitude)
                put("longitude", item.longitude)
                put("locationName", item.locationName)
                put("lastUpdatedEpochMs", item.lastUpdatedEpochMs)
                if (item.distanceMeters != null) {
                    put("distanceMeters", item.distanceMeters.toDouble())
                }
                put("accuracyMeters", item.accuracyMeters.toDouble())
            }
            jsonArray.put(obj)
        }
        p.edit().putString(KEY_TRACKED_PERSONS, jsonArray.toString()).apply()
    }

    open fun loadActiveTrackers(): List<TrackerConsentItem> {
        val jsonString = prefs?.getString(KEY_ACTIVE_TRACKERS, null) ?: return emptyList()
        return try {
            val jsonArray = JSONArray(jsonString)
            val list = mutableListOf<TrackerConsentItem>()
            var foundLegacy = false
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val trackerUserId = obj.getString("trackerUserId")
                if (isLegacyTracker(trackerUserId)) {
                    foundLegacy = true
                    continue
                }
                list.add(
                    TrackerConsentItem(
                        trackerUserId = trackerUserId,
                        label = obj.getString("label"),
                        connectedSinceFormatted = obj.optString("connectedSinceFormatted", ""),
                        isActive = obj.optBoolean("isActive", true)
                    )
                )
            }
            if (foundLegacy) {
                saveActiveTrackers(list)
            }
            list
        } catch (_: Throwable) {
            emptyList()
        }
    }

    open fun saveActiveTrackers(trackers: List<TrackerConsentItem>) {
        val p = prefs ?: return
        val jsonArray = JSONArray()
        for (item in trackers) {
            if (isLegacyTracker(item.trackerUserId)) continue
            val obj = JSONObject().apply {
                put("trackerUserId", item.trackerUserId)
                put("label", item.label)
                put("connectedSinceFormatted", item.connectedSinceFormatted)
                put("isActive", item.isActive)
            }
            jsonArray.put(obj)
        }
        p.edit().putString(KEY_ACTIVE_TRACKERS, jsonArray.toString()).apply()
    }

    open fun clearAll() {
        prefs?.edit()?.clear()?.apply()
    }

    companion object {
        private const val PREFS_NAME = "haji2027_family_tracking_prefs"
        private const val KEY_TRACKED_PERSONS = "key_tracked_persons_json"
        private const val KEY_ACTIVE_TRACKERS = "key_active_trackers_json"
    }
}
