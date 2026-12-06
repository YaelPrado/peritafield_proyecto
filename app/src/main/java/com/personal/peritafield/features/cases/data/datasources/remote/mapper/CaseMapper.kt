package com.personal.peritafield.features.cases.data.datasources.remote.mapper

import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.core.database.CaseEntity
import com.personal.peritafield.core.common.Iso
import com.personal.peritafield.features.cases.data.datasources.remote.models.CaseDetailDto
import com.personal.peritafield.features.cases.data.datasources.remote.models.CaseDto
import com.personal.peritafield.features.cases.data.datasources.remote.models.CreateCaseRequest
import com.personal.peritafield.features.cases.domain.entities.CaseStatus

private fun String.toStatus(): CaseStatus = CaseStatus.parse(this)

fun CaseEntity.toRequest(sendFolio: Boolean = true) = CreateCaseRequest(
    id = id,
    folio = folio.takeIf { sendFolio },
    title = title,
    description = description,
    openedAt = Iso.format(openedAt),
    latitude = latitude,
    longitude = longitude,
    accuracy = accuracy?.toDouble(),
)

fun CaseDto.toEntity(ownerId: String, now: Long) = CaseEntity(
    id = id, ownerId = ownerId, folio = folio, title = title, description = description,
    status = status.toStatus(), openedAt = Iso.parse(openedAt), closedAt = closedAt?.let(Iso::parse),
    latitude = latitude, longitude = longitude, accuracy = accuracy?.toFloat(),
    syncState = SyncState.SYNCED, syncError = null, createdAt = now,
)

fun CaseDetailDto.toEntity(ownerId: String, now: Long) = CaseEntity(
    id = id, ownerId = ownerId, folio = folio, title = title, description = description,
    status = status.toStatus(), openedAt = Iso.parse(openedAt), closedAt = closedAt?.let(Iso::parse),
    latitude = latitude, longitude = longitude, accuracy = accuracy?.toFloat(),
    syncState = SyncState.SYNCED, syncError = null, createdAt = now,
)
