package org.syncloud.mood.analysis

data class HeadSpec(val name: String, val file: String, val positive: String) {

    fun positiveIndex(metadata: HeadMetadata): Int {
        val index = metadata.classes.indexOf(positive)
        require(index >= 0) { "$file has no class $positive" }
        return index
    }
}
