package com.example.syntax_camping.screens.ownerScreens.lotteryScreens.lotteryList

/**
 * What the lottery screen offers a visitor, based on the lottery's status.
 *
 * - [CAN_ENTER_LOTTERY]: the lottery is accepting entries
 * - [CAN_JOIN_WAITLIST]: the draw is done and the waitlist is open
 * - [ENDED]: the lottery is complete
 * - [NONE]: unknown or missing status, nothing is offered
 *
 * @author Uchenna Ibeziako
 */
enum class LotteryJoinState { CAN_ENTER_LOTTERY, CAN_JOIN_WAITLIST, ENDED, NONE }

/**
 * Turns a lottery status string into a [LotteryJoinState].
 *
 * A plain function, so it can be unit tested with plain JUnit.
 *
 * @param status "initialAccepting", "booking", "complete" or anything else / null
 * @return the matching join state
 * @author Uchenna Ibeziako
 */
fun lotteryJoinState(status: String?): LotteryJoinState = when (status) {
    "initialAccepting" -> LotteryJoinState.CAN_ENTER_LOTTERY
    "booking" -> LotteryJoinState.CAN_JOIN_WAITLIST
    "complete" -> LotteryJoinState.ENDED
    else -> LotteryJoinState.NONE
}