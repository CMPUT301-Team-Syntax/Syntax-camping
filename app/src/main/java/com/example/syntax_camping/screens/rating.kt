package com.example.syntax_camping.screens

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.syntax_camping.R

/**
 * Shows a rating as a row of five stars (full, partial or empty).
 *
 * Whole numbers give full stars. A leftover fraction gives one partial star: under 0.5 a
 * "less" star, exactly 0.5 a half star, over 0.5 a "more" star. The rest are empty stars.
 *
 * @param numRating the rating from 0.0 to 5.0
 * @param modifier modifier for the row (callers pass test tags such as `Rating`, `reviewStars_<id>`)
 * @author Uchenna Ibeziako
 */
@Composable
fun Rating(
    numRating: Double,
    modifier: Modifier = Modifier
) {
    // worked out once per rating value: which star drawable goes in each of the five slots
    val starIcons = remember(numRating) {
        var wholeStarsLeft = numRating.toInt()
        var decimalLeft = numRating - wholeStarsLeft
        val list = mutableListOf<Int>()

        repeat(5) {
            if (wholeStarsLeft >= 1) {
                list.add(R.drawable.star)
                wholeStarsLeft -= 1
            } else if (decimalLeft > 0.0) {
                // only one partial star, then the rest are empty
                if (decimalLeft < 0.5) list.add(R.drawable.star_less)
                else if (decimalLeft == 0.5) list.add(R.drawable.star_middle)
                else list.add(R.drawable.star_more)
                decimalLeft = 0.0
            } else {
                list.add(R.drawable.star_empty)
            }
        }
        list
    }

    Row(modifier = modifier) {
        starIcons.forEach { iconId ->
            Icon(
                painter = painterResource(id = iconId),
                contentDescription = "star",
                modifier = Modifier.size(18.dp),
                tint = Color.Unspecified
            )
        }
    }
}