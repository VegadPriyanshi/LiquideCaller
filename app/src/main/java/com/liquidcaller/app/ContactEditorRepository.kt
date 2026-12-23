package com.liquidcaller.app

import android.content.ContentProviderOperation
import android.content.Context
import android.provider.ContactsContract

object ContactEditorRepository {

    fun updateContact(
        context: Context,
        contactId: String,
        oldPhoneNumber: String,
        newName: String,
        newPhoneNumber: String
    ): Boolean {

        val resolver = context.contentResolver

        // Find the phone row currently displayed for this contact.
        val phoneRow = findPhoneRow(
            context,
            contactId,
            oldPhoneNumber
        )

        // Prefer the raw contact that owns the displayed phone row.
        val rawContactId = phoneRow?.rawContactId
            ?: findRawContactId(context, contactId)
            ?: return false

        val operations = ArrayList<ContentProviderOperation>()

        // Find the existing Structured Name row.
        val nameDataId = findNameDataId(
            context,
            rawContactId
        )

        if (nameDataId != null) {

            operations.add(
                ContentProviderOperation
                    .newUpdate(ContactsContract.Data.CONTENT_URI)
                    .withSelection(
                        "${ContactsContract.Data._ID} = ?",
                        arrayOf(nameDataId.toString())
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME,
                        newName
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME,
                        newName
                    )
                    .build()
            )

        } else {

            operations.add(
                ContentProviderOperation
                    .newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValue(
                        ContactsContract.Data.RAW_CONTACT_ID,
                        rawContactId
                    )
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME,
                        newName
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME,
                        newName
                    )
                    .build()
            )
        }

        // Update, insert, or remove the currently displayed phone number.
        val phoneDataId = phoneRow?.dataId

        if (newPhoneNumber.isBlank()) {

            if (phoneDataId != null) {
                operations.add(
                    ContentProviderOperation
                        .newDelete(ContactsContract.Data.CONTENT_URI)
                        .withSelection(
                            "${ContactsContract.Data._ID} = ?",
                            arrayOf(phoneDataId.toString())
                        )
                        .build()
                )
            }

        } else if (phoneDataId != null) {

            operations.add(
                ContentProviderOperation
                    .newUpdate(ContactsContract.Data.CONTENT_URI)
                    .withSelection(
                        "${ContactsContract.Data._ID} = ?",
                        arrayOf(phoneDataId.toString())
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                        newPhoneNumber
                    )
                    .build()
            )

        } else {

            operations.add(
                ContentProviderOperation
                    .newInsert(ContactsContract.Data.CONTENT_URI)
                    .withValue(
                        ContactsContract.Data.RAW_CONTACT_ID,
                        rawContactId
                    )
                    .withValue(
                        ContactsContract.Data.MIMETYPE,
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                        newPhoneNumber
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.Phone.TYPE,
                        ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                    )
                    .withValue(
                        ContactsContract.CommonDataKinds.Phone.IS_PRIMARY,
                        1
                    )
                    .build()
            )
        }

        resolver.applyBatch(
            ContactsContract.AUTHORITY,
            operations
        )

        return true
    }

    private data class PhoneRow(
        val dataId: Long,
        val rawContactId: Long,
        val number: String
    )

    private fun findPhoneRow(
        context: Context,
        contactId: String,
        oldPhoneNumber: String
    ): PhoneRow? {

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.RAW_CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        val selection =
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?"

        val sortOrder =
            "${ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY} DESC, " +
                    "${ContactsContract.CommonDataKinds.Phone.IS_PRIMARY} DESC, " +
                    "${ContactsContract.CommonDataKinds.Phone._ID} ASC"

        return context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            selection,
            arrayOf(contactId),
            sortOrder
        )?.use { cursor ->

            val idIndex = cursor.getColumnIndexOrThrow(
                ContactsContract.CommonDataKinds.Phone._ID
            )

            val rawIdIndex = cursor.getColumnIndexOrThrow(
                ContactsContract.CommonDataKinds.Phone.RAW_CONTACT_ID
            )

            val numberIndex = cursor.getColumnIndexOrThrow(
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )

            val rows = mutableListOf<PhoneRow>()

            while (cursor.moveToNext()) {
                rows.add(
                    PhoneRow(
                        dataId = cursor.getLong(idIndex),
                        rawContactId = cursor.getLong(rawIdIndex),
                        number = cursor.getString(numberIndex).orEmpty()
                    )
                )
            }

            val oldNumberDigits = oldPhoneNumber.filter { it.isDigit() }

            rows.firstOrNull {
                it.number.filter { char -> char.isDigit() } == oldNumberDigits
            } ?: rows.firstOrNull()
        }
    }

    private fun findRawContactId(
        context: Context,
        contactId: String
    ): Long? {

        val projection = arrayOf(
            ContactsContract.RawContacts._ID
        )

        val selection =
            "${ContactsContract.RawContacts.CONTACT_ID} = ? AND " +
                    "${ContactsContract.RawContacts.DELETED} = 0"

        return context.contentResolver.query(
            ContactsContract.RawContacts.CONTENT_URI,
            projection,
            selection,
            arrayOf(contactId),
            "${ContactsContract.RawContacts._ID} ASC"
        )?.use { cursor ->

            if (cursor.moveToFirst()) {
                cursor.getLong(
                    cursor.getColumnIndexOrThrow(
                        ContactsContract.RawContacts._ID
                    )
                )
            } else {
                null
            }
        }
    }

    private fun findNameDataId(
        context: Context,
        rawContactId: Long
    ): Long? {

        val projection = arrayOf(
            ContactsContract.Data._ID
        )

        val selection =
            "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND " +
                    "${ContactsContract.Data.MIMETYPE} = ?"

        val selectionArgs = arrayOf(
            rawContactId.toString(),
            ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE
        )

        return context.contentResolver.query(
            ContactsContract.Data.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            null
        )?.use { cursor ->

            if (cursor.moveToFirst()) {
                cursor.getLong(
                    cursor.getColumnIndexOrThrow(
                        ContactsContract.Data._ID
                    )
                )
            } else {
                null
            }
        }
    }
}