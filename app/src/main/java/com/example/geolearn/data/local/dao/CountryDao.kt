package com.example.geolearn.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.geolearn.data.local.entity.CountryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CountryDao {

    @Query("SELECT * FROM countries ORDER BY common_name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CountryEntity>>

    @Query("SELECT * FROM countries WHERE alpha2 = :alpha2")
    suspend fun findByAlpha2(alpha2: String): CountryEntity?

    @Query("SELECT * FROM countries WHERE alpha3 = :alpha3")
    suspend fun findByAlpha3(alpha3: String): CountryEntity?

    @Query("SELECT * FROM countries WHERE alpha3 IN (:alpha3Codes)")
    suspend fun findAllByAlpha3(alpha3Codes: List<String>): List<CountryEntity>

    @Query("SELECT COUNT(*) FROM countries")
    suspend fun count(): Int

    /** Countries with enough data for a full round of clues; excludes territories when asked */
    @Query(
        """
        SELECT * FROM countries
        WHERE flag_png_url != ''
          AND population > 0
          AND capitals != '[]'
          AND (:unMembersOnly = 0 OR un_member = 1)
        ORDER BY alpha2 ASC
        """,
    )
    suspend fun playableCountries(unMembersOnly: Boolean): List<CountryEntity>

    /** Prefix matches outrank matches in the middle of a name */
    @Query(
        """
        SELECT * FROM countries
        WHERE common_name LIKE '%' || :query || '%' COLLATE NOCASE
           OR official_name LIKE '%' || :query || '%' COLLATE NOCASE
           OR alternate_names LIKE '%' || :query || '%' COLLATE NOCASE
        ORDER BY
            CASE WHEN common_name LIKE :query || '%' COLLATE NOCASE THEN 0 ELSE 1 END,
            common_name COLLATE NOCASE ASC
        LIMIT :limit
        """,
    )
    suspend fun search(query: String, limit: Int = 20): List<CountryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(countries: List<CountryEntity>)

    @Query("DELETE FROM countries")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(countries: List<CountryEntity>) {
        deleteAll()
        upsertAll(countries)
    }
}
