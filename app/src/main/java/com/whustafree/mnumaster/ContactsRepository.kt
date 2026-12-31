package com.whustafree.mnumaster

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract

internal data class ContactItem(val id: Long, val name: String, val phone: String)

internal object ContactsRepository {
    fun canRead(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    fun canCall(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED

    fun load(context: Context, limit: Int = 10): List<ContactItem> {
        if (!canRead(context)) return emptyList()
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
        return runCatching {
            context.contentResolver.query(uri, projection, null, null, "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC LIMIT $limit")
                ?.use { cursor ->
                    val result = mutableListOf<ContactItem>()
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        val name = cursor.getString(1) ?: continue
                        val phone = cursor.getString(2) ?: continue
                        if (result.none { it.id == id }) result.add(ContactItem(id, name, phone))
                    }
                    result
                } ?: emptyList()
        }.getOrDefault(emptyList())
    }
}
