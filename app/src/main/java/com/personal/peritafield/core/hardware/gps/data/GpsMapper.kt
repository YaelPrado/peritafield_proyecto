package com.personal.peritafield.core.hardware.gps.data

import android.location.Location
import android.os.Build
import com.personal.peritafield.core.hardware.gps.domain.model.LocationModel

fun Location.toDomain(): LocationModel = LocationModel(
    latitude = latitude,
    longitude = longitude,
    altitude = if (hasAltitude()) altitude else null,
    accuracy = if (hasAccuracy()) accuracy else null,
    timestamp = time,
    isMock = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        isMock
    } else {
        @Suppress("DEPRECATION")
        isFromMockProvider
    },
)
