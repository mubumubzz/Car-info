package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class VehicleRepository(
    private val context: Context,
    private val dao: VehicleDao,
) {
    val vehicleProfile: Flow<VehicleProfile?> = dao.observeVehicleProfile()
    val serviceRecords: Flow<List<ServiceRecord>> = dao.observeServiceRecords()

    suspend fun ensureDefaultProfile() {
        if (dao.getVehicleProfileOnce() == null) {
            dao.upsertVehicleProfile(VehicleProfile())
        }
    }

    suspend fun saveProfile(profile: VehicleProfile) {
        dao.upsertVehicleProfile(profile)
    }

    suspend fun updateOdometer(odometerKm: Double) {
        dao.updateOdometer(odometerKm.coerceAtLeast(0.0))
    }

    suspend fun saveServiceRecord(record: ServiceRecord) {
        dao.upsertServiceRecord(record)
        // Automatically sync oil change tracker & odometer when logging an oil change
        val current = dao.getVehicleProfileOnce() ?: VehicleProfile()
        var updated = current
        if (record.odometerKm > current.odometerKm) {
            updated = updated.copy(odometerKm = record.odometerKm)
        }
        if (record.typeEnum == ServiceType.OIL_CHANGE && record.odometerKm >= current.lastOilChangeKm) {
            updated = updated.copy(
                lastOilChangeKm = record.odometerKm,
                lastOilChangeDateMillis = record.dateMillis,
            )
        }
        if (updated != current) {
            dao.upsertVehicleProfile(updated)
        }
    }

    suspend fun deleteServiceRecord(record: ServiceRecord) {
        dao.deleteServiceRecord(record)
    }

    suspend fun persistCarPhotoFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dest = File(context.filesDir, "active_car_photo_${System.currentTimeMillis()}.jpg")
            // Clean up older local car photos to avoid clutter
            context.filesDir.listFiles { file ->
                file.name.startsWith("active_car_photo_") && file.extension == "jpg"
            }?.forEach { it.delete() }

            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            dest.absolutePath
        }.getOrNull()
    }
}
