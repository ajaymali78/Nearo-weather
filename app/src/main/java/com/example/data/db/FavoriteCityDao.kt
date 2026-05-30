package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteCityDao {
    @Query("SELECT * FROM favorite_cities ORDER BY dateAdded DESC")
    fun getAllFavoriteCities(): Flow<List<FavoriteCity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCity(city: FavoriteCity)

    @Delete
    suspend fun deleteCity(city: FavoriteCity)

    @Query("DELETE FROM favorite_cities WHERE cityNameLcase = :cityNameLcase")
    suspend fun deleteCityByName(cityNameLcase: String)

    @Query("SELECT EXISTS(SELECT * FROM favorite_cities WHERE cityNameLcase = :cityNameLcase)")
    suspend fun isFavorite(cityNameLcase: String): Boolean
}
