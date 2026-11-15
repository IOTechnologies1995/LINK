package com.example.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.data.model.CallDirection
import com.example.data.model.CallHistoryItem
import com.example.data.model.CarrierStatus
import com.example.data.model.ContactItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ContactsRepository(private val context: Context) {

    fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasPhoneStatePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasCallPhonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasCallLogPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALL_LOG,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasWriteCallLogPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALL_LOG,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isDefaultDialer(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
        } else {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            telecom?.defaultDialerPackage == context.packageName
        }
    }

    fun createDefaultDialerIntent(): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
            } else {
                null
            }
        } else {
            Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
            }
        }
    }

    fun readCarrierStatus(): CarrierStatus {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val operatorName = tm?.networkOperatorName
            ?.takeIf { it.isNotBlank() }
            ?: tm?.simOperatorName?.takeIf { it.isNotBlank() }
            ?: "CELLULAR NODE"
        val isSimReady = tm?.simState == TelephonyManager.SIM_STATE_READY
        return CarrierStatus(
            operatorName = operatorName.uppercase(),
            isSimReady = isSimReady,
        )
    }

    suspend fun loadDeviceContacts(): List<ContactItem> = withContext(Dispatchers.IO) {
        if (!hasContactsPermission()) return@withContext emptyList()

        val contacts = mutableListOf<ContactItem>()
        val seenNumbers = HashSet<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.TYPE,
            ContactsContract.CommonDataKinds.Phone.LABEL,
        )

        val sortOrder = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC"

        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                sortOrder,
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numberIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val typeIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.TYPE)
                val labelIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LABEL)

                while (cursor.moveToNext()) {
                    val id = cursor.getString(idIdx) ?: continue
                    val name = cursor.getString(nameIdx)?.trim().orEmpty().ifEmpty { "Unknown Node" }
                    val rawNumber = cursor.getString(numberIdx)?.trim().orEmpty()
                    if (rawNumber.isBlank()) continue
                    val normalized = normalizeNumber(rawNumber)
                    if (normalized.isBlank() || !seenNumbers.add("$name::$normalized")) continue

                    val type = cursor.getInt(typeIdx)
                    val customLabel = cursor.getString(labelIdx)
                    val typeLabel = ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                        context.resources,
                        type,
                        customLabel,
                    ).toString().uppercase()

                    contacts.add(
                        ContactItem(
                            id = id,
                            name = name,
                            phoneNumber = rawNumber,
                            normalizedNumber = normalized,
                            label = typeLabel,
                        )
                    )
                }
            }
        }
        contacts
    }

    @SuppressLint("MissingPermission")
    suspend fun loadSystemCallLog(limit: Int = 150): List<CallHistoryItem> = withContext(Dispatchers.IO) {
        if (!hasCallLogPermission()) return@withContext emptyList()

        val logs = mutableListOf<CallHistoryItem>()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
        )
        val sortOrder = "${CallLog.Calls.DATE} DESC"

        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                sortOrder,
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
                val numberIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val nameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val durationIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)

                while (cursor.moveToNext() && logs.size < limit) {
                    val id = cursor.getLong(idIdx)
                    val number = cursor.getString(numberIdx)?.trim().orEmpty().ifEmpty { "PRIVATE NUMBER" }
                    val cachedName = cursor.getString(nameIdx)?.trim()?.takeIf { it.isNotEmpty() }
                    val type = cursor.getInt(typeIdx)
                    val date = cursor.getLong(dateIdx)
                    val duration = cursor.getInt(durationIdx)

                    val (direction, statusLabel) = when (type) {
                        CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING to "OUTGOING"
                        CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING to "INCOMING"
                        CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED to "MISSED"
                        CallLog.Calls.REJECTED_TYPE -> CallDirection.MISSED to "DECLINED"
                        CallLog.Calls.BLOCKED_TYPE -> CallDirection.MISSED to "BLOCKED"
                        else -> CallDirection.OUTGOING to "CELLULAR"
                    }

                    logs.add(
                        CallHistoryItem(
                            id = id,
                            contactName = cachedName,
                            phoneNumber = number,
                            direction = direction,
                            statusLabel = statusLabel,
                            timestampMillis = date,
                            durationSeconds = duration,
                            isSystemLog = true,
                        )
                    )
                }
            }
        }
        logs
    }

    @SuppressLint("MissingPermission")
    suspend fun deleteSystemCallLogEntry(id: Long): Boolean = withContext(Dispatchers.IO) {
        if (!hasWriteCallLogPermission()) return@withContext false
        runCatching {
            context.contentResolver.delete(
                CallLog.Calls.CONTENT_URI,
                "${CallLog.Calls._ID} = ?",
                arrayOf(id.toString()),
            ) > 0
        }.getOrDefault(false)
    }

    @SuppressLint("MissingPermission")
    suspend fun clearSystemCallLog(): Boolean = withContext(Dispatchers.IO) {
        if (!hasWriteCallLogPermission()) return@withContext false
        runCatching {
            context.contentResolver.delete(CallLog.Calls.CONTENT_URI, null, null) >= 0
        }.getOrDefault(false)
    }

    companion object {
        fun normalizeNumber(input: String): String {
            val trimmed = input.trim()
            val hasPlus = trimmed.startsWith("+")
            val digitsOnly = trimmed.filter { it.isDigit() }
            return if (hasPlus && digitsOnly.isNotEmpty()) "+$digitsOnly" else digitsOnly
        }

        fun numbersMatch(a: String, b: String): Boolean {
            val digitsA = a.filter { it.isDigit() }
            val digitsB = b.filter { it.isDigit() }
            if (digitsA.isEmpty() || digitsB.isEmpty()) return false
            if (digitsA == digitsB) return true
            if (digitsA.length >= 7 && digitsB.length >= 7) {
                return digitsA.takeLast(7) == digitsB.takeLast(7)
            }
            return false
        }
    }
}
