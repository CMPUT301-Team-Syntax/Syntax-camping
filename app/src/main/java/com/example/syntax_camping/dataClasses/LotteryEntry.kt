package com.example.syntax_camping.dataClasses

import com.example.syntax_camping.Campsite
import com.google.firebase.Timestamp

/**
 * this is a data class that stores info pertenet to lottery entries
 *
 * @author Luke
 */
data class LotteryEntry(
    val userId: String,

    val joined: Timestamp
) {}