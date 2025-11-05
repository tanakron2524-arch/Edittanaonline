package com.tana.edittanaonline.data

/**
 * A generic data class to represent an item being sent to the number pad dialog.
 * This acts as an adapter, allowing both Product and other billable items to be handled by the same UI component.
 */
data class ItemForNumPad(
    val sourceId: String, // The original ID, e.g., "P-001"
    val name: String,
    val defaultPrice: Double
)
