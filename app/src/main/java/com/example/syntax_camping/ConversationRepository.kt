package com.example.syntax_camping

import com.example.syntax_camping.dataClasses.Conversation
import com.example.syntax_camping.dataClasses.Message
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

// ConversationRepository
// Author: Andrew
// documentation won't be provided as none of these methods should be used outside of ConversationScreen.kt
// let me know personally if you need documentation

object ConversationRepository {

    private var _conversations: MutableList<Conversation> = mutableListOf<Conversation>()
    private var refreshVersion = 0L // used so that if our refreshConversationCache fails, we preserve old conversations list

    fun getConversations(): MutableList<Conversation> {
        return _conversations
    }

    // returns a Conversation object based on matching conversationId

    fun getConversation(
        conversationId: String,
        onSuccess: (Conversation) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val conversationRef = FirebaseFirestore.getInstance()
            .collection("conversations")
            .document(conversationId)

        conversationRef.get()
            .addOnSuccessListener { conversation ->
                if (!conversation.exists()) {
                    onError(NoSuchElementException("Conversation '$conversationId' was not found"))
                    return@addOnSuccessListener
                }

                val participants = (conversation.get("participants") as? List<*>)
                    .orEmpty()
                    .filterIsInstance<String>()

                conversationRef.collection("messages").get()
                    .addOnSuccessListener { snapshot ->
                        val messages = snapshot.documents
                            .map { document ->
                                Message(
                                    messageId = document.id,
                                    sender = document.getString("sender").orEmpty(),
                                    contents = document.getString("contents").orEmpty(),
                                    createdAt = document.getTimestamp("createdAt")
                                )
                            }
                            .sortedWith(compareBy<Message> { it.createdAt }.thenBy { it.messageId })
                            .toMutableList()

                        // convert back to mutableList (online resources suggested using List with firebase)

                        onSuccess(
                            Conversation(
                                conversationId = conversation.id,
                                participants = participants.toMutableList(),
                                messages = messages.toMutableList()
                            )
                        )
                    }
                    .addOnFailureListener { error -> onError(error) }
            }
            .addOnFailureListener { error -> onError(error) }

    }

    // similar to CampsiteRepository, we need to refresh the cache, basically "update" our stored list of conversations

    fun refreshConversationCache(
        deviceId: String,
        onSuccess: (List<Conversation>) -> Unit,
        onError: (Exception) -> Unit,
        adminMode: Boolean = false
    ) {

        // make sure that we don't overwrite our cache with an empty list if error getting data
        val version = ++refreshVersion

        val collection = FirebaseFirestore.getInstance().collection("conversations")
        val query = if (adminMode) {
            collection
        } else {
            collection.whereArrayContains("participants", deviceId)
        }

        query.get()
            .addOnSuccessListener { snapshot ->
                if (version != refreshVersion) return@addOnSuccessListener

                if (snapshot.isEmpty) {
                    _conversations = mutableListOf<Conversation>()
                    onSuccess(_conversations)
                    return@addOnSuccessListener
                }

                val loaded = mutableListOf<Conversation>()
                var failed = false

                snapshot.documents.forEach { document ->
                    getConversation(
                        conversationId = document.id,
                        onSuccess = { conversation ->
                            if (version == refreshVersion && !failed) {
                                loaded.add(conversation)

                                if (loaded.size == snapshot.size()) {
                                    if (!adminMode) {
                                        _conversations = loaded.toMutableList()
                                    }
                                    onSuccess(loaded.toList())
                                }
                            }
                        },
                        onError = { error ->
                            if (version == refreshVersion && !failed) {
                                failed = true
                                onError(error)
                            }
                        }
                    )
                }
            }
            .addOnFailureListener { error ->
                if (version == refreshVersion) onError(error)
            }
    }

    // maybe should be in Database.kt ??
    // update a conversation by conversationId with a new message

    fun updateConversation(
        convoId: String,
        message: Message,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        FirebaseFirestore.getInstance()
            .collection("conversations")
            .document(convoId)
            .collection("messages")
            .document(message.messageId)
            .set(
                mapOf(
                    "sender" to message.sender,
                    "contents" to message.contents,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error -> onError(error) }
    }

    // when we message a lottery participant, we must first check if a conversation exists already
    // if it does, no problem
    // if it does not, we must create a new conversation.

    fun getOrCreateConversation(
        recipientId: String,
        onSuccess: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        if (globalDeviceId.isBlank() ||
            recipientId.isBlank() ||
            globalDeviceId == recipientId
        ) {
            onError(IllegalArgumentException("Choose a valid conversation recipient."))
            return
        }

        val participants = listOf(globalDeviceId, recipientId).sorted()
        val db = FirebaseFirestore.getInstance()
        val conversations = db.collection("conversations")

        // reuse an existing thread even if it was created with a different document ID
        conversations.whereArrayContains("participants", globalDeviceId).get()
            .addOnSuccessListener { snapshot ->
                val existing = snapshot.documents.firstOrNull { document ->
                    val ids = document.get("participants") as? List<*>
                    ids?.size == 2 && ids.containsAll(participants)
                }

                if (existing != null) {
                    onSuccess(existing.id)
                    return@addOnSuccessListener
                }

                val key = participants.joinToString("|") { "${it.length}:$it" }
                val id = android.util.Base64.encodeToString(
                    key.toByteArray(Charsets.UTF_8),
                    android.util.Base64.URL_SAFE or
                            android.util.Base64.NO_WRAP or
                            android.util.Base64.NO_PADDING
                )

                val conversation = conversations.document(id)
                db.runTransaction { transaction ->
                    if (!transaction.get(conversation).exists()) {
                        transaction.set(conversation, mapOf("participants" to participants))
                    }
                    conversation.id
                }
                    .addOnSuccessListener { onSuccess(it) }
                    .addOnFailureListener { onError(it) }
            }
            .addOnFailureListener { onError(it) }
    }

    // when a user is deleted, we must look at every conversation they are a part of
    // and replace their deviceId with some "Deleted User" profile's device Id, so that
    // other participants know what happened to them

    fun anonymizeDeletedParticipant(
        deletedDeviceId: String,
        onSuccess: () -> Unit,
        onError: (Exception) -> Unit
    ) {
        val deletedUserMarker = "aDeletedUser"

        if (deletedDeviceId.isBlank() || deletedDeviceId == deletedUserMarker) {
            onError(IllegalArgumentException("A valid deleted user ID is required."))
            return
        }

        val db = FirebaseFirestore.getInstance()

        db.collection("conversations")
            .whereArrayContains("participants", deletedDeviceId)
            .get()
            .addOnSuccessListener { snapshot ->
                val updates = snapshot.documents.map { document ->
                    db.runTransaction { transaction ->
                        val conversation = transaction.get(document.reference)
                        val participants = (conversation.get("participants") as? List<*>)
                            .orEmpty()
                            .filterIsInstance<String>()

                        if (deletedDeviceId in participants) {
                            val updatedParticipants = participants
                                .map { id ->
                                    if (id == deletedDeviceId) deletedUserMarker else id
                                }
                                .distinct()

                            transaction.update(
                                document.reference,
                                "participants",
                                updatedParticipants
                            )
                        }

                        Unit
                    }
                }

                // ChatGPT suggests that we wait for every conversation update before continuing account deletion.
                // but we never actually handle the error in the caller function so oh well

                Tasks.whenAll(updates)
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { error -> onError(error) }
            }
            .addOnFailureListener { error -> onError(error) }
    }

}