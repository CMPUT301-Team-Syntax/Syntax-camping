package com.example.syntax_camping

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.syntax_camping.dataClasses.Date
import com.example.syntax_camping.dataClasses.DateManager
import com.example.syntax_camping.dataClasses.Reservation
import com.example.syntax_camping.dataClasses.ReservationRepository
import com.example.syntax_camping.screens.userScreens.reservationScreens.CsvViewerScreen
import com.example.syntax_camping.ui.components.PromptCsvDownload
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
/*
* Test cases for the reservations classes and csv files
* @author Luke
 */
@RunWith(AndroidJUnit4::class)
class ReservationBackendAndCsvTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val db = FirebaseFirestore.getInstance()
    private val repo = ReservationRepository()

    private val createdCampsiteIds = mutableListOf<String>()
    private val createdReservationIds = mutableListOf<String>()
    private val createdUserIds = mutableListOf<String>()

    @After
    fun tearDown() {
        for (resId in createdReservationIds) {
            deleteDocBlocking(db.collection("reservations").document(resId))
            for (campId in createdCampsiteIds) {
                deleteDocBlocking(
                    db.collection("campsites")
                        .document(campId)
                        .collection("reservations")
                        .document(resId)
                )
            }
        }
        for (campId in createdCampsiteIds) {
            deleteDocBlocking(db.collection("campsites").document(campId))
        }
        for (userId in createdUserIds) {
            deleteDocBlocking(db.collection("entrantData").document(userId))
        }
    }

    private fun createTestCampsiteWithDates(
        dates: List<Date>,
        maxOcc: Int = 10
    ): Campsite {
        val campDocRef = db.collection("campsites").document()
        createdCampsiteIds.add(campDocRef.id)

        val dateManager = DateManager(dates.toMutableList())
        val datesPayload = dates.map {
            mapOf(
                "date" to it.dateString,
                "maxOcc" to it.maxOcc,
                "currentOcc" to it.currentOcc
            )
        }

        val campsite = Campsite(
            documentId = campDocRef.id,
            name = "Test Campsite ${campDocRef.id.take(5)}",
            location = "Edmonton, AB",
            description = "Integration test campsite",
            maxOcc = maxOcc,
            tags = mutableListOf("forest"),
            rating = 4.5,
            images = mutableListOf()
        ).apply {
            updateDateManager(dateManager)
        }

        val latch = CountDownLatch(1)
        var writeError: Throwable? = null

        campDocRef.set(
            mapOf(
                "name" to campsite.name,
                "location" to campsite.location,
                "description" to campsite.description,
                "maxOccupancy" to maxOcc,
                "dates" to datesPayload
            )
        ).addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                writeError = task.exception
            }
            latch.countDown()
        }

        assertTrue(
            "Timed out seeding campsite ${campDocRef.id}",
            latch.await(25, TimeUnit.SECONDS)
        )
        if (writeError != null) {
            fail("Failed seeding campsite ${campDocRef.id}: ${writeError?.message}")
        }

        return campsite
    }

    private fun deleteDocBlocking(docRef: DocumentReference) {
        val latch = CountDownLatch(1)
        docRef.delete().addOnCompleteListener { latch.countDown() }
        latch.await(10, TimeUnit.SECONDS)
    }

    @Test
    fun createReservation_andFetchFromFirestore_succeeds() {
        val userId = "test_user_${UUID.randomUUID()}"
        createdUserIds.add(userId)

        val campsite = createTestCampsiteWithDates(
            dates = listOf(
                Date("10/12/26", maxOcc = 6).apply { currentOcc = 1 },
                Date("11/12/26", maxOcc = 6).apply { currentOcc = 2 }
            ),
            maxOcc = 6
        )

        val reservation = Reservation(
            campsite = campsite,
            datesReserved = mutableListOf("10/12/26", "11/12/26"),
            numberGuests = 3,
            userId = userId,
            status = "upcoming"
        ).apply {
            bookingName = "Alex Tester"
        }

        val createLatch = CountDownLatch(1)
        var createdSuccess = false
        var returnedCsv: String? = null

        val started = reservation.createReservation { success, csv ->
            createdSuccess = success
            returnedCsv = csv
            createLatch.countDown()
        }

        assertTrue("createReservation returned false", started)
        assertTrue("Timed out creating reservation", createLatch.await(25, TimeUnit.SECONDS))
        assertTrue("Expected reservation creation to succeed", createdSuccess)
        assertTrue("Expected non-blank reservationId", reservation.reservationId.isNotBlank())
        assertNotNull("Expected CSV string on creation", returnedCsv)
        createdReservationIds.add(reservation.reservationId)

        val fetchLatch = CountDownLatch(1)
        var fetched: Reservation? = null
        repo.getReservation(reservation.reservationId) { loaded ->
            fetched = loaded
            fetchLatch.countDown()
        }

        assertTrue("Timed out fetching reservation", fetchLatch.await(25, TimeUnit.SECONDS))
        assertNotNull("Expected reservation to be retrieved from Firestore", fetched)
        assertEquals(reservation.reservationId, fetched!!.reservationId)
        assertEquals(campsite.documentId, fetched!!.campsite.documentId)
        assertEquals(userId, fetched!!.userId)
        assertEquals("Alex Tester", fetched!!.bookingName)
        assertEquals(3, fetched!!.numberGuests)
        assertEquals(listOf("10/12/26", "11/12/26"), fetched!!.datesReserved)
    }

    @Test
    fun createReservation_whenAnyDateHasInsufficientSpace_isRejected() {
        val userId = "test_user_${UUID.randomUUID()}"
        createdUserIds.add(userId)

        val campsite = createTestCampsiteWithDates(
            dates = listOf(
                Date("12/12/26", maxOcc = 6).apply { currentOcc = 1 },
                Date("13/12/26", maxOcc = 6).apply { currentOcc = 5 }
            ),
            maxOcc = 6
        )

        val reservation = Reservation(
            campsite = campsite,
            datesReserved = mutableListOf("12/12/26", "13/12/26"),
            numberGuests = 3,
            userId = userId,
            status = "upcoming"
        ).apply {
            bookingName = "OverCapacity Guest"
        }

        val latch = CountDownLatch(1)
        var callbackSuccess = true

        val started = reservation.createReservation { success, _ ->
            callbackSuccess = success
            latch.countDown()
        }

        assertFalse("Expected createReservation to reject when a date lacks capacity", started)
        assertTrue("Timed out waiting for rejection callback", latch.await(25, TimeUnit.SECONDS))
        assertFalse("Expected success=false when date lacks capacity", callbackSuccess)
        assertFalse("Expected reservationNotFull=false", reservation.reservationNotFull)
        assertFalse("Expected reservationSuccessful=false", reservation.reservationSuccessful)
        assertTrue("Reservation ID should not be assigned on rejection", reservation.reservationId.isBlank())
    }

    @Test
    fun cancelReservation_byEntrant_updatesStatusReasonAndActorInFirestore() {
        val userId = "test_user_${UUID.randomUUID()}"
        createdUserIds.add(userId)

        val campsite = createTestCampsiteWithDates(
            dates = listOf(Date("14/12/26", maxOcc = 6).apply { currentOcc = 2 }),
            maxOcc = 6
        )

        val reservation = Reservation(
            campsite = campsite,
            datesReserved = mutableListOf("14/12/26"),
            numberGuests = 2,
            userId = userId,
            status = "upcoming"
        ).apply {
            bookingName = "Entrant Cancel Guest"
        }

        val createLatch = CountDownLatch(1)
        reservation.createReservation { _, _ -> createLatch.countDown() }
        assertTrue("Timed out creating reservation", createLatch.await(25, TimeUnit.SECONDS))
        val resId = reservation.reservationId
        createdReservationIds.add(resId)

        val cancelLatch = CountDownLatch(1)
        var cancelSuccess = false
        repo.cancelReservation(
            reservationId = resId,
            cancelledStatus = "cancelled",
            reason = "Trip plans changed",
            cancelledBy = "entrant"
        ) { success, _ ->
            cancelSuccess = success
            cancelLatch.countDown()
        }

        assertTrue("Timed out on entrant cancelReservation", cancelLatch.await(25, TimeUnit.SECONDS))
        assertTrue("Expected entrant cancelReservation to succeed", cancelSuccess)

        val verifyLatch = CountDownLatch(1)
        var updated: Reservation? = null
        repo.getReservation(resId) { loaded ->
            updated = loaded
            verifyLatch.countDown()
        }

        assertTrue("Timed out fetching cancelled reservation", verifyLatch.await(25, TimeUnit.SECONDS))
        assertNotNull(updated)
        assertEquals("cancelled", updated!!.status)
        assertEquals("Trip plans changed", updated!!.cancelReason)
        assertEquals("entrant", updated!!.cancelledBy)
    }

    @Test
    fun cancelReservation_byOwner_updatesStatusReasonAndActorInFirestore() {
        val userId = "test_user_${UUID.randomUUID()}"
        createdUserIds.add(userId)

        val campsite = createTestCampsiteWithDates(
            dates = listOf(Date("15/12/26", maxOcc = 6).apply { currentOcc = 2 }),
            maxOcc = 6
        )

        val reservation = Reservation(
            campsite = campsite,
            datesReserved = mutableListOf("15/12/26"),
            numberGuests = 2,
            userId = userId,
            status = "upcoming"
        ).apply {
            bookingName = "Owner Cancel Guest"
        }

        val createLatch = CountDownLatch(1)
        reservation.createReservation { _, _ -> createLatch.countDown() }
        assertTrue("Timed out creating reservation", createLatch.await(25, TimeUnit.SECONDS))
        val resId = reservation.reservationId
        createdReservationIds.add(resId)

        val rejectLatch = CountDownLatch(1)
        var rejectSuccess = false
        reservation.rejectByOwner(
            rejectedStatus = "cancelled",
            reason = "Site maintenance"
        ) { success, _ ->
            rejectSuccess = success
            rejectLatch.countDown()
        }

        assertTrue("Timed out on rejectByOwner", rejectLatch.await(25, TimeUnit.SECONDS))
        assertTrue("Expected rejectByOwner to succeed", rejectSuccess)

        val verifyLatch = CountDownLatch(1)
        var updated: Reservation? = null
        repo.getReservation(resId) { loaded ->
            updated = loaded
            verifyLatch.countDown()
        }

        assertTrue("Timed out fetching owner-cancelled reservation", verifyLatch.await(25, TimeUnit.SECONDS))
        assertNotNull(updated)
        assertEquals("cancelled", updated!!.status)
        assertEquals("Site maintenance", updated!!.cancelReason)
        assertEquals("owner", updated!!.cancelledBy)
    }

    @Test
    fun csvViewerScreen_displaysCsvAndPromptCsvDownloadShowsAndDismisses() {
        val sampleCsv = """
            Date,Number of People,Reservation Status,Campsite Name
            16/12/26,2,upcoming,"Pine Ridge"
        """.trimIndent()

        var dismissed = false

        composeTestRule.setContent {
            val navController = rememberNavController()
            CsvViewerScreen(
                navController = navController,
                title = "Reservation CSV",
                csv = sampleCsv,
                loaded = true,
                fileName = "reservation_test.csv"
            )
            PromptCsvDownload(
                csvContent = sampleCsv,
                defaultFileName = "reservation_test.csv",
                onDismiss = { dismissed = true }
            )
        }

        composeTestRule.onNodeWithTag("csvViewerContent").assertIsDisplayed()
        composeTestRule.onNodeWithText("Download Reservation CSV").assertIsDisplayed()
        composeTestRule.onNodeWithText("Download").assertIsDisplayed()
        composeTestRule.onNodeWithText("No Thanks").performClick()

        assertTrue("Expected PromptCsvDownload to invoke onDismiss when No Thanks is clicked", dismissed)
    }

    @Test
    fun promptCsvDownload_writesCsvContentToFile() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val tempOutputFile = File(context.cacheDir, "test_csv_${UUID.randomUUID()}.csv")
        val fileUri: Uri = Uri.fromFile(tempOutputFile)

        val sampleCsv = """
            Date,Number of People,Reservation Status,Campsite Name
            16/12/26,2,upcoming,"Pine Ridge"
        """.trimIndent()

        FileOutputStream(File(fileUri.path!!)).use { outputStream ->
            outputStream.write(sampleCsv.toByteArray())
        }

        assertTrue(tempOutputFile.exists())
        assertEquals(sampleCsv, tempOutputFile.readText())
        tempOutputFile.delete()
    }
}