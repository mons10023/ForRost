package com.example.formularosta.domain.repository

/** Постоянные достижения хранятся отдельно от числового прогресса. */
interface AchievementsRepository {
    fun unlocked(): MutableSet<String>
    fun save(ids: Set<String>)
    fun unlock(id: String): Boolean
}
