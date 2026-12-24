package org.syncloud.mood.catalogue.sound

class Reverb(sampleRate: Int, private val room: Double, private val damping: Double) {

    private val scale = sampleRate / 44_100.0
    private val combs = COMBS.map { FloatArray((it * scale).toInt().coerceAtLeast(1)) }
    private val combIndex = IntArray(combs.size)
    private val combStore = DoubleArray(combs.size)
    private val allPasses = ALL_PASSES.map { FloatArray((it * scale).toInt().coerceAtLeast(1)) }
    private val allPassIndex = IntArray(allPasses.size)

    fun process(signal: FloatArray): FloatArray {
        val out = FloatArray(signal.size)
        for (n in signal.indices) {
            val input = signal[n] * INPUT_GAIN
            var sum = 0.0
            for (c in combs.indices) {
                val line = combs[c]
                val i = combIndex[c]
                val delayed = line[i].toDouble()
                combStore[c] = delayed * (1 - damping) + combStore[c] * damping
                line[i] = (input + combStore[c] * room).toFloat()
                combIndex[c] = if (i + 1 == line.size) 0 else i + 1
                sum += delayed
            }
            var y = sum
            for (a in allPasses.indices) {
                val line = allPasses[a]
                val i = allPassIndex[a]
                val delayed = line[i].toDouble()
                line[i] = (y + delayed * ALL_PASS_FEEDBACK).toFloat()
                allPassIndex[a] = if (i + 1 == line.size) 0 else i + 1
                y = delayed - y
            }
            out[n] = y.toFloat()
        }
        return out
    }

    private companion object {
        val COMBS = intArrayOf(1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617)
        val ALL_PASSES = intArrayOf(556, 441, 341, 225)
        const val INPUT_GAIN = 0.015
        const val ALL_PASS_FEEDBACK = 0.5
    }
}
