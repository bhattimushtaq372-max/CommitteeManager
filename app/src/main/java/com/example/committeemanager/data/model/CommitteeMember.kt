package com.example.committeemanager.data.model

data class CommitteeMember(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val phone: String = "",
    val avatarColorType: AvatarColorType = AvatarColorType.YELLOW,
    val initial: String = name.take(1).uppercase(),
    /** Paused members stay in the list but skip the draw and monthly payments. */
    val isActive: Boolean = true,
)

enum class AvatarColorType {
    YELLOW,
    RED,
    BLUE
}
