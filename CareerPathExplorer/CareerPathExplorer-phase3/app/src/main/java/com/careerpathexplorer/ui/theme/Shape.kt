package com.careerpathexplorer.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Generous rounding suits the soft pastel palette. */
val CareerPathShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),   // badges
    small = RoundedCornerShape(10.dp),       // chips, text fields
    medium = RoundedCornerShape(16.dp),      // cards, answer options
    large = RoundedCornerShape(24.dp),       // hero cards, bottom sheets
    extraLarge = RoundedCornerShape(32.dp),  // onboarding illustration frames
)

/** Fully rounded pill used for primary buttons. */
val PillShape = RoundedCornerShape(percent = 50)
