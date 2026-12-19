package com.medio.player.ui.screens.player

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.annotation.RequiresApi
import com.medio.player.R

enum class PipActionType(val actionString: String, val requestCode: Int) {
    SEEK_BACK("com.medio.player.PIP_SEEK_BACK", 101),
    PREVIOUS("com.medio.player.PIP_PREVIOUS", 102),
    PLAY_PAUSE("com.medio.player.PIP_PLAY_PAUSE", 103),
    NEXT("com.medio.player.PIP_NEXT", 104),
    SEEK_FORWARD("com.medio.player.PIP_SEEK_FORWARD", 105);

    companion object {
        fun fromAction(action: String?): PipActionType? =
            entries.firstOrNull { it.actionString == action }
    }
}

data class PipActionState(
    val isPlaying: Boolean = false,
    val hasPreviousVideo: Boolean = false,
    val hasNextVideo: Boolean = false,
    val seekSeconds: Int = 10
)

/**
 * Pure planner for Android Picture-in-Picture RemoteActions.
 * Respects OS max action count and avoids showing dead Previous/Next buttons
 * when the current video has no queue neighbors.
 */
object PipActionPlanner {

    fun planActions(state: PipActionState, maxActions: Int): List<PipActionType> {
        if (maxActions <= 0) return emptyList()
        if (maxActions == 1) return listOf(PipActionType.PLAY_PAUSE)
        if (maxActions == 2) return listOf(PipActionType.SEEK_BACK, PipActionType.PLAY_PAUSE)

        if (maxActions >= 5 && (state.hasPreviousVideo || state.hasNextVideo)) {
            return buildList {
                if (state.hasPreviousVideo) add(PipActionType.PREVIOUS)
                add(PipActionType.SEEK_BACK)
                add(PipActionType.PLAY_PAUSE)
                add(PipActionType.SEEK_FORWARD)
                if (state.hasNextVideo) add(PipActionType.NEXT)
            }.take(maxActions)
        }

        // Standard 3-slot (or 4-slot) PiP layout
        val leftAction = if (state.hasPreviousVideo) PipActionType.PREVIOUS else PipActionType.SEEK_BACK
        val rightAction = if (state.hasNextVideo) PipActionType.NEXT else PipActionType.SEEK_FORWARD
        return listOf(leftAction, PipActionType.PLAY_PAUSE, rightAction).take(maxActions)
    }
}

interface PipCommandCallbacks {
    fun onTogglePlayPause()
    fun onPrevious()
    fun onNext()
    fun onSeekBy(deltaMs: Long)
}

/**
 * Guards PiP action execution against duplicate broadcasts, stale session intents,
 * and unsupported queue commands.
 */
class PipCommandDispatcher(
    private val expectedSessionToken: String,
    private val minIntervalMs: Long = 150L,
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) {
    private var lastAction: PipActionType? = null
    private var lastDispatchTimeMs: Long = 0L

    fun dispatch(
        action: String?,
        sessionToken: String?,
        state: PipActionState,
        callbacks: PipCommandCallbacks
    ): Boolean {
        if (sessionToken != null && sessionToken != expectedSessionToken) {
            return false
        }
        val type = PipActionType.fromAction(action) ?: return false

        val now = nowMs()
        if (lastAction == type && (now - lastDispatchTimeMs) < minIntervalMs) {
            return false
        }

        val executed = when (type) {
            PipActionType.PLAY_PAUSE -> {
                callbacks.onTogglePlayPause()
                true
            }
            PipActionType.PREVIOUS -> {
                if (!state.hasPreviousVideo) return false
                callbacks.onPrevious()
                true
            }
            PipActionType.NEXT -> {
                if (!state.hasNextVideo) return false
                callbacks.onNext()
                true
            }
            PipActionType.SEEK_BACK -> {
                val delta = -(state.seekSeconds.coerceAtLeast(1) * 1000L)
                callbacks.onSeekBy(delta)
                true
            }
            PipActionType.SEEK_FORWARD -> {
                val delta = state.seekSeconds.coerceAtLeast(1) * 1000L
                callbacks.onSeekBy(delta)
                true
            }
        }

        if (executed) {
            lastAction = type
            lastDispatchTimeMs = now
        }
        return executed
    }

    companion object {
        const val EXTRA_SESSION_TOKEN = "pip_session_token"
    }
}

object PipParamsHelper {

    @RequiresApi(Build.VERSION_CODES.O)
    fun buildParams(
        activity: Activity,
        state: PipActionState,
        sessionToken: String,
        autoEnterEnabled: Boolean,
        aspectRatio: Rational = Rational(16, 9)
    ): PictureInPictureParams {
        val maxActions = runCatching { activity.maxNumPictureInPictureActions }.getOrDefault(3)
        val planned = PipActionPlanner.planActions(state, maxActions)
        val actions = planned.map { buildRemoteAction(activity, it, state, sessionToken) }

        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(aspectRatio)
            .setActions(actions)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(autoEnterEnabled && state.isPlaying)
        }
        return builder.build()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun buildRemoteAction(
        context: Context,
        type: PipActionType,
        state: PipActionState,
        sessionToken: String
    ): RemoteAction {
        val intent = Intent(type.actionString)
            .setPackage(context.packageName)
            .putExtra(PipCommandDispatcher.EXTRA_SESSION_TOKEN, sessionToken)

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            type.requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val (iconRes, title) = when (type) {
            PipActionType.PLAY_PAUSE -> if (state.isPlaying) {
                R.drawable.ic_pip_pause to "Pause"
            } else {
                R.drawable.ic_pip_play to "Play"
            }
            PipActionType.PREVIOUS -> R.drawable.ic_pip_previous to "Previous"
            PipActionType.NEXT -> R.drawable.ic_pip_next to "Next"
            PipActionType.SEEK_BACK -> R.drawable.ic_pip_replay to "Rewind ${state.seekSeconds}s"
            PipActionType.SEEK_FORWARD -> R.drawable.ic_pip_forward to "Forward ${state.seekSeconds}s"
        }

        return RemoteAction(
            Icon.createWithResource(context, iconRes),
            title,
            title,
            pendingIntent
        ).apply {
            isEnabled = when (type) {
                PipActionType.PREVIOUS -> state.hasPreviousVideo
                PipActionType.NEXT -> state.hasNextVideo
                else -> true
            }
        }
    }
}
