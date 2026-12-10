package com.example.formularosta.data.repository

import com.example.formularosta.data.local.GamePreferences
import com.example.formularosta.domain.repository.AchievementsRepository

class SharedPrefsAchievementsRepository(
    private val preferences: GamePreferences
) : AchievementsRepository {

    override fun unlocked(): MutableSet<String> = preferences.readAchievements()

    override fun save(ids: Set<String>) = preferences.writeAchievements(ids)

    override fun unlock(id: String): Boolean {
        val ids = unlocked()
        if (!ids.add(id)) return false
        save(ids)
        return true
    }
}
