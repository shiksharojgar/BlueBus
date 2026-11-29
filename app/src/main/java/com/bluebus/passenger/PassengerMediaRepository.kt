
package com.bluebus.passenger

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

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
}
