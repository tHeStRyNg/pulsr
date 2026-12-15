@file:Suppress("DEPRECATION")
package org.pulsr

import android.annotation.SuppressLint
import android.bluetooth.*
import android.os.Build
import java.util.UUID

internal val responseId: UUID = UUID.fromString("fd4b0003-cce1-4033-93ce-002d5875f58a")
private val requestId = UUID.fromString("fd4b0002-cce1-4033-93ce-002d5875f58a")
private val cccd = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

// No scan, pairing, bond management, history stream or mutable opcode input.
@SuppressLint("MissingPermission")
internal class ProbeTransport private constructor(
    private val link: BluetoothGatt,
    val request: BluetoothGattCharacteristic,
    val response: BluetoothGattCharacteristic,
    val descriptor: BluetoothGattDescriptor,
    private val onSubscriptionRequest: (Boolean, Boolean) -> Unit
) : RangePort {
    companion object {
        fun from(link: BluetoothGatt, service: BluetoothGattService?,
                 onSubscriptionRequest: (Boolean, Boolean) -> Unit = { _, _ -> }): ProbeTransport? {
            val tx = service?.getCharacteristic(requestId) ?: return null
            val rx = service.getCharacteristic(responseId) ?: return null
            val config = rx.getDescriptor(cccd) ?: return null
            if (tx.properties and BluetoothGattCharacteristic.PROPERTY_WRITE == 0 ||
                rx.properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY == 0) return null
            return ProbeTransport(link,tx,rx,config,onSubscriptionRequest)
        }
    }

    override fun notifications(enable: Boolean): Boolean {
        val queued = runCatching {
            if (enable && !link.setCharacteristicNotification(response,true)) false
            else {
                val value = if (enable) BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                    else BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
                if (Build.VERSION.SDK_INT >= 33)
                    link.writeDescriptor(descriptor,value) == BluetoothStatusCodes.SUCCESS
                else {
                    descriptor.value = value
                    link.writeDescriptor(descriptor)
                }
            }
        }.getOrDefault(false)
        onSubscriptionRequest(enable,queued)
        return queued
    }

    override fun send(query: Query) = runCatching {
        val mode = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
        if (Build.VERSION.SDK_INT >= 33)
            link.writeCharacteristic(request,query.packet(),mode) == BluetoothStatusCodes.SUCCESS
        else {
            request.writeType = mode
            request.value = query.packet()
            link.writeCharacteristic(request)
        }
    }.getOrDefault(false)

    override fun detach() {
        runCatching { link.setCharacteristicNotification(response,false) }
    }
}
