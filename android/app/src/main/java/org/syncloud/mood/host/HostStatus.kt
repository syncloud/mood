package org.syncloud.mood.host

data class HostStatus(val stage: HostStage, val error: String = "")
