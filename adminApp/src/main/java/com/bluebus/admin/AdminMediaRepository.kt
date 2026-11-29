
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

data class AdminMediaItem(
    val mediaId: String,
    val title: String,
    val category: String,
    val imageUrl: String,
    val isPublic: Boolean
)

object AdminMediaRepository {

    private val db = FirebaseFirestore.getInstance()

    private const val COLLECTION = "bus_media"
    private const val CHUNK_SIZE = 700 * 1024
    private const val MAX_SIZE = 20L * 1024L * 1024L

    private val mainHandler = Handler(Looper.getMainLooper())

    fun uploadImage(
        context: Context,
        uri: Uri,
        done: (String?, String?) -> Unit
    ) {
        uploadGalleryImage(context, uri, "bus", "बस की फोटो", done)
    }

    fun uploadGalleryImage(
        context: Context,
        uri: Uri,
        category: String,
        title: String,
        done: (String?, String?) -> Unit
    ) {
        Thread {
            var mediaId = ""

            try {
                val resolver = context.contentResolver

                val bytes = resolver.openInputStream(uri)?.use {
                    it.readBytes()
                } ?: throw IllegalArgumentException("फोटो पढ़ी नहीं जा सकी।")

                if (bytes.isEmpty()) {
                    throw IllegalArgumentException("फोटो खाली है।")
                }

                if (bytes.size.toLong() > MAX_SIZE) {
                    throw IllegalArgumentException("फोटो 20 MB से बड़ी है।")
                }

                val mimeType = resolver.getType(uri) ?: "image/jpeg"

                if (!mimeType.startsWith("image/")) {
                    throw IllegalArgumentException("केवल फोटो चुनें।")
                }

                var fileName = "bluebus_photo"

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

                mediaId = "${System.currentTimeMillis()}_${UUID.randomUUID()}"

                val mediaRef = db.collection(COLLECTION).document(mediaId)

                Tasks.await(
                    mediaRef.set(
                        mapOf(
                            "mediaId" to mediaId,
                            "fileName" to fileName,
                            "title" to title,
                            "category" to category,
                            "mimeType" to mimeType,
                            "size" to bytes.size.toLong(),
                            "folder" to category,
                            "public" to false,
                            "createdAt" to System.currentTimeMillis()
                        )
                    ),
                    60,
                    TimeUnit.SECONDS
                )

                var offset = 0
                var index = 0

                while (offset < bytes.size) {
                    val end = minOf(offset + CHUNK_SIZE, bytes.size)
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
                    done("firestore-media://$mediaId", null)
                }

            } catch (error: Exception) {
                if (mediaId.isNotBlank()) {
                    deleteMedia(mediaId) { }
                }

                mainHandler.post {
                    done(null, error.localizedMessage ?: "फोटो सेव नहीं हुई।")
                }
            }
        }.start()
    }

    fun loadImage(
        mediaUrl: String,
        done: (Bitmap?, String?) -> Unit
    ) {
        Thread {
            try {
                if (!mediaUrl.startsWith("firestore-media://")) {
                    throw IllegalArgumentException("फोटो रेफरेंस सही नहीं है।")
                }

                val mediaId = getMediaId(mediaUrl)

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
                        ?: throw IllegalStateException("फोटो का हिस्सा नहीं मिला।")
                    output.write(data)
                }

                val bytes = output.toByteArray()

                val bitmap = BitmapFactory.decodeByteArray(
                    bytes, 0, bytes.size
                ) ?: throw IllegalStateException("फोटो खुल नहीं सकी।")

                mainHandler.post { done(bitmap, null) }

            } catch (error: Exception) {
                mainHandler.post {
                    done(null, error.localizedMessage ?: "फोटो लोड नहीं हुई।")
                }
            }
        }.start()
    }

    fun loadCategory(
        category: String,
        done: (List<AdminMediaItem>, String?) -> Unit
    ) {
        db.collection(COLLECTION)
            .whereEqualTo("category", category)
            .get()
            .addOnSuccessListener { snapshot ->
                val items = snapshot.documents.map { doc ->
                    AdminMediaItem(
                        mediaId = doc.id,
                        title = doc.getString("title") ?: doc.getString("fileName") ?: "",
                        category = doc.getString("category") ?: "",
                        imageUrl = "firestore-media://${doc.id}",
                        isPublic = doc.getBoolean("public") == true
                    )
                }.sortedByDescending { item ->
                    snapshot.documents.firstOrNull {
                        it.id == item.mediaId
                    }?.getLong("createdAt") ?: 0L
                }

                done(items, null)
            }
            .addOnFailureListener { error ->
                done(emptyList(), error.localizedMessage ?: "फोटो सूची नहीं खुली।")
            }
    }

    fun setPublic(
        mediaId: String,
        isPublic: Boolean,
        done: (Boolean) -> Unit
    ) {
        db.collection(COLLECTION)
            .document(mediaId)
            .update("public", isPublic)
            .addOnSuccessListener { done(true) }
            .addOnFailureListener { done(false) }
    }

    fun deleteMedia(
        mediaId: String,
        done: (Boolean) -> Unit
    ) {
        val mediaRef = db.collection(COLLECTION).document(mediaId)

        mediaRef.collection("chunks")
            .get()
            .addOnSuccessListener { snapshot ->
                val batch = db.batch()

                snapshot.documents.forEach {
                    batch.delete(it.reference)
                }

                batch.delete(mediaRef)

                batch.commit()
                    .addOnSuccessListener { done(true) }
                    .addOnFailureListener { done(false) }
            }
            .addOnFailureListener { done(false) }
    }

    // फोटो डिलीट होने पर कितने bytes खाली हुए, उसकी जानकारी
    fun deleteMediaWithReport(
        mediaId: String,
        done: (Boolean, Long) -> Unit
    ) {
        val mediaRef = db.collection(COLLECTION).document(mediaId)

        mediaRef.get()
            .addOnSuccessListener { document ->
                val freedBytes = document.getLong("size") ?: 0L

                deleteMedia(mediaId) { success ->
                    done(success, if (success) freedBytes else 0L)
                }
            }
            .addOnFailureListener {
                done(false, 0L)
            }
    }

    // सभी BlueBus फोटो का कुल उपयोग
    fun loadStorageUsage(
        done: (Long, Int, String?) -> Unit
    ) {
        db.collection(COLLECTION)
            .get()
            .addOnSuccessListener { snapshot ->
                var totalBytes = 0L

                snapshot.documents.forEach { document ->
                    totalBytes += document.getLong("size") ?: 0L
                }

                done(totalBytes, snapshot.size(), null)
            }
            .addOnFailureListener { error ->
                done(
                    0L,
                    0,
                    error.localizedMessage ?: "स्टोरेज जानकारी नहीं मिली।"
                )
            }
    }

    fun getMediaId(mediaUrl: String): String {
        return mediaUrl.removePrefix("firestore-media://")
    }
}
