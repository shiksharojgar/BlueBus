
package com.bluebus.passenger

import com.google.firebase.firestore.FirebaseFirestore

object BusRouteRepository {

    private val db = FirebaseFirestore.getInstance()

    fun findRoutes(
        from: String,
        to: String,
        onSuccess: (List<BusRoute>) -> Unit,
        onError: (String) -> Unit
    ) {
        val start = from.trim()
        val destination = to.trim()

        if (start.isEmpty() || destination.isEmpty()) {
            onSuccess(emptyList())
            return
        }

        db.collection("bus_routes")
            .whereEqualTo("status", "approved")
            .whereEqualTo("isVerified", true)
            .get()
            .addOnSuccessListener { snapshot ->

                val routes = snapshot.documents.mapNotNull { document ->

                    val busName =
                        document.getString("busName") ?: return@mapNotNull null

                    val operator =
                        document.getString("operatorName") ?: ""

                    val startPoint =
                        document.getString("startPoint") ?: ""

                    val endPoint =
                        document.getString("endPoint") ?: ""

                    val stops = document.get("stops")
                        as? List<String>
                        ?: listOf(startPoint, endPoint)

                    BusRoute(
                        routeId = document.id,
                        busName = busName,
                        operatorName = operator,
                        startPoint = startPoint,
                        endPoint = endPoint,
                        stops = stops,
                        departureTime = document.getString("departureTime"),
                        arrivalTime = document.getString("arrivalTime"),
                        fare = document.getString("fare"),
                        isVerified = document.getBoolean("isVerified") == true,
                        source = document.getString("source") ?: "",
                        lastVerifiedDate = document.getString("lastVerifiedDate")
                        imageUrl = document.getString("imageUrl")
                    )
                }

                val matchingRoutes = routes.filter { route ->

                    val fromIndex = route.stops.indexOfFirst {
                        it.equals(start, ignoreCase = true)
                    }

                    val toIndex = route.stops.indexOfFirst {
                        it.equals(destination, ignoreCase = true)
                    }

                    fromIndex >= 0 && toIndex > fromIndex
                }

                onSuccess(matchingRoutes)
            }
            .addOnFailureListener { error ->
                onError(
                    error.localizedMessage
                        ?: "बसों की जानकारी लोड नहीं हो सकी।"
                )
            }
    }
}
