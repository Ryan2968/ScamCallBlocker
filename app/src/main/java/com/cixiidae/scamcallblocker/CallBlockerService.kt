package com.cixiidae.scamcallblocker

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService

class CallBlockerService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val sharedPrefs = getSharedPreferences("ScamCallPrefs", Context.MODE_PRIVATE)
        val isEnabled = sharedPrefs.getBoolean("is_blocking_enabled", true)

        // Fast-fail optimizations: Ensure we only process incoming calls when enabled
        if (!isEnabled || callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            return allowCall(callDetails)
        }

        val phoneNumber = callDetails.handle?.schemeSpecificPart
        if (phoneNumber.isNullOrBlank()) {
            return allowCall(callDetails)
        }

        val blockPrefix = sharedPrefs.getString("block_prefix", "660") ?: "660"
        if (blockPrefix.isEmpty()) {
            return allowCall(callDetails) // Nothing to block
        }

        // Clean standardizations: handle international and standard US inputs consistently
        val normalizedNumber = phoneNumber.removePrefix("+").let { num ->
            if (num.length == 11 && num.startsWith("1")) num.drop(1) else num
        }

        val isTargetPrefix = normalizedNumber.startsWith(blockPrefix)

        if (isTargetPrefix && !isNumberInContacts(phoneNumber)) {
            rejectCall(callDetails)
        } else {
            allowCall(callDetails)
        }
    }

    private fun allowCall(callDetails: Call.Details) {
        respondToCall(callDetails, CallResponse.Builder().build())
    }

    private fun rejectCall(callDetails: Call.Details) {
        val response = CallResponse.Builder()
            .setDisallowCall(true)
            .setRejectCall(true)
            .setSkipNotification(true)
            .setSkipCallLog(false)
            .build()
        respondToCall(callDetails, response)
    }

    private fun isNumberInContacts(number: String): Boolean {
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        val projection = arrayOf(ContactsContract.PhoneLookup._ID)

        return try {
            contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        } catch (e: Exception) {
            // Failsafe: Let call through if query fails or permissions drop
            false
        }
    }
}