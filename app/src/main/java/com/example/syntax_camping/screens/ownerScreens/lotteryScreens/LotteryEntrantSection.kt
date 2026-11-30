package com.example.syntax_camping.screens.ownerScreens.lotteryScreens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.syntax_camping.Database
import com.example.syntax_camping.UserViewModel
import com.example.syntax_camping.dataClasses.EntrantData
import com.example.syntax_camping.dataClasses.Lottery
import com.example.syntax_camping.dataClasses.LotteryEntry
import com.example.syntax_camping.dataClasses.lotteryRepository
import com.example.syntax_camping.screens.ownerScreens.lotteryScreens.lotteryList.LotteryJoinState
import com.example.syntax_camping.screens.ownerScreens.lotteryScreens.lotteryList.lotteryJoinState
import com.google.firebase.Timestamp

@Composable
fun LotteryEntrantSection(
    lottery: Lottery,
    userId: String,
    userViewModel: UserViewModel? = null,
    onChanged: () -> Unit = {}
) {
    val db = remember { Database() }
    val repo = remember { lotteryRepository() }
    val effectiveUserId = remember(userId, userViewModel) {
        userViewModel?.deviceId?.takeIf { it.isNotBlank() } ?: userId
    }

    var hasJoinedEntry by remember { mutableStateOf(false) }
    var hasJoinedWaitlist by remember { mutableStateOf(false) }
    var isActionLoading by remember { mutableStateOf(false) }
    var popupMessage by remember { mutableStateOf<String?>(null) }
    var entryCount by remember { mutableIntStateOf(0) }
    var waitlistCount by remember { mutableIntStateOf(0) }

    fun refreshStatus() {
        val id = lottery.lotteryId
        if (id.isNotBlank() && effectiveUserId.isNotBlank()) {
            db.hasUserJoinedLottery(id, effectiveUserId) { joined ->
                hasJoinedEntry = joined
            }
            repo.getEntries(id) { entries ->
                entryCount = entries.size
                if (entries.any { it.userId == effectiveUserId }) {
                    hasJoinedEntry = true
                }
            }
            repo.getWaitlist(id) { waitlist ->
                waitlistCount = waitlist.size
                hasJoinedWaitlist = waitlist.any { it.userID == effectiveUserId }
            }
        }
    }

    fun syncUserEntry(joined: Boolean) {
        val vm = userViewModel ?: return
        val u = vm.currentUser ?: return
        val targetId = vm.deviceId.ifBlank { effectiveUserId }
        if (targetId.isBlank()) return
        val old = u.entrantData ?: EntrantData()
        val ids = if (joined) {
            (old.lotteryEntryIds + lottery.lotteryId).distinct()
        } else {
            old.lotteryEntryIds - lottery.lotteryId
        }
        db.updateUser(targetId, u.copy(entrantData = old.copy(lotteryEntryIds = ids.toMutableList()))) {
            vm.refreshCurrentUser()
        }
    }

    LaunchedEffect(lottery.lotteryId, effectiveUserId) {
        refreshStatus()
    }

    val nowMillis = System.currentTimeMillis()
    val joinState = lotteryJoinState(lottery.status)
    val isLotteryFull = lottery.capacity != null && entryCount >= lottery.capacity!!
    val isPastCutoffTime = (lottery.endTimeLottery > 0L && nowMillis >= lottery.endTimeLottery) ||
            (lottery.endTimeBooking > 0L && nowMillis >= lottery.endTimeBooking)

    val isCompletelyClosed = joinState == LotteryJoinState.ENDED ||
            (lottery.endTimeBooking > 0L && nowMillis >= lottery.endTimeBooking && lottery.status.equals("ended", ignoreCase = true))

    val shouldUseWaitlist = !isCompletelyClosed &&
            (joinState == LotteryJoinState.CAN_JOIN_WAITLIST || isLotteryFull || isPastCutoffTime)

    val isUserInActiveSlot = if (shouldUseWaitlist) hasJoinedWaitlist else hasJoinedEntry

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            isCompletelyClosed -> {
                Text(
                    text = "Lottery ended",
                    color = Color(0xFFA13F3F),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            joinState == LotteryJoinState.CAN_ENTER_LOTTERY ||
                    joinState == LotteryJoinState.CAN_JOIN_WAITLIST ||
                    shouldUseWaitlist -> {
                if (isActionLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("lotteryActionLoading")
                    )
                } else if (isUserInActiveSlot) {
                    Button(
                        onClick = {
                            if (effectiveUserId.isBlank()) return@Button
                            isActionLoading = true
                            val entry = LotteryEntry(userId = effectiveUserId, joined = Timestamp.now())
                            if (shouldUseWaitlist) {
                                repo.removeFromWaitlist(lottery.lotteryId, effectiveUserId) { success ->
                                    isActionLoading = false
                                    if (success) {
                                        hasJoinedWaitlist = false
                                        popupMessage = "Leave Successful"
                                        refreshStatus()
                                        syncUserEntry(false)
                                        onChanged()
                                    } else {
                                        popupMessage = "Unable to leave waitlist."
                                    }
                                }
                            } else {
                                db.removeLotteryEntry(lottery.lotteryId, entry) { success ->
                                    isActionLoading = false
                                    if (success) {
                                        hasJoinedEntry = false
                                        popupMessage = "Leave Successful"
                                        refreshStatus()
                                        syncUserEntry(false)
                                        onChanged()
                                    } else {
                                        popupMessage = "Unable to leave lottery."
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("leaveLotteryButton"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = if (shouldUseWaitlist) "Leave Waitlist" else "Leave Lottery",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            if (effectiveUserId.isBlank()) return@Button
                            isActionLoading = true
                            val entry = LotteryEntry(userId = effectiveUserId, joined = Timestamp.now())
                            if (shouldUseWaitlist) {
                                repo.addToWaitlist(lottery.lotteryId, entry) { success ->
                                    isActionLoading = false
                                    if (success) {
                                        hasJoinedWaitlist = true
                                        popupMessage = "Joined Waitlist"
                                        refreshStatus()
                                        syncUserEntry(true)
                                        onChanged()
                                    } else {
                                        popupMessage = "Unable to join waitlist."
                                        refreshStatus()
                                    }
                                }
                            } else {
                                db.addLotteryEntry(lottery.lotteryId, entry) { success ->
                                    isActionLoading = false
                                    if (success) {
                                        hasJoinedEntry = true
                                        popupMessage = "Join Successful"
                                        refreshStatus()
                                        syncUserEntry(true)
                                        onChanged()
                                    } else {
                                        popupMessage = "Lottery is at full capacity"
                                        refreshStatus()
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("joinLotteryButton"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF2C9C9)),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = if (shouldUseWaitlist) "Click to join waitlist!!" else "Click to enter lottery!!",
                            color = Color.Black,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            else -> {}
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (popupMessage != null) {
        AlertDialog(
            onDismissRequest = { popupMessage = null },
            modifier = Modifier.testTag("lotteryStatusPopup"),
            title = { Text(text = popupMessage!!) },
            text = { Text(text = popupMessage!!) },
            confirmButton = {
                TextButton(
                    onClick = { popupMessage = null },
                    modifier = Modifier.testTag("lotteryStatusPopupOk")
                ) {
                    Text("OK")
                }
            }
        )
    }
}