package com.example.syntax_camping.screens.adminScreens.adminCampsiteList

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.syntax_camping.Campsite

/**
 * Scrollable list of campsites for the admin, one [CampsiteCardAdmin] per campsite.
 *
 * Every callback receives the id of the campsite that was acted on. A callback that is null
 * leaves that menu action without an effect (the delete item is hidden entirely).
 *
 * @param campsiteList the campsites to show
 * @param onItemClick called with the campsite id when a card is tapped
 * @param onViewLogsClick called with the campsite id from "View logs"
 * @param onViewOwnerProfileClick called with the campsite id from "View owner profile"
 * @param onViewNotificationsClick called with the campsite id from "View notifications"
 * @param onDeleteClick called with the campsite id from "Delete Campsite"
 * @author Uchenna Ibeziako
 */
@Composable
fun CampsiteListScreenAdmin(
    campsiteList: List<Campsite>,
    onItemClick: (String) -> Unit,
    onViewLogsClick: ((String) -> Unit)? = null,
    onViewOwnerProfileClick: ((String) -> Unit)? = null,
    onViewNotificationsClick: ((String) -> Unit)? = null,
    onDeleteClick: ((String) -> Unit)? = null
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(campsiteList, key = { it.documentId }) { camp ->
            CampsiteCardAdmin(
                campsite = camp,
                onClick = { onItemClick(camp.documentId) },
                // each callback is bound to this campsite's id, or stays null when not supplied
                onViewLogsClick = onViewLogsClick?.let { callback -> { callback(camp.documentId) } },
                onViewOwnerProfileClick = onViewOwnerProfileClick?.let { callback -> { callback(camp.documentId) } },
                onViewNotificationsClick = onViewNotificationsClick?.let { callback -> { callback(camp.documentId) } },
                onDeleteClick = onDeleteClick?.let { callback -> { callback(camp.documentId) } }
            )
        }
    }
}