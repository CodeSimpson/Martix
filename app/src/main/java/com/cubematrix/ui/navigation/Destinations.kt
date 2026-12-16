package com.cubematrix.ui.navigation

object Destinations {
    const val PROJECT_LIST = "projects"
    const val EDITOR = "editor/{projectId}"
    const val THREE_REVIEWS = "threviews/{projectId}"

    fun editor(projectId: String) = "editor/$projectId"
    fun threeReviews(projectId: String) = "threviews/$projectId"
}
