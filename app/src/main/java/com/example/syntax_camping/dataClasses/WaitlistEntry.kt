package com.example.syntax_camping.dataClasses
import com.google.firebase.Timestamp
/*
* HTis is a class that just stores info related to a person on the waitlist post lottery draw
* @author Luke
 */
//handles entries in the database lotteries colletion of those users on the waitlist
class WaitlistEntry( joinedTimestamp: Timestamp, status: String?, userId: String) {

    val status = status
    val userID = userId
}