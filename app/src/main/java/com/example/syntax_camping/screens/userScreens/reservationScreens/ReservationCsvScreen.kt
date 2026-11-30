package com.example.syntax_camping.screens.userScreens.reservationScreens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation.NavController
import com.example.syntax_camping.dataClasses.Reservation
import com.example.syntax_camping.dataClasses.ReservationRepository

/**
 * Shows one reservation's CSV (or its cancellation CSV when it was cancelled) with the booking details above it.
 *
 * Loads the reservation by id and hands everything to [CsvViewerScreen], which does the display and download.
 *
 * @param navController used by the viewer for the bars and back navigation
 * @param reservationId id of the reservation to show
 * @author Uchenna Ibeziako
 */
@Composable
fun ReservationCsvScreen(navController: NavController, reservationId: String) {
    val repo = remember { ReservationRepository() }
    var reservation by remember(reservationId) { mutableStateOf<Reservation?>(null) }
    var loaded by remember(reservationId) { mutableStateOf(false) }

    LaunchedEffect(reservationId) {
        repo.getReservation(reservationId) {
            reservation = it
            loaded = true
        }
    }

    val loadedReservation = reservation
    // cancelled and rejected reservations get the cancellation wording
    val cancelled = loadedReservation != null &&
            (loadedReservation.status.equals("cancelled", true) || loadedReservation.status.equals("rejected", true))

    CsvViewerScreen(
        navController = navController,
        title = if (cancelled) "Cancelled reservation" else "Reservation CSV",
        csv = loadedReservation?.let { repo.reservationCsv(it) },
        loaded = loaded,
        fileName = (if (cancelled) "cancelled_reservation_" else "reservation_") + "$reservationId.csv",
        details = if (loadedReservation == null) emptyList() else buildList {
            add("Campsite" to loadedReservation.campsite.name.ifBlank { "Campsite" })
            if (loadedReservation.bookingName.isNotBlank()) add("Booked under" to loadedReservation.bookingName)
            add("Status" to loadedReservation.status.ifBlank { "-" })
            if (cancelled) {
                add("Cancelled by" to if (loadedReservation.cancelledBy == "owner") "Campsite owner" else "You")
                if (loadedReservation.cancelReason.isNotBlank()) add("Reason" to loadedReservation.cancelReason)
            }
        },
        notFoundText = "Reservation not found"
    )
}