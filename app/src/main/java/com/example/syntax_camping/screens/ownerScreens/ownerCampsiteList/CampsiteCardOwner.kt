package com.example.syntax_camping.screens.ownerScreens.ownerCampsiteList

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.syntax_camping.Campsite
import com.example.syntax_camping.R
import com.example.syntax_camping.dataClasses.DeleteRepository
import com.example.syntax_camping.dataClasses.Lottery
import com.example.syntax_camping.dataClasses.lotteryRepository
import com.example.syntax_camping.screens.CampsiteThumbnail
import com.example.syntax_camping.screens.Rating

/**
 * Owner version of the campsite card with the owner's three-dot menu.
 *
 * Shows the owner's location label when there is one. The menu offers update, delete (with its own
 * confirmation unless [onDeleteClick] is given), view lotteries, and lottery actions when supplied.
 *
 * Test tags: `campsiteCardOwner_<id>`, `connectedCampsiteMenu_<id>`, `deleteCampsiteMenuItem_<id>`,
 * `removeCampsiteFromLotteryItem`, `updateLotteryMenuItem`, `Rating`.
 *
 * @param campsite the campsite to show
 * @param onClick called when the card is tapped
 * @param onUpdateClick shows "Update Campsite" when not null
 * @param onDeleteClick replaces the built-in delete dialog when not null
 * @param actorUserId id of the user doing the delete, passed to the delete repository
 * @param onDeleteSuccess called after the built-in delete succeeds
 * @param onViewLotClick called with the lottery id from "View Lotteries"
 * @param onRemoveFromLotteryClick shows "Remove Campsite from Lottery" when not null
 * @param onUpdateLotteryClick shows "Update Lottery" when not null
 * @author Uchenna Ibeziako
 */
@Composable
fun CampsiteCardOwner(
    campsite: Campsite,
    onClick: () -> Unit,
    onUpdateClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null,
    actorUserId: String = "",
    onDeleteSuccess: (() -> Unit)? = null,
    onViewLotClick: ((String) -> Unit)? = null,
    onRemoveFromLotteryClick: (() -> Unit)? = null,
    onUpdateLotteryClick: (() -> Unit)? = null
) {
    val lotteryId = campsite.lotteryId?.takeIf { it.isNotBlank() }
    var lottery by remember(lotteryId) { mutableStateOf<Lottery?>(null) }
    var lotteryLoaded by remember(lotteryId) { mutableStateOf(false) }
    var showConfirmDeleteDialog by remember(campsite.documentId) { mutableStateOf(false) }
    var isDeleting by remember(campsite.documentId) { mutableStateOf(false) }

    LaunchedEffect(lotteryId) {
        if (lotteryId != null) {
            lotteryRepository().getLottery(lotteryId) { fetched ->
                lottery = fetched?.takeIf { !it.status.isNullOrBlank() }
                lotteryLoaded = true
            }
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clickable { onClick() }
            .testTag("campsiteCardOwner_${campsite.documentId}"),
        shape = RoundedCornerShape(33.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CampsiteThumbnail(campsite)

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = campsite.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.location_on),
                        contentDescription = "location",
                        modifier = Modifier.size(16.dp),
                        tint = Color.Black
                    )
                    Text(
                        text = campsite.displayLocation,
                        fontSize = 12.sp,
                        color = Color.Black
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.occupancy),
                        contentDescription = "Capacity",
                        modifier = Modifier.size(16.dp),
                        tint = Color.Gray
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${campsite.maxOcc} people max",
                        fontSize = 12.sp,
                        color = Color.Black
                    )
                }

                val shownLottery = lottery
                val lotteryText = when {
                    lotteryId == null -> "No lottery available"
                    !lotteryLoaded -> "Loading lottery..."
                    shownLottery == null -> "Lottery not found"
                    shownLottery.status == "initialAccepting" -> "Lottery open · ${daysUntil(shownLottery.endTimeLottery)} days until the draw"
                    shownLottery.status == "booking" -> "Waitlist open · ${daysUntil(shownLottery.endTimeBooking)} days left"
                    shownLottery.status == "complete" -> "Lottery ended"
                    else -> "Lottery status unknown"
                }
                Text(
                    text = lotteryText,
                    fontSize = 12.sp,
                    color = Color.DarkGray
                )

                Rating(
                    numRating = campsite.rating,
                    modifier = Modifier.testTag("Rating")
                )
            }

            Box {
                var menuExpanded by remember { mutableStateOf(false) }

                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("connectedCampsiteMenu_${campsite.documentId}")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.more_vertical),
                        contentDescription = "Options Menu",
                        tint = Color.Unspecified
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    if (onUpdateClick != null) {
                        DropdownMenuItem(
                            text = { Text("Update Campsite") },
                            onClick = {
                                menuExpanded = false
                                onUpdateClick()
                            }
                        )
                    }

                    DropdownMenuItem(
                        text = { Text("Delete Campsite") },
                        modifier = Modifier.testTag("deleteCampsiteMenuItem_${campsite.documentId}"),
                        onClick = {
                            menuExpanded = false
                            if (onDeleteClick != null) {
                                onDeleteClick()
                            } else {
                                showConfirmDeleteDialog = true
                            }
                        }
                    )

                    DropdownMenuItem(
                        text = { Text("View Lotteries") },
                        onClick = {
                            menuExpanded = false
                            lotteryId?.let { onViewLotClick?.invoke(it) }
                        }
                    )

                    if (onRemoveFromLotteryClick != null) {
                        DropdownMenuItem(
                            text = { Text("Remove Campsite from Lottery") },
                            modifier = Modifier.testTag("removeCampsiteFromLotteryItem"),
                            onClick = {
                                menuExpanded = false
                                onRemoveFromLotteryClick()
                            }
                        )
                    }

                    if (onUpdateLotteryClick != null) {
                        DropdownMenuItem(
                            text = { Text("Update Lottery") },
                            modifier = Modifier.testTag("updateLotteryMenuItem"),
                            onClick = {
                                menuExpanded = false
                                onUpdateLotteryClick()
                            }
                        )
                    }
                }
            }
        }
    }

    if (showConfirmDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isDeleting) showConfirmDeleteDialog = false
            },
            title = { Text("Delete Campsite") },
            text = {
                Text("Are you sure you want to delete \"${campsite.name}\"? Active reservations will be cancelled and empty lotteries will be removed.")
            },
            confirmButton = {
                TextButton(
                    enabled = !isDeleting,
                    onClick = {
                        isDeleting = true
                        DeleteRepository().deleteCampsite(
                            campsite = campsite,
                            actorUserId = actorUserId
                        ) { success ->
                            isDeleting = false
                            showConfirmDeleteDialog = false
                            if (success) {
                                onDeleteSuccess?.invoke()
                            }
                        }
                    }
                ) {
                    Text(if (isDeleting) "Deleting..." else "Delete")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDeleting,
                    onClick = { showConfirmDeleteDialog = false }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Whole days from now until [timeMillis], never below zero.
 *
 * @author Uchenna Ibeziako
 */
private fun daysUntil(timeMillis: Long): Long =
    ((timeMillis - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0)