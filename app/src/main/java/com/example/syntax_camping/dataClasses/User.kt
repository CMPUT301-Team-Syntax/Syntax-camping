package com.example.syntax_camping.dataClasses

/**
 * @author Sorachat Chaichana
 * Represents a user of the application, including their personal information
 * and role-specific data.
 *
 * A user can act as both an entrant and a campsite owner simultaneously.
 * Each user's identity is uniquely identified by their immutable user ID.
 *
 * @property userId The unique and immutable identifier of the user.
 * @property name The user's display name.
 * @property email The user's email address.
 * @property phoneNumber The user's contact phone number.
 * @property entrantData The user's entrant-specific data, including reservations
 * and lottery entries. Null if unavailable.
 * @property ownerData The user's owner-specific data, including owned campsites
 * and lotteries. Null if unavailable.
 * @property profileImageUrl The download URL of the user's profile picture.
 * An empty string indicates that no profile picture is assigned.
 */


data class User(
    val userId: String,
    var name: String,
    var email: String,
    var phoneNumber: String,
    val entrantData: EntrantData? = null,
    val ownerData: OwnerData? = null,
    val profileImageUrl: String = ""   // download url of the user's profile picture, "" = none
)