package com.example.syntax_camping.screens.ownerScreens.lotteryScreens.lotteryList

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.syntax_camping.R
import androidx.compose.ui.text.font.FontWeight
import com.example.syntax_camping.dataClasses.Lottery

/**
 * "Your Lotteries" block on the owner home screen.
 *
 * Shows the owner's lotteries as cards, or "No running Lotteries" with a plus button that starts a
 * new lottery when there are none.
 *
 * Test tags: `addLottery`.
 *
 * @param lotteries the owner's lotteries
 * @param onAddLotteryClick called when the plus button is pressed
 * @param onLotteryClick called with the lottery id when a lottery card is tapped
 * @param modifier modifier for the whole block
 * @author Uchenna Ibeziako
 */
@Composable
fun CampsiteLotteryCardView(
    lotteries: List<Lottery>,
    onAddLotteryClick: () -> Unit,
    onLotteryClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
    ) {
        Text(
            text = "Your Lotteries",
            modifier = Modifier
                .padding(vertical = 8.dp),
            fontWeight = FontWeight.Bold
        )

        if (lotteries.isEmpty()) {
            // nothing running yet: offer the plus button
            Column(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No running Lotteries",
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                )
                IconButton(
                    onClick = onAddLotteryClick,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("addLottery")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.add),
                        contentDescription = "add Lottery",
                        tint = Color.Unspecified
                    )
                }
            }
        } else {
            Box {
                LotteryListScreenOwner(
                    lotteryList = lotteries,
                    onItemClick = onLotteryClick
                )
            }
        }
    }
}