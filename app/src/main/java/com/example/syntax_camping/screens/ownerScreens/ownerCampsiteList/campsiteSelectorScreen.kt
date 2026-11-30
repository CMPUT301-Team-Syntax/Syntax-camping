package com.example.syntax_camping.screens.ownerScreens.ownerCampsiteList

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.syntax_camping.Campsite
import com.example.syntax_camping.R

/**
 * Box listing the campsites chosen for a lottery, with a "-" button to remove each and a dropdown
 * to add more. Only campsites that are not already in a lottery and not already chosen are offered.
 *
 * @param myOwnedCampsites the owner's campsites
 * @param selectedCampsites the chosen campsites; changed in place when adding or removing
 * @author Uchenna Ibeziako
 */
@Composable
fun CampsiteSelectorDropdown(
    myOwnedCampsites: List<Campsite>,
    selectedCampsites: MutableList<Campsite>
) {
    var expanded by remember { mutableStateOf(false) }

    val availableCampsites = myOwnedCampsites.filter { campsite ->
        campsite.lotteryId == null && !selectedCampsites.contains(campsite)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = Color.Gray,
                shape = RoundedCornerShape(4.dp)
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Campsites in Lottery",
            fontWeight = FontWeight.Medium,
            color = Color.Black
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            selectedCampsites.forEach { campsite ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = campsite.name)

                    // The "-" button to remove the campsite
                    IconButton(
                        onClick = {
                            selectedCampsites.remove(campsite)
                        }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.remove_button),
                            contentDescription = "Remove",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (availableCampsites.isNotEmpty()) {
                            expanded = !expanded
                        }
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (availableCampsites.isEmpty()) {
                    Text(
                        text = "No campsites available for lottery...",
                        color = Color.DarkGray
                    )
                } else {
                    Text(
                        text = "Add a campsite...",
                        color = Color.DarkGray
                    )

                    val iconSelected = if (expanded) R.drawable.material_symbol_down else R.drawable.material_symbol

                    Icon(
                        painter = painterResource(id = iconSelected),
                        contentDescription = "Expand Dropdown",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.fillMaxWidth(0.85f)
            ) {
                availableCampsites.forEach { campsite ->
                    DropdownMenuItem(
                        text = { Text(text = campsite.name) },
                        onClick = {
                            selectedCampsites.add(campsite)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}