package com.example.syntax_camping.dataClasses

import com.example.syntax_camping.Campsite

/**
 * @author Sorachat Chaichana
 * A "subclass" of the User data class
 * Responsible for storing a user's "owner" responsibilities,
 * including the lotteries they host and their campsites.
 * @property lotteryIds Keeps track of Firebase's lottery Ids.
 * @property campsiteIds Keeps track of Firebase's campsite Ids.
 */
data class OwnerData(
    var lotteryIds: MutableList<String> = mutableListOf(),
    var campsiteIds: MutableList<String>  = mutableListOf()
) {}