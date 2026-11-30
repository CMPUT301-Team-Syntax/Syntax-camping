package com.example.syntax_camping.dataClasses

import com.example.syntax_camping.Campsite
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.collections.mutableListOf
/**
 * This repository handles the retireval of lottery information from the firebase. It works with
 * most of the display screens to siplay the information as necessary, and also works wiht
 * lottery, as the get lottery and getlotteries functions both return objects of lottery type,
 * or a list of lotteries.
 *
 * @author Luke
 */
class lotteryRepository {
    val db = FirebaseFirestore.getInstance()
    //returns all the lotteries in the database
    fun getLotteries(callback: (MutableList<Lottery>) -> Unit) {
        db.collection("lotteries")
            .get()
            .addOnSuccessListener { querySnapshot ->
                val lotteriesList = mutableListOf<Lottery>()

                for (document in querySnapshot) {
                    val campsites = mutableListOf<Campsite>()
                    val campsitesReference = document.get("campsites") as? List<*> ?: emptyList<Any>()

                    for (campsiteItem in campsitesReference) {
                        val campsiteMap = campsiteItem as? Map<*, *> ?: continue
                        campsites.add(parseCampsiteFromMap(campsiteMap))
                    }

                    val capacity = document.getLong("capacity")?.toInt()

                    val lottery = Lottery(
                        endTimeLottery = document.getLong("endTimeLottery") ?: 0L,
                        endTimeBooking = document.getLong("endTimeBooking") ?: 0L,
                        numWinners = document.getLong("numberOfWinners")?.toInt() ?: 0,
                        campsites = campsites,
                        capacity = capacity,
                        name = document.getString("name") ?: "",
                        status = document.getString("status") ?: ""
                    ).apply {
                        this.lotteryId = document.id
                        this.lotteryDates = (document.get("lotteryDates") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        this.startTime = document.getLong("startTimeLottery") ?: 0L
                        this.ownerId = document.getString("ownerId") ?: ""
                        this.isJoinable = document.getBoolean("isJoinable") ?: false
                    }

                    lotteriesList.add(lottery)
                }

                callback(lotteriesList)
            }
            .addOnFailureListener {
                callback(mutableListOf())
            }
    }
    //gets a specific lottery from firebase based on a lottery id
    fun getLottery(lotteryId: String, callback: (Lottery?) -> Unit) {
        var lottery: Lottery? = null
        val campsites = mutableListOf<Campsite>()

        db.collection("lotteries")
            .document(lotteryId)
            .get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val campsitesReference = document.get("campsites") as? List<*> ?: emptyList<Any>()

                    for (campsiteItem in campsitesReference) {
                        val campsiteMap = campsiteItem as? Map<*, *> ?: continue
                        campsites.add(parseCampsiteFromMap(campsiteMap))
                    }

                    val capacity = document.getLong("capacity")?.toInt()
                    lottery = Lottery(
                        endTimeLottery = document.getLong("endTimeLottery") ?: 0L,
                        endTimeBooking = document.getLong("endTimeBooking") ?: 0L,
                        numWinners = document.getLong("numberOfWinners")?.toInt() ?: 0,
                        campsites = campsites,
                        capacity = capacity,
                        name = document.getString("name") ?: "",
                        status = document.getString("status") ?: ""
                    ).apply {
                        this.lotteryId = document.id
                        this.lotteryDates = (document.get("lotteryDates") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        this.startTime = document.getLong("startTimeLottery") ?: 0L
                        this.ownerId = document.getString("ownerId") ?: ""
                        this.isJoinable = document.getBoolean("isJoinable") ?: false

                    }
                }

                callback(lottery)
            }
            .addOnFailureListener {
                callback(lottery)
            }
    }
    //Returns a list of the winners(if there are any)
    fun getWinners(lotteryId: String,callback: ( MutableList<Winner>) -> Unit) {

       // val db = FirebaseFirestore.getInstance()
        val winners = mutableListOf<Winner>()

        db.collection("lotteries")
            .document(lotteryId)
            .collection("winners")
            .get()
            .addOnSuccessListener { result ->

                for (document in result) {
                    val winner = Winner(
                        lotteryEndTime = document.getLong("responseDeadline")?.toLong() ?:0,
                        bookingEndTime = document.getLong("selectionTimestamp")?.toLong() ?: 0,
                        status = document.getString("status") ?: "",
                        userId = document.getString("userId") ?: ""
                    )
                    winners.add(winner)
                }
                    callback(winners)
            }
            .addOnFailureListener {
                callback(winners)
            }

    }
    //returns a list of the entries(if there are any)
    fun getEntries(lotteryId: String,callback: ( MutableList<LotteryEntry>) -> Unit) {

       // val db = FirebaseFirestore.getInstance()
        val entries = mutableListOf<LotteryEntry>()

        db.collection("lotteries")
            .document(lotteryId)
            .collection("entries")
            .get()
            .addOnSuccessListener { result ->

                for (document in result) {

                    val entry = LotteryEntry(
                        userId = document.getString("userId") ?: "",
                        joined = document.getTimestamp("joinedTimestamp")?: com.google.firebase.Timestamp.now()


                    )
                    entries.add(entry)
                }
                callback(entries)
            }
            .addOnFailureListener {
                callback(entries)
            }

    }
    //returns a list of the waitlsiters (if there are any)
    fun getWaitlist(lotteryId: String,callback: ( MutableList<WaitlistEntry>) -> Unit) {

      //  val db = FirebaseFirestore.getInstance()
        val entries = mutableListOf<WaitlistEntry>()

        db.collection("lotteries")
            .document(lotteryId)
            .collection("waitlist")
            .get()
            .addOnSuccessListener { result ->

                for (document in result) {

                    val entry = WaitlistEntry(
                        joinedTimestamp = document.getTimestamp("joinedTimestamp")?: com.google.firebase.Timestamp.now(),
                        status = document.getString("status") ?: "",
                        userId = document.getString("userId") ?: ""
                    )
                    entries.add(entry)
                }
                callback(entries)
            }
            .addOnFailureListener {
                callback(entries)
            }

    }
    //Basically prevents having to have repeated code for getting a campsite from firebase, especially cause the ratings, reservatiojns etc makes that code a beast
    private fun parseCampsiteFromMap(campsiteMap: Map<*, *>): Campsite {
        val tagsList = when (val rawTags = campsiteMap["tags"]) {
            is List<*> -> rawTags.filterIsInstance<String>().toMutableList()
            is String -> if (rawTags.isBlank()) mutableListOf() else rawTags.split(",").toMutableList()
            else -> mutableListOf()
        }

        val imagesList = when (val rawImages = campsiteMap["imagesAsStrs"] ?: campsiteMap["images"]) {
            is List<*> -> rawImages.mapNotNull { it?.toString() }.toMutableList()
            is String -> if (rawImages.isBlank()) mutableListOf() else rawImages.split(",").toMutableList()
            else -> mutableListOf()
        }

        val campsite = Campsite(
            documentId = campsiteMap["documentId"] as? String ?: "",
            name = campsiteMap["name"] as? String ?: "",
            location = campsiteMap["location"] as? String ?: "",
            description = campsiteMap["description"] as? String ?: "",
            maxOcc = ((campsiteMap["maxOcc"] ?: campsiteMap["maxOccupancy"]) as? Number)?.toInt() ?: 0,
            tags = tagsList,
            rating = (campsiteMap["rating"] as? Number)?.toDouble() ?: 0.0,
            images = imagesList
        )

        // 1. Ratings
        val rawRatings = campsiteMap["ratings"] as? List<*> ?: emptyList<Any>()
        val parsedRatings = rawRatings.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            Review(
                rating = (map["rating"] as? Number)?.toDouble() ?: 0.0,
                userId = (map["userId"] as? String) ?: "",
                reviewText = (map["reviewText"] as? String) ?: ""
            )
        }.toMutableList()
        campsite.updateRaterList(parsedRatings)

        // 2. DateManager
        val rawDateManagerMap = campsiteMap["dateManager"] as? Map<*, *>
        val rawDatesList = (rawDateManagerMap?.get("allDates") as? List<*>)
            ?: (rawDateManagerMap?.get("dates") as? List<*>)
            ?: (campsiteMap["dates"] as? List<*>)
            ?: emptyList<Any>()

        val parsedDates = rawDatesList.mapNotNull { item ->
            val map = item as? Map<*, *> ?: return@mapNotNull null
            Date(
                date = (map["dateString"] as? String) ?: (map["date"] as? String) ?: "",
                maxOcc = (map["maxOcc"] as? Number)?.toInt() ?: 0
            )
        }.toMutableList()
        campsite.updateDateManager(DateManager(parsedDates))

        // 3. Reservations
        val rawReservations = campsiteMap["reservations"] as? List<*> ?: emptyList<Any>()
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

        // 4. Coordinates & lotteryId
        val lat = (campsiteMap["latitude"] as? Number)?.toDouble()
        val lng = (campsiteMap["longitude"] as? Number)?.toDouble()
        campsite.updateCoordinates(lat, lng)

        val nestedLotteryId = (campsiteMap["lotteryId"] as? String)?.takeIf { it.isNotBlank() }
        campsite.updateLotteryId(nestedLotteryId)

        return campsite
    }
    //Note the two statuses that should be passed ot this are either confirmed or rejected
    fun updateWinnerStatus(
        lotteryId: String,
        userId: String,
        newStatus: String,
        pendingId: String? = null,
        callback: (Boolean) -> Unit = {}
    ) {
        if (lotteryId.isBlank() || userId.isBlank()) {
            callback(false)
            return
        }

        val winnersCollection = db.collection("lotteries")
            .document(lotteryId)
            .collection("winners")

        winnersCollection.document(userId).get()
            .addOnSuccessListener { directDoc ->
                if (directDoc.exists()) { applyWinnerStatusUpdate(listOf(directDoc), userId, newStatus, pendingId, callback
                    )
                } else {
                    winnersCollection.whereEqualTo("userId", userId).get()
                        .addOnSuccessListener { querySnapshot ->
                            if (querySnapshot.isEmpty) {
                                callback(false)
                            } else {
                                applyWinnerStatusUpdate(querySnapshot.documents, userId, newStatus, pendingId, callback
                                )
                            }
                        }
                        .addOnFailureListener { callback(false) }
                }
            }
            .addOnFailureListener { callback(false) }
    }

    //a helper to update winner status to clear pendingConfirmations / entrantPendingEntryIds
    //please edit as needed
    private fun applyWinnerStatusUpdate(
        winnerDocs: List<com.google.firebase.firestore.DocumentSnapshot>,
        userId: String,
        newStatus: String,
        explicitPendingId: String?,
        callback: (Boolean) -> Unit
    ) {
        val batch = db.batch()
        val pendingIdsToClear = mutableSetOf<String>()

        if (!explicitPendingId.isNullOrBlank()) {
            pendingIdsToClear.add(explicitPendingId)
        }

        for (doc in winnerDocs) {
            batch.update(doc.reference, "status", newStatus)
            val docConfId = doc.getString("confirmationId")?.takeIf { it.isNotBlank() }
            if (docConfId != null) {
                pendingIdsToClear.add(docConfId)
            }
        }

        for (confId in pendingIdsToClear) {
            val pendingRef = db.collection("pendingConfirmations").document(confId)
            batch.set(pendingRef, mapOf("status" to newStatus), com.google.firebase.firestore.SetOptions.merge())

            val entrantRef = db.collection("entrantData").document(userId)
            batch.update(entrantRef, "entrantPendingEntryIds", FieldValue.arrayRemove(confId))
        }

        batch.commit()
            .addOnSuccessListener { callback(true) }
            .addOnFailureListener { callback(false) }
    }

    //getPendingConfirmation(confirmationId) takes a confirmationId string, looks up pendingConfirmations/{confirmationId} in Firestore, checks that the document exists and its status is null or "pending", and returns a PendingConfirmation object (or null if missing, already confirmed/rejected, or on error).

    //Where It's Used in Your Flow
    //When a lottery draw finishes (UserViewModel.announceWins):
    //The draw puts a confirmationId into entrantData/{userId}.entrantPendingEntryIds and creates pendingConfirmations/{confirmationId}.
    //announceWins calls lotteries.getPendingConfirmation(pendingId) to verify it's still an unanswered pending win and get its lotteryId so it can fetch the lottery name and trigger the "You won the lottery!" notification.
    //When opening a won lottery / booking screen (your next UI step):
    //You call getPendingConfirmation(pendingId) to get the PendingConfirmation instance (pendingId, lotteryId, userId), fetch the Lottery (lottery.endTimeBooking, lottery.lotteryDates, lottery.campsites), and wire the user's Confirm / Book (confirmReservation()) and Decline (rejectReservation()) actions.
    fun getPendingConfirmation(confirmationId: String, callback: (PendingConfirmation?) -> Unit) {
        if (confirmationId.isBlank()) {
            callback(null)
            return
        }

        db.collection("pendingConfirmations")
            .document(confirmationId)
            .get()
            .addOnSuccessListener { doc ->
                val status = doc.getString("status")
                if (doc.exists() && (status == null || status == "pending")) {
                    callback(
                        PendingConfirmation(doc.id, doc.getString("lotteryId") ?: "", doc.getString("userId") ?: ""
                        )
                    )
                } else {
                    callback(null)
                }
            }
            .addOnFailureListener { callback(null) }
    }
    fun updateLotteryJoinable(
        lotteryId: String,
        isJoinable: Boolean,
        onComplete: (Boolean) -> Unit = {}
    ) {
        if (lotteryId.isBlank()) {
            onComplete(false)
            return
        }

        db.collection("lotteries")
            .document(lotteryId)
            .update("isJoinable", isJoinable)
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }
    fun addCampsitesToLottery(
        lotteryId: String,
        newCampsites: List<Campsite>,
        requesterUserId: String = "",
        onComplete: (Boolean) -> Unit = {}
    ) {
        if (lotteryId.isBlank() || newCampsites.isEmpty()) {
            onComplete(false)
            return
        }

        val lotteryRef = db.collection("lotteries").document(lotteryId)

        lotteryRef.get()
            .addOnSuccessListener { document ->
                if (document == null || !document.exists()) {
                    onComplete(false)
                    return@addOnSuccessListener
                }

                val isJoinable = document.getBoolean("isJoinable") ?: false
                val ownerId = document.getString("ownerId") ?: ""
                val isOwner = requesterUserId.isNotBlank() && requesterUserId == ownerId

                if (!isJoinable && !isOwner) {
                    onComplete(false)
                    return@addOnSuccessListener
                }

                val existingRaw = document.get("campsites") as? List<*> ?: emptyList<Any>()
                val existingIds = existingRaw
                    .mapNotNull { (it as? Map<*, *>)?.get("documentId") as? String }
                    .toSet()

                val lotteryDates = (document.get("lotteryDates") as? List<*>)
                    ?.filterIsInstance<String>()
                    ?: emptyList()

                val batch = db.batch()
                val addedCampsites = mutableListOf<Campsite>()

                for (campsite in newCampsites) {
                    if (campsite.documentId.isBlank() || campsite.documentId in existingIds) continue

                    campsite.updateLotteryId(lotteryId)
                    if (lotteryDates.isNotEmpty()) {
                        campsite.addLotteryDates(lotteryDates)
                    }

                    addedCampsites.add(campsite)

                    val campsiteRef = db.collection("campsites").document(campsite.documentId)
                    batch.update(campsiteRef, "lotteryId", lotteryId)
                }

                if (addedCampsites.isEmpty()) {
                    onComplete(false)
                    return@addOnSuccessListener
                }

                batch.update(
                    lotteryRef,
                    "campsites",
                    FieldValue.arrayUnion(*addedCampsites.toTypedArray())
                )

                batch.commit()
                    .addOnSuccessListener { onComplete(true) }
                    .addOnFailureListener { onComplete(false) }
            }
            .addOnFailureListener {
                onComplete(false)
            }
    }
    fun deleteLotteryAndNotify(
        lotteryId: String,
        campsiteIds: List<String>,
        lotteryName: String = "Lottery",
        actorUserId: String = "",
        onComplete: (Boolean) -> Unit
    ) {
        if (lotteryId.isBlank()) {
            onComplete(false)
            return
        }

        val firestore = FirebaseFirestore.getInstance()
        val lotteryRef = firestore.collection("lotteries").document(lotteryId)
        val displayName = lotteryName.ifBlank { "Lottery" }
        val userIds = linkedSetOf<String>()
        val subcollections = listOf("entries", "waitlist", "winners")
        var completedSubcollections = 0

        fun clearCampsitesAndDeleteLottery() {
            val batch = firestore.batch()
            campsiteIds.filter { it.isNotBlank() }.forEach { campId ->
                batch.update(
                    firestore.collection("campsites").document(campId),
                    "lotteryId",
                    ""
                )
            }
            batch.delete(lotteryRef)

            batch.commit()
                .addOnSuccessListener { onComplete(true) }
                .addOnFailureListener {
                    // Fallback in case one of the campsite docs doesn't exist
                    lotteryRef.delete()
                        .addOnSuccessListener { onComplete(true) }
                        .addOnFailureListener { onComplete(false) }
                }
        }

        fun writeNotificationsThenDelete() {
            val targets = userIds.filter { it.isNotBlank() && it != actorUserId }
            if (targets.isEmpty()) {
                clearCampsitesAndDeleteLottery()
                return
            }

            val notifBatch = firestore.batch()
            val nowMillis = System.currentTimeMillis()
            targets.forEach { targetUserId ->
                val notifRef = firestore
                    .collection("users")
                    .document(targetUserId)
                    .collection("notifications")
                    .document("lottery_deleted_$lotteryId")

                notifBatch.set(
                    notifRef,
                    mapOf(
                        "type" to "lottery_deleted",
                        "title" to "Lottery Cancelled",
                        "body" to "\"$displayName\" was cancelled and removed by the owner.",
                        "lotteryId" to lotteryId,
                        "read" to false,
                        "createdAt" to nowMillis
                    )
                )
            }

            notifBatch.commit()
                .addOnCompleteListener { clearCampsitesAndDeleteLottery() }
        }

        subcollections.forEach { sub ->
            lotteryRef.collection(sub).get()
                .addOnSuccessListener { snap ->
                    for (doc in snap.documents) {
                        val uid = doc.getString("userId")
                            ?: doc.getString("userID")
                            ?: doc.id
                        if (uid.isNotBlank()) userIds.add(uid)
                    }
                }
                .addOnCompleteListener {
                    completedSubcollections++
                    if (completedSubcollections == subcollections.size) {
                        writeNotificationsThenDelete()
                    }
                }
        }
    }
}


