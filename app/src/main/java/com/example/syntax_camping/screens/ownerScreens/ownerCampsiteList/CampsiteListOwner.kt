package com.example.syntax_camping.screens.ownerScreens.ownerCampsiteList

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.syntax_camping.Campsite

/**
 * The owner's campsites as a column of [CampsiteCardOwner] cards.
 *
 * @param campsiteList the campsites to show
 * @param onItemClick called with the campsite id when a card is tapped
 * @param onUpdateClick when not null, the menu shows "Update Campsite" and calls this with the id
 * @param onViewLotClick called with the lottery id from "View Lotteries"
 * @author Uchenna Ibeziako
 */
@Composable
fun CampsiteListScreenOwner(
    campsiteList: List<Campsite>,
    onItemClick: (String) -> Unit,
    onUpdateClick: ((String) -> Unit)? = null,
    onViewLotClick: ((String) -> Unit)? = null
) {
    Column(
        Modifier
            .fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        campsiteList.forEach { camp ->
            CampsiteCardOwner(   // owner's version of the card
                campsite = camp,
                onClick = { onItemClick(camp.documentId) },

                onUpdateClick = if (onUpdateClick != null) {
                    { onUpdateClick(camp.documentId) }
                } else null,
                onViewLotClick = onViewLotClick
            )
        }
    }
}