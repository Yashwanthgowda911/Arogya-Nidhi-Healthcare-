package com.arogyanidhi.project61.model

import androidx.annotation.StringRes

data class HealthScheme(
    val id: String,
    @StringRes val nameResId: Int,
    @StringRes val descriptionResId: Int,
    val requiredDocumentsResIds: List<Int>,
    val eligibilityCriteria: EligibilityCriteria
)

data class EligibilityCriteria(
    val maxAnnualIncome: Int? = null,
    val requiresBpl: Boolean = false,
    val occupations: List<String>? = null,
    val requiresDisability: Boolean = false,
    val minFamilySize: Int? = null
)
