package com.cbferz.mushokutensei

/**
 * Centralized runtime configuration.
 * Gameplay and rendering systems must read shared tuning values from here.
 */
object GameConfig {
    const val TARGET_FPS = 60
    const val FIXED_DELTA_SECONDS = 1f / TARGET_FPS

    const val WORLD_CHUNK_SIZE = 32f
    const val WORLD_VIEW_DISTANCE_CHUNKS = 3

    const val CAMERA_FIELD_OF_VIEW_DEGREES = 67f
    const val CAMERA_NEAR_PLANE = 0.1f
    const val CAMERA_FAR_PLANE = 250f
    const val CAMERA_FOLLOW_DISTANCE = 6.5f
    const val CAMERA_FOLLOW_HEIGHT = 3.2f

    const val PLAYER_WALK_SPEED = 3.2f
    const val PLAYER_RUN_SPEED = 5.4f

    const val MAX_DELTA_SECONDS = 0.25f
    const val AUTOSAVE_INTERVAL_SECONDS = 30f
}
