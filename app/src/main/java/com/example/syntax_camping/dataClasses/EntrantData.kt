package com.example.syntax_camping.dataClasses

/**
 * @author Sorachat Chaichana
 * A "subclass" of the User data class
 * Responsible for storing a user's "entrant" responsibilities,
 * including their reservations, lottery entries, and pending reservation entries.
 * @property reservationIds Keeps track of Firebase's reservation Ids.
 * @property lotteryEntryIds Keeps track of Firebase's lottery Ids (that entrant entered).
 * @property pendingEntryIds Keeps track of Firebase's pendingConfirmation Ids (for winners).
 */
data class EntrantData(
   val reservationIds: MutableList<String> = mutableListOf(),
   val lotteryEntryIds: MutableList<String> = mutableListOf(),
   val pendingEntryIds: MutableList<String> = mutableListOf()
) {}