package com.example.syntax_camping.screens.tabs

import androidx.annotation.DrawableRes
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavController
import com.example.syntax_camping.R

/**
 * Blueprint for the user bottom bar.
 *
 * Can be copied for the campsite owner by changing the routes to the owner's nav host names.
 *
 * @property route the navigation route the tab opens
 * @property iconUnselected icon shown when the tab is not selected
 * @property iconSelected icon shown when the tab is selected
 * @author Uchenna Ibeziako
 */
enum class BottomTab(
    val route: String,
    @DrawableRes val iconUnselected: Int,
    @DrawableRes val iconSelected: Int
) {
    Search("Search", R.drawable.ic_search, R.drawable.search_tapped),
    Reservations("Reservations", R.drawable.reservations, R.drawable.reservations),
    CampsitesHome("CampsiteOwnerHome", R.drawable.home, R.drawable.home_selected),
    Profile("Profile", R.drawable.account, R.drawable.account_tapped),   // add a tapped version here if you make one
    Settings("Settings", R.drawable.ic_settings, R.drawable.settings_tapped),
}

/**
 * The bottom bar shown to normal users.
 *
 * Test tags: `tab_<tabName in lower case>`, for example `tab_search`, `tab_reservations`,
 * `tab_campsiteshome`, `tab_profile`, `tab_settings`.
 *
 * @param navController used to switch tabs
 * @param currentRoute the route of the open screen; its tab is shown as selected
 * @param backgroundColor colour of the bar
 * @author Uchenna Ibeziako
 */
@Composable
fun CustomBottomBar(
    navController: NavController,
    currentRoute: String,
    backgroundColor: Color = Color(0xFF3E6B68)
) {
    NavigationBar(
        containerColor = backgroundColor
    ) {

        BottomTab.entries.forEach { tab ->   // one item per tab in the enum above
            val isSelected = currentRoute == tab.route

            NavigationBarItem(
                // two icon states exist in the Figma mockup; may be unnecessary if owner icons don't change colour when tapped
                modifier = Modifier.testTag("tab_${tab.name.lowercase()}"),
                selected = isSelected,
                onClick = {
                    if (!isSelected) {
                        navController.navigate(tab.route)
                    }
                },
                icon = {
                    // swaps the icon if it is the currently selected page
                    val targetIcon = if (isSelected) tab.iconSelected else tab.iconUnselected
                    Icon(
                        painter = painterResource(id = targetIcon),
                        contentDescription = tab.route,
                        tint = Color.Unspecified
                    )
                },

                colors = NavigationBarItemDefaults.colors(
                    // changes the colour of the bubble behind the active icon
                    indicatorColor = Color.White.copy(alpha = 0.2f)   // the tap kept showing a solid white otherwise
                )
            )
        }
    }
}