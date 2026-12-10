package com.example.formularosta.domain.model

data class MultiplicationTrialDefinition(
    val id: Int,
    val titleRu: String,
    val titleEn: String,
    val debuffRu: String,
    val debuffEn: String,
    val objectiveRu: String,
    val objectiveEn: String,
    val buffRu: String,
    val buffEn: String,
    val durationSeconds: Int,
    val targetFormulas: Int,
    val rule: MultiplicationTrialRule = MultiplicationTrialRule.NONE
)
