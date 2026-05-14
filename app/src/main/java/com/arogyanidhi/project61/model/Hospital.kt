package com.arogyanidhi.project61.model

import androidx.annotation.StringRes

data class Hospital(
    @StringRes val nameResId: Int,
    @StringRes val districtResId: Int,
    @StringRes val addressResId: Int,
    val contact: String,
    val supportedSchemes: List<String>,
    val latitude: Double,
    val longitude: Double
)
