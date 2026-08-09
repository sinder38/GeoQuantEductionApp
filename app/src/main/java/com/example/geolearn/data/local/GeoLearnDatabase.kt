package com.example.geolearn.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.geolearn.data.local.dao.CountryDao
import com.example.geolearn.data.local.dao.DailyChallengeDao
import com.example.geolearn.data.local.dao.GuessDao
import com.example.geolearn.data.local.entity.CountryEntity
import com.example.geolearn.data.local.entity.DailyChallengeEntity
import com.example.geolearn.data.local.entity.GuessEntity

/** Bump the version and add a migration when the schema changes; exported to app/schemas */
@Database(
    entities = [
        CountryEntity::class,
        GuessEntity::class,
        DailyChallengeEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class GeoLearnDatabase : RoomDatabase() {

    abstract fun countryDao(): CountryDao

    abstract fun guessDao(): GuessDao

    abstract fun dailyChallengeDao(): DailyChallengeDao

    companion object {
        const val NAME = "geolearn.db"
    }
}
