package com.example.syntax_camping

import android.R
import android.R.attr.description
import android.R.attr.name
import android.media.Rating
import android.net.Uri
import androidx.core.net.toUri
import com.example.syntax_camping.dataClasses.Date
import com.example.syntax_camping.dataClasses.DateManager
import com.example.syntax_camping.dataClasses.DateRepository
import com.example.syntax_camping.dataClasses.Reservation
import com.example.syntax_camping.dataClasses.Review
/**
 * THis class is dedicated to the campsite object. It is how all of the data about how a campsite
 * is stored, and contains functions to update it and to help display it (most of the dispalying
 * of it has to do with the image list). This object is used in many places, by lottery to store
 * a list of campsites, hte id's from it are stored by a campsite owner to store all their owned
 * campsites, the campsite repository retrieves objects of this type for use in the app, and the
 * database uploads objects of this type to be stored in firebase. Many of the screens also use it
 * to find information they need to display about a campsite.
 *
 * @author Luke
 */
class Campsite(documentId: String, name: String, location: String, description: String, maxOcc: Int, tags: MutableList<String>, rating: Double, images: MutableList<String> = mutableListOf<String>(), /*mapLocation<MapLocation> */) {
    //Please note whoever implements the ability to go in and out of campsite page, when ever they click details should reset campsite carousel index
    private var _hasQRCode = false
    val db = Database()
    private var _lotteryId: String? = null
    private var _currImageIndex = 0
    private var _name = name
    private var _reservations = mutableListOf<Reservation>()
    private var _location = location
    private var _dateManager: DateManager? = null
    private var _description = description
    private var _maxOcc = maxOcc
    private val _tags =tags
    private var _images = mutableListOf<Uri>()
    private var _documentId= documentId
    private var _rating =  rating
    private var _ratings = mutableListOf<Review>()
    private var _raters = 0 //number of people that have rated
    private var _latitude: Double? = null    // ADDED: real map position of the address in `location`
    private var _longitude: Double? = null

    private var _locationLabel = ""   // ADDED: what users see instead of the real address (optional)

    val name: String
        get() = _name
    val dateManager: DateManager?
        get() = _dateManager
    val location: String
        get() = _location
    val locationLabel: String
        get() = _locationLabel
    // what users SEE: the owner's custom label if there is one, otherwise the real address
    val displayLocation: String
        get() = _locationLabel.ifBlank { _location }
    val description: String
        get() = _description
    val maxOcc: Int
        get() = _maxOcc
    val tags: MutableList<String>
        get() = _tags
    val images: MutableList<Uri>
        get() = _images
    val ratings: MutableList<Review>
        get() = _ratings
    val documentId: String
        get() = _documentId
    val hasQRCode: Boolean
        get() = _hasQRCode
    val rating: Double
        get(){
            refreshRating()
            return _rating
        }
    val raters: Int
        get() = _ratings.size
    val lotteryId: String?
        get() = _lotteryId
    val latitude: Double?
        get() = _latitude
    val longitude: Double?
        get() = _longitude
    /*
    * These functions for QR code are just filler until QR code is fully implemented
    * */
    /*Called whenever a user leaves, so within the campsite details screen. Then uploads rating change to the databse

     */
    fun updateRating(review: Review){
        db.updateCampsiteRating(_documentId, review)
        _ratings.add(review)
        _rating = 0.0

        for (review in _ratings){
            _rating+= review.rating

        }
        _rating= _rating/(_ratings.size)

    }
    //Used in tandem with the getter for rating to ensure that it has most up to date rating
    // ADDED: gives this campsite the dates a lottery owner picked. Dates it already has keep their bookings.
    fun addLotteryDates(newDates: List<String>) {
        val manager = _dateManager
        val merged = mutableListOf<Date>()
        if (manager != null) {
            merged.addAll(manager.availableDates)
            merged.addAll(manager.filledDates)
        }
        for (dateString in newDates) {
            if (merged.none { it.dateString == dateString }) {
                merged.add(Date(dateString, _maxOcc))
            }
        }
        val newManager = DateManager(merged)
        _dateManager = newManager
        DateRepository().addDateManager(_documentId, newManager)}

    fun refreshRating(){

        if (_ratings.isEmpty()) {
            _rating = 0.0
            return
        }
        _rating = 0.0
        for (rating in _ratings){
            _rating+= rating.rating
        }
        _rating /= (_ratings.size)
    }

    // ADDED: lets a user change their earlier rating instead of adding a second one
    fun replaceRating(review: Review) {
        val index = _ratings.indexOfFirst { it.userId == review.userId }
        if (index != -1) {
            _ratings[index] = review
        } else {
            _ratings.add(review)
        }
        refreshRating()
        db.updateCampsite(this)
    }

    // ADDED: lets a user delete their own review
    fun removeRating(userId: String) {
        _ratings.removeAll { it.userId == userId }
        refreshRating()
        db.updateCampsite(this)
    }



    fun updateRaterList(raters: MutableList<Review>){
        _ratings = raters
    }




    //Not currently implemented
    //YES I KNOW THAT CAMPSITE LIKeLY WILL NOT HANDLE QR CODE GENERATION AND THIS FUNCTION WILL BE DELETED LATER, I AM JUST USING IT FOR NOW
    fun updateQRCode(enabled: Boolean){
        _hasQRCode = enabled
    }
    //The followinng work with campsiteEditingScreen.
    fun updateName(newName: String){
        _name = newName
    }
    fun updateLocation(newLocation: String){
        _location = newLocation
    }

    fun updateLocationLabel(newLabel: String){
        _locationLabel = newLabel.trim()
    }

    // ADDED: saves where the address in `location` really is on the map
    fun updateCoordinates(newLatitude: Double?, newLongitude: Double?){
        _latitude = newLatitude
        _longitude = newLongitude
    }

    fun updateDescription(newDescription: String){
        _description = newDescription
    }

    fun updateMaxOcc(newMaxOcc: Int){
        _maxOcc = newMaxOcc
    }

    fun updateTag(newTags: MutableList<String>){
        _tags.clear()
        for (item in newTags){
            _tags.add(item)
        }
    }
    fun addImage(image:Uri){
        _images.add(image)
    }
    fun removeImage(image:Uri){
        _images.remove(image)
    }
    fun addReservation(reservation:Reservation){

        //will use reservvation id to make sure the reservation does not already exist
        _reservations.add(reservation)
    }

    fun updateDateManager(newDateManager: DateManager){
        _dateManager = newDateManager
    }
    fun getImagesAsStrs(): MutableList<String> {

        val imagesAsStrs = mutableListOf<String>()
        for (image in _images) {
            imagesAsStrs.add(image.toString())
        }

        return imagesAsStrs

    }
    fun updateReservations(newReservations: MutableList<Reservation>){
        _reservations = newReservations
    }

    // Database stores images as a list of string.
    // On init, we must parse these strings as Uris
    fun updateLotteryId(newLotteryId: String?){
        _lotteryId= newLotteryId


    }
    init {

        for (image in images) {

            addImage(image.toUri())

        }

    }




}