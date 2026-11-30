package com.example.syntax_camping.screens.ownerScreens.lotteryScreens.lotteryList

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.syntax_camping.dataClasses.Lottery

/**
 * The owner's lotteries as a column of [LotteryCard]s.
 *
 * @param lotteryList the lotteries to show
 * @param onItemClick called with the lottery id when a card is tapped
 * @author Uchenna Ibeziako
 */
@Composable
fun LotteryListScreenOwner(
    lotteryList: List<Lottery>,
    onItemClick: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        lotteryList.forEach { lottery ->
            LotteryCard(
                lottery = lottery,
                onClick = { onItemClick(lottery.lotteryId) }
            )
        }
    }
}