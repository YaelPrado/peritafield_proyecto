package com.personal.peritafield.features.cases.data.datasources.local

import com.personal.peritafield.core.common.GeoPoint
import com.personal.peritafield.core.database.CaseRow
import com.personal.peritafield.features.cases.domain.entities.Case

fun CaseRow.toDomain() = Case(
    id = case.id,
    folio = case.folio,
    title = case.title,
    description = case.description,
    status = case.status,
    openedAt = case.openedAt,
    closedAt = case.closedAt,
    location = if (case.latitude != null && case.longitude != null) GeoPoint(case.latitude, case.longitude, case.accuracy) else null,
    evidenceCount = evidenceCount,
    photoCount = photoCount,
    audioCount = audioCount,
    syncState = case.syncState,
    syncError = case.syncError,
)
