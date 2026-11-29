
package com.bluebus.admin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import com.google.android.gms.tasks.Tasks
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FirebaseFirestore
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

object AdminMediaRepository {

    private val db = FirebaseFirestore.getInstance()

    private const val COLLECTION = "bus_media"
    private const val CHUNK_SIZE = 700 * 1024
    private const val MAX_SIZE = 20L * 1024L * 1024L

    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * Gallery photo -> Firestore chunks.
     * Firebase Storage का इस्तेमाल नहीं होता।
     */
    fun uploadImage(
        context: Context,
        uri: Uri,
        done: (String?, String?) -> Unit
    ) {
        Thread {
            var mediaId = ""

            try {
                val resolver = context.contentResolver

                val bytes = resolver.openInputStream(uri)?.use {
                    it.readBytes()
                } ?: throw IllegalArgumentException(
                    "फोटो पढ़ी नहीं जा सकी।"
                )

                if (bytes.isEmpty()) {
                    throw IllegalArgumentException("फोटो खाली है।")
                }

                if (bytes.size.toLong() > MAX_SIZE) {
                    throw IllegalArgumentException(
                        "फोटो 20 MB से बड़ी है। छोटी फोटो चुनें।"
                    )
                }

                val mimeType =
                    resolver.getType(uri) ?: "image/jpeg"

                if (!mimeType.startsWith("image/")) {
                    throw IllegalArgumentException(
                        "कृपया केवल फोटो चुनें।"
                    )
                }

                var fileName = "bus_photo"
                resolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        fileName = cursor.getString(0) ?: fileName
                    }
                }

                mediaId =
                    "${System.currentTimeMillis()}_${UUID.randomUUID()}"

                val mediaRef = db.collection(COLLECTION)
                    .document(mediaId)

                Tasks.await(
                    mediaRef.set(
                        mapOf(
                            "mediaId" to mediaId,
                            "fileName" to fileName,
                            "mimeType" to mimeType,
                            "size" to bytes.size.toLong(),
                            "folder" to "bus_images",
                            "createdAt" to System.currentTimeMillis()
                        )
                    ),
                    60,
                    TimeUnit.SECONDS
                )

                var offset = 0
                var index = 0

                while (offset < bytes.size) {
                    val end = minOf(
                        offset + CHUNK_SIZE,
                        bytes.size
                    )

                    val chunk = bytes.copyOfRange(offset, end)

                    Tasks.await(
                        mediaRef.collection("chunks")
                            .document(index.toString())
                            .set(
                                mapOf(
                                    "index" to index,
                                    "data" to Blob.fromBytes(chunk)
                                )
                            ),
                        120,
                        TimeUnit.SECONDS
                    )

                    offset = end
                    index++
                }

                mainHandler.post {
                    done(
                        "firestore-media://$mediaId",
                        null
                    )
                }

            } catch (error: Exception) {

                if (mediaId.isNotBlank()) {
                    deleteMedia(mediaId) { }
                }

                mainHandler.post {
                    done(
                        null,
                        error.message ?: "फोटो सेव नहीं हो सकी।"
                    )
                }
            }
        }.start()
    }

    /**
     * Firestore chunks से Bitmap तैयार करें।
     */
    fun loadImage(
        mediaUrl: String,
        done: (Bitmap?, String?) -> Unit
    ) {
        Thread {
            try {
                if (!mediaUrl.startsWith("firestore-media://")) {
                    throw IllegalArgumentException(
                        "फोटो रेफरेंस सही नहीं है।"
                    )
                }

                val mediaId = mediaUrl.removePrefix(
                    "firestore-media://"
                )

                val chunks = Tasks.await(
                    db.collection(COLLECTION)
                        .document(mediaId)
                        .collection("chunks")
                        .orderBy("index")
                        .get(),
                    60,
                    TimeUnit.SECONDS
                )

                val output = ByteArrayOutputStream()

                chunks.documents.forEach { document ->
                    val data = document.getBlob("data")?.toBytes()
                        ?: throw IllegalStateException(
                            "फोटो का हिस्सा नहीं मिला।"
                        )

                    output.write(data)
                }

                val imageBytes = output.toByteArray()

                if (imageBytes.isEmpty()) {
                    throw IllegalStateException("फोटो खाली है।")
                }

                val bitmap = BitmapFactory.decodeByteArray(
                    imageBytes,
                    0,
                    imageBytes.size
                ) ?: throw IllegalStateException(
                    "फोटो खुल नहीं सकी।"
                )

                mainHandler.post {
                    done(bitmap, null)
                }

            } catch (error: Exception) {
                mainHandler.post {
                    done(
                        null,
                        error.message ?: "फोटो लोड नहीं हुई।"
                    )
                }
            }
        }.start()
    }

    /**
     * फोटो के सभी chunks और metadata हटाएँ।
     */
    fun deleteMedia(
        mediaId: String,
        done: (Boolean) -> Unit
    ) {
        val mediaRef = db.collection(COLLECTION)
            .document(mediaId)

        mediaRef.collection("chunks")
            .get()
            .addOnSuccessListener { snapshot ->

                val batch = db.batch()

                snapshot.documents.forEach {
                    batch.delete(it.reference)
                }

                batch.delete(mediaRef)

                batch.commit()
                    .addOnSuccessListener {
                        done(true)
                    }
                    .addOnFailureListener {
                        done(false)
                    }
            }
            .addOnFailureListener {
                done(false)
            }
    }

    /**
     * firestore-media://... से Media ID निकालें।
     */
    fun getMediaId(mediaUrl: String): String {
        return mediaUrl.removePrefix("firestore-media://")
    }
}
