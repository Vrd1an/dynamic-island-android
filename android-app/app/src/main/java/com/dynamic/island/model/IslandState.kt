package com.dynamic.island.model

/**
 * State definition for Dynamic Island scenario and presentation
 */
enum class ScenarioType {
    IDLE,
    MUSIC,
    CALL,
    TIMER,
    CHARGING,
    SPLIT
}

data class IslandScenarioData(
    val type: ScenarioType = ScenarioType.IDLE,
    val isExpanded: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val leadingIconRes: Int? = null,
    val trailingIconRes: Int? = null,
    val trailingText: String? = null,
    val progress: Int = 0,
    val isPlaying: Boolean = false,
    val compactWidthDp: Int = 124,
    val expandedWidthDp: Int = 360,
    val expandedHeightDp: Int = 180
)
