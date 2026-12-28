package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CarPreset(val label: String) {
    SEDAN("Sedan"),
    SUV("SUV"),
    CUSTOM("My Car"),
}

enum class ServiceType(val label: String) {
    OIL_CHANGE("Oil Change"),
    GENERAL_SERVICE("Full Service"),
    BRAKES("Brakes"),
    TYRES("Tyres"),
    BATTERY("Battery"),
    INSPECTION("Inspection"),
    OTHER("Other"),
}

@Entity(tableName = "vehicle_profile")
data class VehicleProfile(
    @PrimaryKey val id: Int = 1,
    val name: String = "My Car",
    val plateNumber: String = "",
    val modelPreset: String = CarPreset.SEDAN.name,
    val customPhotoPath: String? = null,
    val odometerKm: Double = 42500.0,
    val lastOilChangeKm: Double = 38000.0,
    val oilIntervalKm: Double = 10000.0,
    val lastOilChangeDateMillis: Long = System.currentTimeMillis(),
    val darkThemeEnabled: Boolean = true,
) {
    val nextOilDueKm: Double
        get() = lastOilChangeKm + oilIntervalKm

    val oilKmSinceChange: Double
        get() = (odometerKm - lastOilChangeKm).coerceAtLeast(0.0)

    val oilKmRemaining: Double
        get() = nextOilDueKm - odometerKm

    val oilProgressFraction: Float
        get() = if (oilIntervalKm <= 0.0) 1f else (oilKmSinceChange / oilIntervalKm).toFloat().coerceIn(0f, 1f)

    val presetEnum: CarPreset
        get() = runCatching { CarPreset.valueOf(modelPreset) }.getOrDefault(CarPreset.SEDAN)
}

@Entity(tableName = "service_records")
data class ServiceRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateMillis: Long = System.currentTimeMillis(),
    val odometerKm: Double = 0.0,
    val serviceType: String = ServiceType.GENERAL_SERVICE.name,
    val title: String = "",
    val garageName: String = "",
    val notes: String = "",
    val costAmount: Double = 0.0,
) {
    val typeEnum: ServiceType
        get() = runCatching { ServiceType.valueOf(serviceType) }.getOrDefault(ServiceType.OTHER)
}
