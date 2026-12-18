package com.medio.player.core.utils

import android.app.RecoverableSecurityException
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.result.IntentSenderRequest

sealed class DeleteMediaResult {
    data object Deleted : DeleteMediaResult()
    data class NeedsConfirmation(val intentSenderRequest: IntentSenderRequest) : DeleteMediaResult()
    data class Failed(val message: String) : DeleteMediaResult()
}

object MediaDeleteHelper {

    fun requestDelete(context: Context, uris: List<Uri>): DeleteMediaResult {
        if (uris.isEmpty()) return DeleteMediaResult.Failed("No media selected.")
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val pendingIntent = MediaStore.createDeleteRequest(context.contentResolver, uris)
                DeleteMediaResult.NeedsConfirmation(
                    IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                )
            } else {
                var deletedCount = 0
                for (uri in uris) {
                    deletedCount += context.contentResolver.delete(uri, null, null)
                }
                if (deletedCount > 0) DeleteMediaResult.Deleted
                else DeleteMediaResult.Failed("File could not be deleted.")
            }
        } catch (e: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && e is RecoverableSecurityException) {
                DeleteMediaResult.NeedsConfirmation(
                    IntentSenderRequest.Builder(e.userAction.actionIntent.intentSender).build()
                )
            } else {
                DeleteMediaResult.Failed(e.localizedMessage ?: "Permission denied while deleting media.")
            }
        } catch (e: Exception) {
            DeleteMediaResult.Failed(e.localizedMessage ?: "Unable to delete media.")
        }
    }
}
