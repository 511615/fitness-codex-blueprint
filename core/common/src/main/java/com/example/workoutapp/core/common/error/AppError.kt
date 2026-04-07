package com.example.workoutapp.core.common.error

import com.example.workoutapp.core.common.text.UiText

data class AppError(
    val title: UiText,
    val message: UiText,
    val primaryActionLabel: UiText? = null,
)
