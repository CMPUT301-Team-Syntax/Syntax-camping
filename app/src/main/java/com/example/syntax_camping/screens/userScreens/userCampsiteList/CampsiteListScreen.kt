package com.example.syntax_camping.screens.userScreens.userCampsiteList

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.syntax_camping.Campsite

/**
 * Scrollable list of campsites for users, one [CampsiteCard] per campsite.
 *
 * @param campsiteList the campsites to show
 * @param onItemClick called with the campsite id when a card is tapped
 * @author Uchenna Ibeziako
 */
@Composable
fun CampsiteListScreen(campsiteList: List<Campsite>, onItemClick: (String) -> Unit) {
    LazyColumn(
        Modifier
            .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        itemsIndexed(campsiteList) { index, camp ->
            CampsiteCard(camp) {
                onItemClick(campsiteList[index].documentId)
            }
        }
    }
}