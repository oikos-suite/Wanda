package com.wander.android.core.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import com.wander.android.MainActivity
import com.wander.android.R
import com.wander.android.data.model.ArtistRelease
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Says that somebody the user follows has put something out.
 *
 * Its own channel, separate from `wanda_friends`: this is the one notification in the app the user
 * asked for by name, artist by artist, and it should be silenceable without also silencing a friend
 * request. `IMPORTANCE_DEFAULT` because it is the point of having subscribed.
 *
 * More than a handful at once is one notification that lists them. A Friday when half the artists
 * followed put something out otherwise means a screenful of near-identical rows to swipe through.
 */
@Singleton
internal class ArtistReleaseNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val pictures: NotificationAvatars
) {
    private val manager: NotificationManager? get() = context.getSystemService(NotificationManager::class.java)

    /** Whether a notification posted now would be seen: Wanda's are allowed, and this kind is not turned off. */
    fun canPost(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
        manager?.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE

    /** Posts [releases], answering whether they were. Those that were not are still news next time. */
    suspend fun notifyReleases(releases: List<ArtistRelease>): Boolean {
        if (releases.isEmpty() || !canPost()) return false
        ensureChannel()
        // Tagged by record, or by the newest one of a list: a hash used as an id could land on
        // another notification's and replace it.
        val posts = if (releases.size <= INDIVIDUAL_LIMIT) {
            releases.map { it.id to single(it) }
        } else {
            listOf("list:${releases.first().id}" to summary(releases))
        }
        return try {
            posts.forEach { (tag, notification) -> manager?.notify(tag, RELEASE_ID, notification) }
            true
        } catch (e: SecurityException) {
            // Refused between the check above and now.
            Log.i(TAG, "a release notification was refused: ${e.javaClass.simpleName}")
            false
        }
    }

    private suspend fun single(release: ArtistRelease): Notification {
        val cover = release.artworkUrl?.let { pictures.load(it, COVER_PX) }
        return builder(release.artist, context.getString(release.kind.announcement, release.title))
            .apply { cover?.let { setLargeIcon(it) } }
            .build()
    }

    /** No cover: it stands for several records, and one of their sleeves would speak for the rest. */
    private fun summary(releases: List<ArtistRelease>): Notification {
        val artists = releases.map { it.artist }.distinct()
        val title = context.resources.getQuantityString(R.plurals.notif_new_releases, releases.size, releases.size)
        val body = when (artists.size) {
            1 -> context.getString(R.string.notif_releases_from_one, artists[0])
            2 -> context.getString(R.string.notif_releases_from_two, artists[0], artists[1])
            else -> context.resources.getQuantityString(
                R.plurals.notif_releases_from_many,
                artists.size - 2,
                artists[0],
                artists[1],
                artists.size - 2
            )
        }
        val list = NotificationCompat.InboxStyle()
        releases.take(LISTED).forEach { release ->
            list.addLine(context.getString(R.string.notif_release_line, release.artist, release.title))
        }
        if (releases.size > LISTED) list.setSummaryText(body)
        return builder(title, body).setStyle(list).build()
    }

    private fun builder(title: String, body: String) =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sync)
            .setColor(context.getColor(R.color.notification_accent))
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            // Records come out at midnight and are found soon after. That can wait for the morning
            // to be seen; it is not worth waking anybody for.
            .setSilent(isNight(LocalTime.now()))
            .setContentIntent(activityIntent())

    /**
     * Opens the app on Activity, where the release is also listed.
     *
     * Explicit, naming `MainActivity`, so it does not depend on a manifest filter; `FLAG_IMMUTABLE`
     * because nothing receiving it should rewrite it, and API 34 refuses a PendingIntent declaring
     * neither.
     */
    private fun activityIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = ACTIVITY_URI.toUri()
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            ACTIVITY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannel() {
        val manager = manager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_release_channel),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
    }

    internal companion object {
        private const val TAG = "ArtistReleaseNotifier"
        private const val CHANNEL_ID = "wanda_new_releases"
        private const val RELEASE_ID = 44_000
        private const val ACTIVITY_REQUEST_CODE = 4401
        private const val ACTIVITY_URI = "wanda://inbox"

        /** Past this, one list. See the note on the class. */
        private const val INDIVIDUAL_LIMIT = 3

        /** How many lines the shade draws in an expanded list. */
        private const val LISTED = 6

        /** Comfortably above what the shade draws a large icon at, on any density. */
        private const val COVER_PX = 256

        private val NIGHT_STARTS: LocalTime = LocalTime.of(22, 0)
        private val NIGHT_ENDS: LocalTime = LocalTime.of(8, 0)

        fun isNight(time: LocalTime): Boolean = time >= NIGHT_STARTS || time < NIGHT_ENDS
    }
}
