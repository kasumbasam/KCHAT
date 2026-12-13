package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

data class SqlStorageStats(
    val engineName: String = "SQLite (WAL)",
    val savedAccountsCount: Int = 0,
    val totalExtractedContacts: Int = 0,
    val registeredDeviceContactsCount: Int = 0,
    val lastSyncTimestampMs: Long = 0L
)

data class CachedDeviceContact(
    val contactId: String,
    val displayName: String,
    val phoneNumber: String,
    val phoneHashes: List<String>,
    val matchedProfile: PublicProfile? = null
)

/**
 * Device-local cache for contacts imported from Android's address book.
 * Cloud messages, accounts and settings remain in their existing Firestore/
 * preferences sources; this database only caches the contact scan.
 */
class KchatSqlDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    private val _stats = MutableStateFlow(SqlStorageStats())
    val stats: StateFlow<SqlStorageStats> = _stats.asStateFlow()

    init {
        setWriteAheadLoggingEnabled(true)
        refreshStats()
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE device_contacts (
                owner_uid TEXT NOT NULL,
                device_id TEXT NOT NULL,
                contact_id TEXT NOT NULL,
                display_name TEXT NOT NULL,
                phone_number TEXT NOT NULL,
                phone_hashes TEXT NOT NULL,
                matched_user_id TEXT,
                matched_username TEXT,
                matched_username_lower TEXT,
                matched_about TEXT,
                matched_photo_data TEXT,
                matched_online_status INTEGER,
                matched_last_seen TEXT,
                matched_send_policy TEXT,
                matched_profile_policy TEXT,
                matched_group_policy TEXT,
                matched_invite_policy TEXT,
                synced_at_ms INTEGER NOT NULL,
                PRIMARY KEY(owner_uid, device_id, contact_id)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_device_contacts_owner ON device_contacts(owner_uid, device_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1 is the first persisted contact-cache schema.
    }

    @Synchronized
    fun replaceDeviceContacts(
        ownerUid: String,
        deviceId: String,
        contacts: List<DeviceContactEntry>,
        matchedProfiles: Map<String, PublicProfile>
    ) {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            db.delete(
                "device_contacts",
                "owner_uid = ? AND device_id = ?",
                arrayOf(ownerUid, deviceId)
            )
            contacts.forEach { contact ->
                val profile = matchedProfiles[contact.contactId]
                val values = ContentValues().apply {
                    put("owner_uid", ownerUid)
                    put("device_id", deviceId)
                    put("contact_id", contact.contactId)
                    put("display_name", contact.displayName)
                    put("phone_number", contact.phoneNumber)
                    put("phone_hashes", JSONArray(contact.phoneHashes).toString())
                    if (profile != null) {
                        put("matched_user_id", profile.userId)
                        put("matched_username", profile.username)
                        put("matched_username_lower", profile.usernameLower)
                        put("matched_about", profile.about)
                        put("matched_photo_data", profile.photoData)
                        put("matched_online_status", if (profile.onlineStatus) 1 else 0)
                        put("matched_last_seen", profile.lastSeenLabel)
                        put("matched_send_policy", profile.whoCanSendMessages)
                        put("matched_profile_policy", profile.whoCanViewProfile)
                        put("matched_group_policy", profile.whoCanAddToGroups)
                        put("matched_invite_policy", profile.whoCanInvite)
                    }
                    put("synced_at_ms", now)
                }
                db.insertWithOnConflict("device_contacts", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        refreshStats()
    }

    /**
     * Remove only this account's device-contact cache after account deletion.
     * Other accounts and their locally cached contacts remain untouched.
     */
    @Synchronized
    fun clearAccountSession(ownerUid: String, deviceId: String) {
        if (ownerUid.isBlank() || deviceId.isBlank()) return
        writableDatabase.delete(
            "device_contacts",
            "owner_uid = ? AND device_id = ?",
            arrayOf(ownerUid, deviceId)
        )
        refreshStats()
    }

    @Synchronized
    fun getAllDeviceContacts(ownerUid: String, deviceId: String): List<CachedDeviceContact> {
        val result = mutableListOf<CachedDeviceContact>()
        readableDatabase.query(
            "device_contacts",
            null,
            "owner_uid = ? AND device_id = ?",
            arrayOf(ownerUid, deviceId),
            null,
            null,
            "display_name COLLATE NOCASE ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val profile = cursor.nullableString("matched_user_id")?.let { userId ->
                    PublicProfile(
                        userId = userId,
                        username = cursor.stringOrEmpty("matched_username"),
                        usernameLower = cursor.stringOrEmpty("matched_username_lower"),
                        about = cursor.stringOrEmpty("matched_about"),
                        photoData = cursor.nullableString("matched_photo_data"),
                        onlineStatus = cursor.getInt(cursor.getColumnIndexOrThrow("matched_online_status")) == 1,
                        lastSeenLabel = cursor.stringOrEmpty("matched_last_seen"),
                        whoCanSendMessages = cursor.stringOrEmpty("matched_send_policy").ifBlank { "everyone" },
                        whoCanViewProfile = cursor.stringOrEmpty("matched_profile_policy").ifBlank { "everyone" },
                        whoCanAddToGroups = cursor.stringOrEmpty("matched_group_policy").ifBlank { "everyone" },
                        whoCanInvite = cursor.stringOrEmpty("matched_invite_policy").ifBlank { "everyone" }
                    )
                }
                val hashesText = cursor.stringOrEmpty("phone_hashes")
                val hashes = runCatching {
                    val json = JSONArray(hashesText)
                    List(json.length()) { index -> json.optString(index) }.filter { it.isNotBlank() }
                }.getOrDefault(emptyList())
                result += CachedDeviceContact(
                    contactId = cursor.stringOrEmpty("contact_id"),
                    displayName = cursor.stringOrEmpty("display_name"),
                    phoneNumber = cursor.stringOrEmpty("phone_number"),
                    phoneHashes = hashes,
                    matchedProfile = profile
                )
            }
        }
        return result
    }

    @Synchronized
    private fun refreshStats() {
        if (!databaseExists()) {
            _stats.value = SqlStorageStats()
            return
        }
        readableDatabase.rawQuery(
            "SELECT COUNT(*), SUM(CASE WHEN matched_user_id IS NOT NULL THEN 1 ELSE 0 END), MAX(synced_at_ms) FROM device_contacts",
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                _stats.value = SqlStorageStats(
                    totalExtractedContacts = cursor.getInt(0),
                    registeredDeviceContactsCount = cursor.getInt(1),
                    lastSyncTimestampMs = cursor.getLong(2)
                )
            }
        }
    }

    private fun databaseExists(): Boolean =
        contextDatabaseFileExists()

    private fun contextDatabaseFileExists(): Boolean =
        runCatching { readableDatabase }.isSuccess

    private fun android.database.Cursor.stringOrEmpty(column: String): String =
        getString(getColumnIndexOrThrow(column)).orEmpty()

    private fun android.database.Cursor.nullableString(column: String): String? {
        val index = getColumnIndexOrThrow(column)
        return if (isNull(index)) null else getString(index)
    }

    companion object {
        private const val DATABASE_NAME = "kchat_local_cache.db"
        private const val DATABASE_VERSION = 1

        @Volatile private var INSTANCE: KchatSqlDatabase? = null

        fun getInstance(context: Context): KchatSqlDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: KchatSqlDatabase(context).also { INSTANCE = it }
            }
    }
}
