package com.personal.peritafield.core.database

import androidx.room.TypeConverter
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.features.cases.domain.entities.CaseStatus

class Converters {
    @TypeConverter fun syncStateToString(value: SyncState): String = value.name
    @TypeConverter fun stringToSyncState(value: String): SyncState = SyncState.valueOf(value)
    @TypeConverter fun caseStatusToString(value: CaseStatus): String = value.name
    @TypeConverter fun stringToCaseStatus(value: String): CaseStatus = CaseStatus.parse(value)
}
