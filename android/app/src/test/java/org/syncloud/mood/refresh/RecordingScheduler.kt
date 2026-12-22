package org.syncloud.mood.refresh

class RecordingScheduler : RefreshScheduler {

    var daily = 0
        private set
    var cancelled = 0
        private set
    var now = 0
        private set

    override fun scheduleDaily() {
        daily++
    }

    override fun cancelDaily() {
        cancelled++
    }

    override fun runNow() {
        now++
    }
}
