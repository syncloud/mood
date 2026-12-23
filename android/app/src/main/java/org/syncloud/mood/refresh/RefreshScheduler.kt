package org.syncloud.mood.refresh

interface RefreshScheduler {
    fun scheduleDaily()
    fun cancelDaily()
    fun runNow()
}
