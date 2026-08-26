package com.caduco.music.dlna

import android.content.Context
import android.net.wifi.WifiManager
import com.caduco.music.data.model.DlnaDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.URL
import java.util.concurrent.TimeUnit

class SsdpDiscovery(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build()

    private var multicastLock: WifiManager.MulticastLock? = null

    suspend fun discoverDevices(): List<DlnaDevice> = withContext(Dispatchers.IO) {
        val devices = mutableMapOf<String, DlnaDevice>()
        acquireMulticastLock()

        try {
            val ssdpQuery = "M-SEARCH * HTTP/1.1\r\n" +
                    "HOST: 239.255.255.250:1900\r\n" +
                    "MAN: \"ssdp:discover\"\r\n" +
                    "MX: 2\r\n" +
                    "ST: urn:schemas-upnp-org:service:AVTransport:1\r\n\r\n"

            val socket = DatagramSocket()
            socket.soTimeout = 2500

            val group = InetAddress.getByName("239.255.255.250")
            val sendPacket = DatagramPacket(ssdpQuery.toByteArray(), ssdpQuery.length, group, 1900)
            socket.send(sendPacket)

            // Also search for MediaRenderer
            val rendererQuery = ssdpQuery.replace("service:AVTransport:1", "device:MediaRenderer:1")
            val renderPacket = DatagramPacket(rendererQuery.toByteArray(), rendererQuery.length, group, 1900)
            socket.send(renderPacket)

            val buffer = ByteArray(2048)
            val startTime = System.currentTimeMillis()

            while (System.currentTimeMillis() - startTime < 2500) {
                try {
                    val receivePacket = DatagramPacket(buffer, buffer.size)
                    socket.receive(receivePacket)
                    val response = String(receivePacket.data, 0, receivePacket.length)
                    val location = extractHeader(response, "LOCATION")
                    if (location != null && !devices.containsKey(location)) {
                        val device = parseDeviceXml(location)
                        if (device != null) {
                            devices[location] = device
                        }
                    }
                } catch (_: Exception) {
                    break
                }
            }
            socket.close()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            releaseMulticastLock()
        }

        devices.values.toList()
    }

    private fun extractHeader(response: String, header: String): String? {
        for (line in response.lines()) {
            if (line.startsWith(header, ignoreCase = true)) {
                val idx = line.indexOf(':')
                if (idx != -1) {
                    return line.substring(idx + 1).trim()
                }
            }
        }
        return null
    }

    private fun parseDeviceXml(locationUrl: String): DlnaDevice? {
        try {
            val request = Request.Builder().url(locationUrl).build()
            val xml = client.newCall(request).execute().use { it.body?.string() } ?: return null

            val friendlyName = xml.substringAfter("<friendlyName>").substringBefore("</friendlyName>")
            val udn = xml.substringAfter("<UDN>").substringBefore("</UDN>")
            
            // Find AVTransport control URL
            if (xml.contains("urn:schemas-upnp-org:service:AVTransport:1")) {
                val serviceBlock = xml.substringAfter("urn:schemas-upnp-org:service:AVTransport:1").substringBefore("</service>")
                var controlUrl = serviceBlock.substringAfter("<controlURL>").substringBefore("</controlURL>").trim()
                
                // Format relative URL to absolute
                val base = URL(locationUrl)
                if (!controlUrl.startsWith("http")) {
                    controlUrl = if (controlUrl.startsWith("/")) {
                        "${base.protocol}://${base.host}:${base.port}$controlUrl"
                    } else {
                        "${base.protocol}://${base.host}:${base.port}/$controlUrl"
                    }
                }

                return DlnaDevice(
                    udn = udn.ifEmpty { locationUrl },
                    friendlyName = friendlyName.ifEmpty { "Dispositivo DLNA" },
                    controlUrl = controlUrl,
                    location = locationUrl
                )
            }
        } catch (_: Exception) {}
        return null
    }

    private fun acquireMulticastLock() {
        try {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            multicastLock = wifi?.createMulticastLock("caduco_ssdp_lock")
            multicastLock?.setReferenceCounted(true)
            multicastLock?.acquire()
        } catch (_: Exception) {}
    }

    private fun releaseMulticastLock() {
        try {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        } catch (_: Exception) {}
    }
}
