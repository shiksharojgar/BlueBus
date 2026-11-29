
package com.bluebus.passenger

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit


data class PassengerMediaItem(
    val mediaId: String,
    val title: String,
    val category: String,
    val imageUrl: String
)

object PassengerMediaRepository {

    private val db = FirebaseFirestore.getInstance()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun loadImage(
        mediaUrl: String,
        onSuccess: (Bitmap) -> Unit,
        onError: (String) -> Unit
    ) {
        Thread {
            try {
                if (!mediaUrl.startsWith("firestore-media://")) {
                    throw IllegalArgumentException("फोटो रेफरेंस सही नहीं है।")
                }

                val mediaId = mediaUrl.removePrefix("firestore-media://")

                val chunks = Tasks.await(
                    db.collection("bus_media")
                        .document(mediaId)
                        .collection("chunks")
                        .orderBy("index")
                        .get(),
                    60,
                    TimeUnit.SECONDS
                )

                val output = ByteArrayOutputStream()

                chunks.documents.forEach { document ->
                    val bytes = document.getBlob("data")?.toBytes()
                        ?: throw IllegalStateException("फोटो का हिस्सा नहीं मिला।")

                    output.write(bytes)
                }

                val imageBytes = output.toByteArray()

                if (imageBytes.isEmpty()) {
                    throw IllegalStateException("फोटो खाली है।")
                }

                val bitmap = BitmapFactory.decodeByteArray(
                    imageBytes,
                    0,
                    imageBytes.size
                ) ?: throw IllegalStateException("फोटो खुल नहीं सकी।")

                mainHandler.post {
                    onSuccess(bitmap)
                }

            } catch (error: Exception) {
                mainHandler.post {
                    onError(
                        error.localizedMessage ?: "फोटो लोड नहीं हुई।"
                    )
                }
            }
        }.start()
    }

    
    fun loadCategoryImages(
        category: String,
        onResult: (List<PassengerMediaItem>, String?) -> Unit
    ) {
        db.collection("bus_media")
            .whereEqualTo("category", category)
            .whereEqualTo("public", true)
            .get()
            .addOnSuccessListener { snapshot ->

                val items = snapshot.documents.map { document ->
                    val mediaId = document.id

                    PassengerMediaItem(
                        mediaId = mediaId,
                        title = document.getString("title") ?: "BlueBus फोटो",
                        category = document.getString("category") ?: category,
                        imageUrl = "firestore-media://$mediaId"
                    )
                }

                onResult(items, null)
            }
            .addOnFailureListener { error ->
                onResult(
                    emptyList(),
                    error.localizedMessage ?: "फोटो लोड नहीं हुई।"
                )
            }
    }

}
