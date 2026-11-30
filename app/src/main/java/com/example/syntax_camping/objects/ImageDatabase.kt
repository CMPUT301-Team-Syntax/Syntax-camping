package com.example.syntax_camping

import android.util.Log
import com.example.syntax_camping.dataClasses.StoredImage
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.android.gms.tasks.Tasks

/**
 * @author Sorachat Chaichana
 * Date: 2026-11-26
 *
 * Object responsible for retrieving, managing, and deleting images stored in Firebase Storage.
 * Primarily supports the admin's image browsing screen and
 * the removal of images associated with users and campsites.
 *
 * Suspended functions allow asynchronous Firebase operations to complete
 * without blocking the calling thread.
 */
object ImageDatabase {

    private val storage = FirebaseStorage.getInstance(
        "gs://syntaxcamping.firebasestorage.app"
    )

    private val storageRef = storage.reference   //Reference to our storage folder.

    //Gets all images as a list of StoredImage objects from a specific category.
    suspend fun getImages(category: String): List<StoredImage> {

        val images = mutableListOf<StoredImage>()

        val folders = storageRef.child(category)
            .listAll().await().prefixes

        //Gets images from all folders, then create a StorageImage class object for every image.
        for (folder in folders) {
            val files = folder.listAll().await().items  //Wait till firebase storage retrieves all its folders.

            //For each file in the folders, get its Url (to display) and metadata (for info).
            for (file in files) {
                val url = file.downloadUrl.await().toString()
                val metadata = file.metadata.await()

                images.add(
                    StoredImage(
                        name = file.name,
                        downloadUrl = url,
                        storagePath = file.path,
                        parentId = folder.name,
                        category = category,
                        uploadedAt = metadata.creationTimeMillis
                    )
                )
            }
        }
        return images
    }

    /**
     * Retrieves all images associated with users and campsites.
     * @return A combined list of [StoredImage] objects from both storage categories.
     */
    suspend fun getAllImages(): List<StoredImage> {    suspend fun getAllImages(): List<StoredImage> {
        return getImages("campsites") + getImages("users")
    }

    /**
     * Retrieves all images stored within a specified category in Firebase Storage.
     * @param category The storage category, such as "users" or "campsites".
     * @return A list of [StoredImage] objects belonging to the specified category.
     */
    suspend fun getImageOwnerName(image: StoredImage): String {

        val document = FirebaseFirestore.getInstance()
            .collection(image.category)
            .document(image.parentId)
            .get()
            .await()

        return when (image.category) {
            "campsites" -> document.getString("name") ?: "Unknown campsite."
            "users" -> document.getString("displayName") ?: "Unknown user."
            else -> "Unknown (neither campsite nor user)."
        }
    }

        /**
         * Deletes an individual image from Firebase Storage and removes its
         * associated download URL reference from Firestore.
         * For campsite images, the download URL is removed from the images list.
         * For user images, the profile image URL is cleared if it matches
         * the deleted image.
         * @param image The stored image to be deleted.
         */
    suspend fun deleteImage(image: StoredImage) {
        val db = FirebaseFirestore.getInstance()
        val documentRef = db.collection(image.category)
            .document(image.parentId)

        val document = documentRef.get().await()

        //1. Remove image reference from Firestore.
        if (document.exists()) {
            when (image.category) {
                "campsites" -> {
                    documentRef.update("images",
                        FieldValue.arrayRemove(image.downloadUrl)
                    ).await()
                }

                "users" -> {
                    if (document.getString("profileImageUrl") == image.downloadUrl) {
                        documentRef.update("profileImageUrl", "").await()
                    }
                }
            }
        }

        //2. Delete the actual image file from Firebase storage.
        storageRef.child(image.storagePath).delete().await()
    }

        /**
         * Deletes all image files directly stored within a specified user's
         * or campsite's storage folder.
         * @param category The storage category, either "users" or "campsites".
         * @param parentId The unique identifier of the associated user or campsite.
         * @param onComplete Callback invoked with true if all image deletions
         * succeed, or false if validation or a Firebase operation fails.
         */
    fun deleteImages(
        category: String,
        parentId: String,
        onComplete: (Boolean) -> Unit
    ) {
        if (category !in listOf("users", "campsites") ||
            parentId.isBlank() ||
            parentId.contains("/")
            ) { onComplete(false)
                return
        }

        val storageRef = FirebaseStorage
            .getInstance("gs://syntaxcamping.firebasestorage.app")
            .reference
            .child("$category/$parentId")

        //Delete all images associated to the parent ID.
        storageRef.listAll()
            .addOnSuccessListener { result ->

                val deleteTasks = result.items.map { image -> image.delete() }

                Tasks.whenAll(deleteTasks)
                    .addOnSuccessListener { onComplete(true) }
                    .addOnFailureListener { onComplete(false) }
            }
            .addOnFailureListener { onComplete(false) }
    }


}