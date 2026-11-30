package com.example.syntax_camping

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.getField
import kotlin.collections.toMutableList
import kotlin.text.split
import com.example.syntax_camping.dataClasses.Review
import com.example.syntax_camping.dataClasses.Date
import com.example.syntax_camping.dataClasses.DateManager
import com.example.syntax_camping.dataClasses.Reservation

// object CampsiteRepository
// author: Andrew
/*

I opted to make the CampsiteRepository a static object, not a class
this is because many classes will be using the CampsiteRepository, and we should not
cache all campsites every time we create a new CampsiteRepository class.
Therefore, we should make it static and instantiate once at app startup

Usage:
provided that the MainActivity loads the campsites without errors, we can retrieve
a list of all current campsites with CampsiteRepository.getCamnpsites()

Example:
// print all campsite names
val campsites = CampsiteRepository()

for (campsite in campsite) {
    print(campsite.name())          // we changed getters and setters for Campsite
    // some other operation ...
}

*/

object CampsiteRepository {

    private var _campsites: MutableList<Campsite> = mutableListOf<Campsite>()

    // getCampsites
    // returns _campsites, a mutable list of campsites retrieved from the database

    fun getCampsites(): MutableList<Campsite> {
        return _campsites
    }

    // getCampsite
    // fetches campsite details by documentId from the database
    // constructs and returns Campsite object with these details

    // NOTE: uses callbacks. usage:
    // getCampsite("ExampleDocumentId") { campsite ->
    //      print("Campsite name: ${campsite.getName()}")
    // }

    // NOTE: private for now, for two reasons:  1. callbacks should not be relied on in composables (i think)
    //                                          2. no other class should be using this function

    private fun getCampsite(documentId: String, callback: (Campsite?) -> Unit ) {

        val db = FirebaseFirestore.getInstance()

        db.collection("campsites")
            .document(documentId)
            .get()
            .addOnSuccessListener { document ->

                if (!document.exists()) {
                    callback(null)
                    return@addOnSuccessListener
                }
                // Tags and ImageURIs are stored as a string in firestore
                // we must parse it back into a MutableList for other implementations to work

                val campsite = Campsite(
                    documentId = document.id,
                    name = document.getString("name") ?: "",
                    location = document.getString("location") ?: "",
                    description = document.getString("description") ?: "",
                    maxOcc = document.getLong("maxOccupancy")?.toInt() ?: 0,
                    tags = (document.getString("tags") ?: "").split(",").toMutableList(),
                    document.getDouble("rating") ?: 0.00,
                    images = (document.get("images") as? List<*>)
                        ?.filterIsInstance<String>()
                        ?.toMutableList()
                        ?: mutableListOf()


                )
                campsite.updateQRCode(document.getBoolean("hasQRCode") ?: false)  //Adds QR Code check.
                campsite.updateCoordinates(document.getDouble("latitude"), document.getDouble("longitude"))
                campsite.updateLocationLabel(document.getString("locationLabel") ?: "")   // ADDED
                campsite.updateRaterList(document.get("ratings") as? MutableList<Review> ?:mutableListOf())

                callback(campsite)
            }
            .addOnFailureListener {
                callback(null)
            }

    }

    // refreshCampsiteCache
    // clears _campsites list, fetches all documentIds in campsites collection
    // calls getCampsite on each campsite, adds them to _campsite list

    // usage: call this when app starts up, and whenever you want to refresh with live data from database

    fun refreshCampsiteCache(callback: (Boolean) -> Unit = {}) {

        val db = FirebaseFirestore.getInstance()

        db.collection("campsites")
            .get()
            .addOnSuccessListener { result ->

                val loadedCampsites = mutableListOf<Campsite>()

                // Tags and ImageURIs are stored as a string in firestore
                // we must parse it back into a MutableList for other implementations to work

                for (document in result) {
                    val campsite = Campsite(
                        documentId = document.id,
                        name = document.getString("name") ?: "",
                        location = document.getString("location") ?: "",
                        description = document.getString("description") ?: "",
                        maxOcc = document.getLong("maxOccupancy")?.toInt() ?: 0,
                        tags = (document.getString("tags") ?: "").split(",").toMutableList(),
                        rating = document.getDouble("rating") ?: 0.00,
                        images = (document.get("images") as? List<*>)
                            ?.filterIsInstance<String>()
                            ?.toMutableList()
                            ?: mutableListOf()
                    )
                    /* ok so this big ol chunk of code that looks super complicated I know basically remaps the ratings reservatiosn adn datemanager bacck to
                    campsite correctly. It seems complicated but all it is doing is mapping all the firebase objects to objects of the type they are maooing, then makes a lsit and updates
                    the new campsite to have it(ie maps all the reservation values in firebase to a reservaiton objecct, makes a list of those, then attachesd it to cmapsite
                     */
                    val rawRatings = document.get("ratings") as? List<Map<String, Any>> ?: emptyList()

                    // 2. Map those database items directly into instances of your custom Rating class
                    val parsedRatings: MutableList<Review> = rawRatings.map { map ->
                        Review(
                            // Extract by database keys. Change "score" or "comment" to your exact database keys if they differ.
                            rating = (map["rating"] as? Number)?.toDouble() ?: 0.0,
                            userId = (map["userId"] as? String) ?: "",
                            reviewText = (map["reviewText"] as? String) ?: "",
                            reviewerName = (map["reviewerName"] as? String) ?: "",
                            timestamp = (map["timestamp"] as? Number)?.toLong() ?: 0L
                        )
                    }.toMutableList()


                    campsite.updateRaterList(parsedRatings)
                    val rawDateManagerMap = document.get("dateManager") as? Map<*, *>
                    val rawDatesList = (rawDateManagerMap?.get("dates") as? List<*>)
                        ?: (document.get("dates") as? List<*>)
                        ?: emptyList<Any>()

                    val parsedDates = rawDatesList.mapNotNull { item ->
                        val map = item as? Map<*, *> ?: return@mapNotNull null
                        Date(
                            maxOcc = (map["maxOcc"] as? Number)?.toInt() ?: 0,
                            date = (map["date"] as? String) ?: ""
                        ).apply {
                            currentOcc = (map["currentOcc"] as? Number)?.toInt() ?: 0
                        }
                    }
                    val dateManager = DateManager(parsedDates.toMutableList())
                    campsite.updateDateManager(dateManager)

// 3. Parse Reservations
                    val rawReservations = document.get("reservations") as? List<*> ?: emptyList<Any>()
                    val parsedReservations = rawReservations.mapNotNull { item ->
                        val map = item as? Map<*, *> ?: return@mapNotNull null
                        Reservation(
                            campsite = campsite,
                            datesReserved = (map["datesReserved"] as? List<*>)
                                ?.filterIsInstance<String>()
                                ?.toMutableList()
                                ?: mutableListOf(),
                            numberGuests = (map["numberGuests"] as? Number)?.toInt() ?: 0,
                            userId = (map["userId"] as? String) ?: "",
                            status = (map["status"] as? String) ?: ""
                        ).apply {
                            this.reservationId = (map["reservationId"] as? String) ?: ""
                        }
                    }.toMutableList()
                    campsite.updateReservations(parsedReservations)
                    campsite.updateLotteryId(document.getString("lotteryId")?.takeIf { it.isNotBlank() })

                    // 4. Updates the QR Code check.
                    campsite.updateQRCode(document.getBoolean("hasQRCode") ?: false)

                    // 5. Map position of the address (null for older campsites)
                    campsite.updateCoordinates(document.getDouble("latitude"), document.getDouble("longitude"))

                    // 6. ADDED: custom label users see instead of the real address (blank for older campsites)
                    campsite.updateLocationLabel(document.getString("locationLabel") ?: "")

                    loadedCampsites.add(campsite)
                }

                _campsites.clear()
                _campsites.addAll(loadedCampsites)

                callback(true)
            }
            .addOnFailureListener { exception ->
                callback(false)
            }

    }

    fun applySearchFilter(filter: SearchFilter): MutableList<Campsite> {

        val matchingCampsites = mutableListOf<Campsite>()

        for (campsite in _campsites) {

            val occupancy = campsite.maxOcc

            // first, we check occupancy; if not a match, ignore rest of checks

            if (occupancy > filter.maxOccupancy || occupancy < filter.minOccupancy){

                continue    // don't add it

            }

            // if we pass the occupancy check, check all locations
            // if we have a match, add the campsite and move on to next campsite

            for (location in filter.validLocations) {

                if (location == campsite.location) {

                    matchingCampsites.add(campsite)
                    break

                }

            }

        }

        return matchingCampsites

    }

}