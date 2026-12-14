package com.example.ae30settings.midi

object RolandSysex {

    const val DEVICE_ID_DEFAULT = 0x10
    val AE30_MODEL_ID = intArrayOf(0x00, 0x00, 0x27)
    const val COMMAND_DT1 = 0x12
    const val COMMAND_RQ1 = 0x11

    fun checksum(vararg bytes: Int): Int {
        val sum = bytes.fold(0) { acc, b -> acc + (b and 0x7F) }
        return (0x80 - (sum and 0x7F)) and 0x7F
    }

    fun dt1(deviceId: Int, address: IntArray, data: IntArray): ByteArray {
        require(address.size == 4) { "Roland address must be 4 bytes" }
        val body = IntArray(4 + 1 + data.size)
        address.forEachIndexed { i, b -> body[i] = b and 0x7F }
        data.forEachIndexed { i, b -> body[4 + i] = b and 0x7F }
        val cs = checksum(*body)
        val id = if (deviceId in 0x00..0x7F) deviceId else DEVICE_ID_DEFAULT
        return frame(id, COMMAND_DT1, body, cs)
    }

    fun rq1(deviceId: Int, address: IntArray, size: Int): ByteArray {
        require(address.size == 4) { "Roland address must be 4 bytes" }
        require(size in 0x0001..0x1F80FF) { "Invalid RQ1 size" }
        val body = intArrayOf(
            (address[0] and 0x7F),
            (address[1] and 0x7F),
            (address[2] and 0x7F),
            (address[3] and 0x7F),
            (size shr 16) and 0x7F,
            (size shr 8) and 0x7F,
            size and 0x7F
        )
        val cs = checksum(*body)
        return frame(deviceId, COMMAND_RQ1, body, cs)
    }

    private fun frame(deviceId: Int, command: Int, body: IntArray, checksum: Int): ByteArray {
        val out = ByteArray(1 + 1 + 1 + 3 + 1 + body.size + 1 + 1)
        var i = 0
        out[i++] = 0xF0.toByte()
        out[i++] = 0x41.toByte()
        out[i++] = deviceId.toByte()
        out[i++] = AE30_MODEL_ID[0].toByte()
        out[i++] = AE30_MODEL_ID[1].toByte()
        out[i++] = AE30_MODEL_ID[2].toByte()
        out[i++] = command.toByte()
        body.forEach { b -> out[i++] = b.toByte() }
        out[i++] = checksum.toByte()
        out[i] = 0xF7.toByte()
        return out
    }

    sealed interface Incoming {
        data class Dt1(val deviceId: Int, val address: IntArray, val data: IntArray) : Incoming
    }

    fun parse(message: ByteArray): Incoming? {
        if (message.size < 14 || message[0] != 0xF0.toByte() || message[message.size - 1] != 0xF7.toByte()) return null
        if (message[1] != 0x41.toByte()) return null
        if (message[3] != AE30_MODEL_ID[0].toByte() ||
            message[4] != AE30_MODEL_ID[1].toByte() ||
            message[5] != AE30_MODEL_ID[2].toByte()
        ) return null
        val deviceId = message[2].toInt() and 0x7F
        val command = message[6].toInt() and 0x7F
        if (command != COMMAND_DT1) return null
        val payload = message.size - 7 - 2
        if (payload < 5) return null
        val sum = (7 until message.size - 2).sumOf { message[it].toInt() and 0x7F }
        val expectedChecksum = (0x80 - (sum and 0x7F)) and 0x7F
        val receivedChecksum = message[message.size - 2].toInt() and 0x7F
        if (expectedChecksum != receivedChecksum) return null
        val address = IntArray(4) { message[7 + it].toInt() and 0x7F }
        val data = IntArray(payload - 4) { message[11 + it].toInt() and 0x7F }
        return Incoming.Dt1(deviceId, address, data)
    }
}
