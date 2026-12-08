package com.example.renderer

object RoadLayout {
    const val LANE_WIDTH = 3.4f

    // Main 3-lane carriageway (same direction as player)
    const val MAIN_ROAD_LEFT = -5.1f
    const val MAIN_ROAD_RIGHT = 5.1f
    const val MAIN_ROAD_WIDTH = MAIN_ROAD_RIGHT - MAIN_ROAD_LEFT // 10.2f

    // Raised median
    const val MEDIAN_LEFT = -6.9f
    const val MEDIAN_RIGHT = -5.1f
    const val MEDIAN_WIDTH = MEDIAN_RIGHT - MEDIAN_LEFT // 1.8f

    // Oncoming 2-lane carriageway
    const val ONCOMING_LEFT = -13.7f
    const val ONCOMING_RIGHT = -6.9f
    const val ONCOMING_WIDTH = ONCOMING_RIGHT - ONCOMING_LEFT // 6.8f

    // Sidewalks
    const val RIGHT_SIDEWALK_LEFT = 5.1f
    const val RIGHT_SIDEWALK_RIGHT = 10.4f
    const val LEFT_SIDEWALK_LEFT = -19.0f
    const val LEFT_SIDEWALK_RIGHT = -13.7f

    // Building front X planes
    const val RIGHT_BUILDING_X = 10.4f
    const val LEFT_BUILDING_X = -19.0f

    // Drivable lateral bounds for player (slightly allows riding shoulder before curb hit)
    const val PLAYER_MIN_X = -4.25f
    const val PLAYER_MAX_X = 4.25f

    fun laneCenterX(lane: Int): Float = when (lane) {
        0 -> -12.0f
        1 -> -8.6f
        2 -> -3.4f
        3 -> 0.0f
        4 -> 3.4f
        else -> 0.0f
    }

    fun nearestPlayerLane(x: Float): Int = when {
        x < -1.7f -> 2
        x > 1.7f -> 4
        else -> 3
    }
}
