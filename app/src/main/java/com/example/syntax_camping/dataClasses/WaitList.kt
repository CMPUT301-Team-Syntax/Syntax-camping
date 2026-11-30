package com.example.syntax_camping.dataClasses

import com.example.syntax_camping.Campsite
import com.google.firebase.Timestamp

/**
 * Manages the waitlist for a [Campsite], tracking the join timestamp and the list of
 * waitlisted user IDs.
 *
 * @property campsite The campsite associated with this waitlist.
 * @property joined The timestamp when the waitlist entry or list was created.
 * @author Luke
 */
class WaitList(
    val campsite: Campsite,
    val joined: Timestamp
) {
    //Contains a list of Entrant class because we need to access their name.
    private var waitlist = mutableListOf<String>()

    fun addUser(entrantId: String) {
        waitlist.add(entrantId)
    }

    fun removeUser(entrantId: String) {
        waitlist.remove(entrantId)
    }

    fun getListWinners(){
        //Todo
    }

}