package androidx.room

// Annotation stand-ins so the app's Room entities (data/db/Entities.kt) compile on a plain JVM.
annotation class Entity(val tableName: String = "", val indices: Array<Index> = [], val primaryKeys: Array<String> = [])
annotation class Index(vararg val value: String, val unique: Boolean = false)
annotation class PrimaryKey(val autoGenerate: Boolean = false)
