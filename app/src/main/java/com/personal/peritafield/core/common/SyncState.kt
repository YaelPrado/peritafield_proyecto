package com.personal.peritafield.core.common

/** Estado de sincronización de un registro local con el servidor. Lo comparten expedientes e indicios. */
enum class SyncState {
    /** Guardado en el teléfono; aún no se sube. */
    PENDING,

    /** El servidor ya lo tiene. */
    SYNCED,

    /** Se intentó subir y falló; se puede reintentar. */
    FAILED,
}
