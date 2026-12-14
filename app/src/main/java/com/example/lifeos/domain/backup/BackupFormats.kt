package com.example.lifeos.domain.backup

/**
 * JSON yedek sözleşmesi ve SAF belge sabitleri (Android framework bağımlılığı yok).
 *
 * Düz yedek: kök `version` = [VERSION].
 * Şifreli zarf (G0): [ENCRYPTED_FORMAT] + [ENCRYPTED_FORMAT_VERSION]; iç gövde yine [VERSION].
 */
object BackupFormats {
    /** v22: tasks.loggedMinutes (X2); v21 tags korunur */
    const val VERSION = 22

    const val MIME_TYPE = "application/json"
    const val DEFAULT_FILE_NAME = "yasam-isletim-sistemi-backup.json"
    const val ENCRYPTED_FILE_NAME = "yasam-isletim-sistemi-backup.enc.json"
    /**
     * S6 tarihli kopya adları [VersionedBackupRules] ile üretilir
     * (`yasam-backup-yyyyMMdd-HHmmss.enc.json`).
     */
    /** G1b: kullanıcı deposundaki sync anlık görüntü dosyası */
    const val SYNC_FILE_NAME = "yasam-isletim-sistemi-sync.enc.json"

    const val ICS_MIME_TYPE = "text/calendar"
    const val ICS_FILE_NAME = "yasam-isletim-sistemi.ics"

    const val ENCRYPTED_FORMAT = "yasam-encrypted-backup"
    const val ENCRYPTED_FORMAT_VERSION = 1

    const val JSON_KEY_FORMAT = "format"
    const val JSON_KEY_FORMAT_VERSION = "formatVersion"
    const val JSON_KEY_KDF = "kdf"
    const val JSON_KEY_ITERATIONS = "iterations"
    const val JSON_KEY_SALT = "salt"
    const val JSON_KEY_IV = "iv"
    const val JSON_KEY_CIPHERTEXT = "ciphertext"

    const val MIN_PASSPHRASE_LENGTH = 8
}
