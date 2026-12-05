package com.personal.peritafield.core.storage

import java.io.File
import java.security.MessageDigest
import javax.inject.Inject

/** SHA-256 de un archivo, para que la API verifique que la evidencia llegó íntegra. */
class FileHasher @Inject constructor() {
    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
