package com.example.syntax_camping.screens.ownerScreens.lotteryScreens

import com.example.syntax_camping.Campsite
import com.example.syntax_camping.dataClasses.Lottery
import com.example.syntax_camping.dataClasses.dateConverterToLong

/**
 * Checks the lottery form and, when it is valid, creates (or updates) the lottery.
 *
 * The first date/time is the DRAW (the countdown ends there). The second is the LAST DAY TO BOOK for
 * winners and waitlisters. The lottery is open for entries from the moment it is created.
 * On success every selected campsite is linked to the lottery and receives the offered dates.
 *
 * @param editingLotteryId id of the lottery being edited, or null when creating a new one
 * @param name lottery name
 * @param drawDay day of the draw
 * @param drawMonth month of the draw (1 to 12)
 * @param drawYear year of the draw
 * @param drawHour hour of the draw (0 to 23)
 * @param drawMinute minute of the draw
 * @param bookByDay day of the last time to book
 * @param bookByMonth month of the last time to book
 * @param bookByYear year of the last time to book
 * @param bookByHour hour of the last time to book
 * @param bookByMinute minute of the last time to book
 * @param numWinnersText number of winners, as typed
 * @param capacity capacity as typed; empty means unlimited
 * @param selectedCampsites the campsites in the lottery
 * @param lotteryDates the dates offered by the lottery (dd/MM/yy)
 * @param ownerId the creating owner's id
 * @param isJoinable true when other owners may add their campsites
 * @return Pair(true, "") on success, or Pair(false, message) with what is wrong
 * @author Uchenna Ibeziako
 */
fun validateAndCreateLottery(
    editingLotteryId: String? = null,
    name: String,
    drawDay: String,
    drawMonth: String,
    drawYear: String,
    drawHour: String,
    drawMinute: String,
    bookByDay: String,
    bookByMonth: String,
    bookByYear: String,
    bookByHour: String,
    bookByMinute: String,
    numWinnersText: String,
    capacity: String,
    selectedCampsites: MutableList<Campsite>,
    lotteryDates: List<String> = emptyList(),
    ownerId: String = "",
    isJoinable: Boolean = false

): Pair<Boolean, String> {
    val myName = name.trim()
    val dDay = drawDay.toIntOrNull()
    val dMonth = drawMonth.toIntOrNull()
    val dYear = drawYear.toIntOrNull()
    val dHour = drawHour.toIntOrNull()
    val dMin = drawMinute.toIntOrNull()

    val bDay = bookByDay.toIntOrNull()
    val bMonth = bookByMonth.toIntOrNull()
    val bYear = bookByYear.toIntOrNull()
    val bHour = bookByHour.toIntOrNull()
    val bMin = bookByMinute.toIntOrNull()

    val parsedWinners = numWinnersText.toIntOrNull()
    // an empty capacity box means "no limit"
    val lotCapacity = if (capacity.isEmpty()) {
        null
    } else {
        capacity.toIntOrNull()
    }

    if (myName.isEmpty()) {
        return Pair(false, "No name given to lottery")
    }
    if (myName.length < 2) {
        return Pair(false, "Lottery name must be 50 characters or fewer")
    }

    if (dDay == null || dMonth == null || dYear == null || dHour == null || dMin == null ||
        bDay == null || bMonth == null || bYear == null || bHour == null || bMin == null ||
        parsedWinners == null
    ) {
        return Pair(false, "All date and winner fields must be valid numbers")
    }

    if (parsedWinners <= 0) {
        return Pair(false, "Number of winners must be greater than 0")
    }

    if (selectedCampsites.isEmpty()) {
        return Pair(false, "There are no campsites in the lottery")
    }

    val dateLongConverter = dateConverterToLong()
    val endTimeLottery = dateLongConverter.convertDateToLong(dYear, dMonth, dDay, dHour, dMin)   // the draw
    val endTimeBooking = dateLongConverter.convertDateToLong(bYear, bMonth, bDay, bHour, bMin)   // last time to book

    if (endTimeBooking <= endTimeLottery) {
        return Pair(false, "The last day to book must be after the draw")
    }

    val newLottery = Lottery(
        endTimeLottery = endTimeLottery,
        endTimeBooking = endTimeBooking,
        numWinners = parsedWinners,
        campsites = selectedCampsites,
        capacity = lotCapacity,
        name = myName,
        status = null
    )

    if (editingLotteryId != null) {
        newLottery.lotteryId = editingLotteryId
    }

    newLottery.lotteryDates = lotteryDates
    newLottery.startTime = 0L   // no separate opening time: entries are open as soon as the lottery exists
    newLottery.ownerId = ownerId
    newLottery.isJoinable = isJoinable
    val success = newLottery.createLotteryTimer()

    if (!success) {
        return Pair(false, "Invalid dates: times cannot be in the past or close dates overlap")
    }

    selectedCampsites.forEach { campsite ->
        campsite.updateLotteryId(newLottery.lotteryId)
    }

    // every campsite in the lottery gets the dates the owner picked
    if (lotteryDates.isNotEmpty()) {
        selectedCampsites.forEach { campsite -> campsite.addLotteryDates(lotteryDates) }
    }

    return Pair(true, "")
}