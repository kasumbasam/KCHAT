package com.example.util

import android.content.Context
import android.provider.ContactsContract
import com.example.data.DeviceContactEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

object DeviceContactsHelper {

    fun buildPhoneHashes(rawPhone: String): List<String> {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.length < 7) return emptyList()
        val variants = buildSet {
            add(digits)
            if (digits.length >= 9) {
                add(digits.takeLast(9))
            }
        }
        return variants.map { sha256Hex("kchat-phone-v1:$it") }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    suspend fun readPhoneContacts(context: Context): List<DeviceContactEntry> = withContext(Dispatchers.IO) {
        val grouped = linkedMapOf<String, MutableList<String>>()
        val namesById = linkedMapOf<String, String>()
        val displayPhoneById = linkedMapOf<String, String>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) {
                val cid = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                val num = if (numIdx >= 0) cursor.getString(numIdx)?.trim().orEmpty() else ""
                if (cid.isBlank() || name.isBlank() || num.isBlank()) continue
                val hashes = buildPhoneHashes(num)
                if (hashes.isEmpty()) continue
                namesById.putIfAbsent(cid, name)
                displayPhoneById.putIfAbsent(cid, num)
                val bucket = grouped.getOrPut(cid) { mutableListOf() }
                hashes.forEach { h ->
                    if (!bucket.contains(h)) bucket.add(h)
                }
            }
        }

        namesById.keys.map { cid ->
            DeviceContactEntry(
                contactId = cid,
                displayName = namesById[cid].orEmpty(),
                phoneNumber = displayPhoneById[cid].orEmpty(),
                phoneHashes = grouped[cid].orEmpty()
            )
        }
    }
}
