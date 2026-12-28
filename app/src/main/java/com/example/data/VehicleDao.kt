package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicle_profile WHERE id = 1")
    fun observeVehicleProfile(): Flow<VehicleProfile?>

    @Query("SELECT * FROM vehicle_profile WHERE id = 1")
    suspend fun getVehicleProfileOnce(): VehicleProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVehicleProfile(profile: VehicleProfile)

    @Query("UPDATE vehicle_profile SET odometerKm = :odometerKm WHERE id = 1")
    suspend fun updateOdometer(odometerKm: Double)

    @Query("SELECT * FROM service_records ORDER BY dateMillis DESC, id DESC")
    fun observeServiceRecords(): Flow<List<ServiceRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServiceRecord(record: ServiceRecord)

    @Delete
    suspend fun deleteServiceRecord(record: ServiceRecord)
}
