package com.example.formularosta.domain.model

data class Achievement(
    val id: String,
    val emoji: String,
    val titleRu: String,
    val titleEn: String,
    /** Условия оставлены для внутренней логики и намеренно не показываются в интерфейсе. */
    val descriptionRu: String,
    val descriptionEn: String,
    val stageRu: String,
    val stageEn: String,
    val rewardRu: String,
    val rewardEn: String,
    val buffType: AchievementBuffType,
    val bonusPercent: Long
)
