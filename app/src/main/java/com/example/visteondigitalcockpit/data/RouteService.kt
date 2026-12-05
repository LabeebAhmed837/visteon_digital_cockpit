
package com.example.visteondigitalcockpit.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class RouteResult(
    val coordinates: List<Pair<Double, Double>>,
    val distance: Double,
    val duration: Double,
    val steps: List<RouteStep>
)
data class RouteStep(
    val instruction: String,
    val distance: Double,
    val roadName: String,
    val latitude: Double,
    val longitude: Double
)

object RouteService {

    private val client = OkHttpClient()

    suspend fun getRoute(
        startLatitude: Double,
        startLongitude: Double,
        endLatitude: Double,
        endLongitude: Double
    ): RouteResult? = withContext(Dispatchers.IO) {

        val url =
            "https://router.project-osrm.org/route/v1/driving/" +
                    "$startLongitude,$startLatitude;" +
                    "$endLongitude,$endLatitude" +
                    "?overview=full&geometries=geojson&steps=true"

        val request = Request.Builder()
            .url(url)
            .build()

        try {
            client.newCall(request).execute().use { response ->

                if (!response.isSuccessful) return@withContext null

                val body = response.body?.string()
                    ?: return@withContext null

                val json = JSONObject(body)

                if (json.getString("code") != "Ok") {
                    return@withContext null
                }

                val route = json
                    .getJSONArray("routes")
                    .getJSONObject(0)

                val distance = route.getDouble("distance")
                val duration = route.getDouble("duration")
                // Get navigation steps from the first route leg
                val legs = route.getJSONArray("legs")
                val leg = legs.getJSONObject(0)
                val osrmSteps = leg.getJSONArray("steps")

                val steps = mutableListOf<RouteStep>()

                for (i in 0 until osrmSteps.length()) {

                    val step = osrmSteps.getJSONObject(i)

                    val maneuver = step.getJSONObject("maneuver")

                    val type = maneuver.optString("type")
                    val modifier = maneuver.optString("modifier")
                    val roadName = step.optString("name", "")

                    val location = maneuver.getJSONArray("location")

                    val longitude = location.getDouble(0)
                    val latitude = location.getDouble(1)

                    val instruction = when (type) {
                        "depart" -> "Start your journey"
                        "arrive" -> "You have arrived"
                        "turn" -> "Turn ${modifier.ifBlank { "ahead" }}"
                        "continue" -> "Continue ${modifier.ifBlank { "straight" }}"
                        "new name" -> "Continue onto $roadName"
                        "merge" -> "Merge ${modifier}"
                        "on ramp" -> "Take the ramp"
                        "off ramp" -> "Take the exit ramp"
                        "roundabout", "rotary" -> "Enter the roundabout"
                        "fork" -> "Keep ${modifier}"
                        "end of road" -> "At the end of the road, turn ${modifier}"
                        else -> "Continue on your route"
                    }

                    steps.add(
                        RouteStep(
                            instruction = instruction,
                            distance = step.getDouble("distance"),
                            roadName = roadName,
                            latitude = latitude,
                            longitude = longitude
                        )
                    )
                    android.util.Log.d(
                        "ROUTE_STEPS",
                        "Step $i: $instruction | Road: $roadName | Distance: ${step.getDouble("distance")} m"
                    )
                }

                val geometry = route
                    .getJSONObject("geometry")
                    .getJSONArray("coordinates")

                val coordinates = mutableListOf<Pair<Double, Double>>()

                for (i in 0 until geometry.length()) {
                    val point = geometry.getJSONArray(i)

                    val longitude = point.getDouble(0)
                    val latitude = point.getDouble(1)

                    coordinates.add(latitude to longitude)
                }

                RouteResult(
                    coordinates = coordinates,
                    distance = distance,
                    duration = duration,
                    steps = steps
                )
            }
        } catch (e: Exception) {
            null
        }
    }
}
