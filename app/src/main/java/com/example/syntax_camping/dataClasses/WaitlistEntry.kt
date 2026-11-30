package com.example.syntax_camping.dataClasses
import com.google.firebase.Timestamp/**
 * HTis is a class that just stores info related to a person on the waitlist post lottery draw.
 *
 * @author Luke
 */
class WaitlistEntry( joinedTimestamp: Timestamp, status: String?, userId: String) {

    val status = status
    val userID = userId
}