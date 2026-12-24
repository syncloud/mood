package org.syncloud.mood.engine.golden.world

import kotlinx.serialization.Serializable

@Serializable
data class SchemaRow(val type: String = "", val name: String = "", val tblName: String = "", val sql: String = "")
