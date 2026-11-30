/* Defines the notification events accepted by the local inbox. */

package com.example.syntax_camping.dataClasses

/**
 * Describes a successful notification event before it is rendered by the local inbox.
 *
 * @author Zelin Zeng
 */
sealed interface NotificationData {
    /** Stable identifier for the event, shared by retries or repeated reads. */
    val id: String

    /**
     * Carries a registration result so the inbox can choose the lottery or waitlist wording.
     *
     * @property id Stable identifier used to avoid displaying the same event twice.
     * @property subject Campsite or lottery name. May be blank when no name is available.
     * @property joinedWaitlist Whether the user joined the waitlist.
     * @author Zelin Zeng
     */
    data class LotteryJoined(
        override val id: String,
        val subject: String,
        val joinedWaitlist: Boolean
    ) : NotificationData

    /**
     * Carries preformatted notification text from an event such as a lottery result.
     *
     * @property id Stable identifier used to avoid displaying the same event twice.
     * @property title Heading displayed in the banner and inbox.
     * @property message Body displayed in the banner and inbox.
     * @author Zelin Zeng
     */
    data class Message(
        override val id: String,
        val title: String,
        val message: String
    ) : NotificationData
}
