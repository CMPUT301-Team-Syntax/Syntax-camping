package com.example.syntax_camping.dataClasses
/**
 * The Date manager is attached to a campsite, and manages all the dates for that campsite,
 * allowing reservations to be added and removed and updating the date occupancy for it.
 *
 * @author Luke
 */
class DateManager(dates: MutableList<Date>) {

    private var _ownerSelectedDates = dates
    private var _filledDates = mutableListOf<Date>()

    private var _availableDates = mutableListOf<Date>()

    val filledDates: MutableList<Date>
        get(){
            updateFilledDates()
            return _filledDates
        }
    val availableDates: MutableList<Date>
        get(){
            updateAvailableDates()
            return _availableDates
        }

    // ADDED: every date this manager holds, full or not, so the repository can save them all
    val allDates: List<Date>
        get() = _ownerSelectedDates
    //updates the filled ddates to keep track of which dates are full
    fun updateFilledDates(){
        _filledDates.clear()
        for(date in _ownerSelectedDates){
            if (date.checkFull()){
                _filledDates.add(date)
            }
        }
    }
    //updates the dates of what is available
    fun updateAvailableDates(){
        _availableDates.clear()
        for(date in _ownerSelectedDates){
            if (!date.checkFull()){
                _availableDates.add(date)
            }
        }
    }
    //adds a reservation with the appropriate dates being updated for current capacity
    fun addReservation(dateToAddString: String, peopleWith: Int):Boolean{
        for(date in _ownerSelectedDates){
            if(date.dateString == dateToAddString){
                if(date.addOccupants(peopleWith)){
                    return true
                }



            }
        }
        return false
    }
    //removes from current occupancy all the people in a reservation on appropriate dates
    fun removeReservation(dateToAddString: String, peopleLeaving: Int):Boolean{
        for(date in _ownerSelectedDates){
            if(date.dateString == dateToAddString){
                if(date.removeOccupants(peopleLeaving)){
                    return true
                }



            }
        }
        return false
    }
}