/* Loads paginated notification audit records from Cloud Functions for the admin UI. */

package com.example.syntax_camping.dataClasses

import com.google.firebase.functions.FirebaseFunctions
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Specifies whether the log is scoped to one campsite or to an owner's campsites.
 *
 * @property route Value shared by navigation and the audit endpoint.
 * @author Zelin Zeng
 */
internal enum class NotificationLogScope(val route: String) {
    CAMPSITE("campsite"),
    OWNER("owner")
}

/**
 * Represents one event in an administrator's notification log.
 *
 * @property id Stable audit record identifier.
 * @property campsiteId Campsite identifier used to group owner logs.
 * @property campsiteName Display name recorded for the campsite.
 * @property title Notification heading.
 * @property message Notification body.
 * @property occurredAt Event time in milliseconds since the Unix epoch.
 * @author Zelin Zeng
 */
internal data class NotificationLogEntry(
    val id: String,
    val campsiteId: String,
    val campsiteName: String,
    val title: String,
    val message: String,
    val occurredAt: Long
)

/**
 * Identifies the last record of a page so equal timestamps can be paginated reliably.
 *
 * @property id Last record's document identifier.
 * @property occurredAt Last record's timestamp in epoch milliseconds.
 * @author Zelin Zeng
 */
internal data class NotificationLogCursor(val id: String, val occurredAt: Long)

/**
 * Holds the scope's display name and a page of records returned by the audit endpoint.
 *
 * @property name Display name of the campsite or owner.
 * @property rows Audit records included in this page.
 * @property next Cursor for the following page, or null at the end of the log.
 * @author Zelin Zeng
 */
internal data class NotificationLogPage(
    val name: String,
    val rows: List<NotificationLogEntry>,
    val next: NotificationLogCursor? = null
)

/**
 * Keeps callable-function arguments and response parsing outside the admin screens.
 *
 * @author Zelin Zeng
 */
internal class AdminNotificationLogsRepository {
    private val functions = FirebaseFunctions.getInstance("northamerica-northeast1")

    /**
     * Loads one page from the server, which checks the caller's administrator permissions.
     *
     * @param scope Whether to query a campsite or owner.
     * @param id Identifier of the campsite or owner.
     * @param cursor Previous page's cursor, or null to start at the newest event.
     * @return The decoded page or a failure from the request or response parser.
     */
    suspend fun load(
        scope: NotificationLogScope,
        id: String,
        cursor: NotificationLogCursor?
    ): Result<NotificationLogPage> = suspendCancellableCoroutine { continuation ->
        val arguments = mutableMapOf<String, Any>("scope" to scope.route, "id" to id)
        cursor?.let { arguments["cursor"] = mapOf("id" to it.id, "occurredAt" to it.occurredAt) }
        functions.getHttpsCallable("getAdminNotificationLogs").call(arguments)
            .addOnSuccessListener { result ->
                continuation.resume(runCatching { parsePage(result.data) })
            }
            .addOnFailureListener { exception ->
                continuation.resume(Result.failure(exception))
            }
    }

    private fun parsePage(value: Any?): NotificationLogPage {
        val page = value as? Map<*, *> ?: error("Invalid notification log page")
        val rows = (page["rows"] as? List<*> ?: error("Invalid notification log rows")).map { value ->
            val row = value as? Map<*, *> ?: error("Invalid notification log row")
            NotificationLogEntry(
                id = row["id"] as String,
                campsiteId = row["campsiteId"] as String,
                campsiteName = row["campsiteName"] as String,
                title = row["title"] as String,
                message = row["message"] as String,
                occurredAt = (row["occurredAt"] as Number).toLong()
            )
        }
        val next = (page["next"] as? Map<*, *>)?.let {
            NotificationLogCursor(it["id"] as String, (it["occurredAt"] as Number).toLong())
        }
        return NotificationLogPage(page["name"] as String, rows, next)
    }
}
