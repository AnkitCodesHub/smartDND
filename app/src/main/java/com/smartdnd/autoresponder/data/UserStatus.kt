package com.smartdnd.autoresponder.data

data class UserStatus(
    val id: String,
    val displayName: String,
    val emoji: String,
    val defaultMessage: String
) {
    companion object {
        fun allStatuses(): List<UserStatus> = listOf(
            UserStatus(
                id = AppConstants.STATUS_STUDYING,
                displayName = "Studying",
                emoji = "📚",
                defaultMessage = AppConstants.DEFAULT_MSG_STUDYING
            ),
            UserStatus(
                id = AppConstants.STATUS_SLEEPING,
                displayName = "Sleeping",
                emoji = "😴",
                defaultMessage = AppConstants.DEFAULT_MSG_SLEEPING
            ),
            UserStatus(
                id = AppConstants.STATUS_DRIVING,
                displayName = "Driving",
                emoji = "🚗",
                defaultMessage = AppConstants.DEFAULT_MSG_DRIVING
            ),
            UserStatus(
                id = AppConstants.STATUS_MEETING,
                displayName = "In a Meeting",
                emoji = "💼",
                defaultMessage = AppConstants.DEFAULT_MSG_MEETING
            )
        )

        fun fromId(id: String): UserStatus? = allStatuses().find { it.id == id }
    }
}
