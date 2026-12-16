package android.security.keystore

// JVM stand-ins so Session.kt compiles. The contract tests use an in-memory SecretBox and never
// touch KeystoreSecretBox.
object KeyProperties {
    const val KEY_ALGORITHM_AES = "AES"
    const val PURPOSE_ENCRYPT = 1
    const val PURPOSE_DECRYPT = 2
    const val BLOCK_MODE_GCM = "GCM"
    const val ENCRYPTION_PADDING_NONE = "NoPadding"
}

class KeyGenParameterSpec private constructor() : java.security.spec.AlgorithmParameterSpec {
    class Builder(@Suppress("UNUSED_PARAMETER") alias: String, @Suppress("UNUSED_PARAMETER") purposes: Int) {
        fun setBlockModes(vararg m: String) = this
        fun setEncryptionPaddings(vararg p: String) = this
        fun setKeySize(@Suppress("UNUSED_PARAMETER") size: Int) = this
        fun build(): KeyGenParameterSpec = KeyGenParameterSpec()
    }
}
