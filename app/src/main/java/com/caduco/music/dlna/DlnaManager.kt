package com.caduco.music.dlna

import android.content.Context
import com.caduco.music.data.model.DlnaDevice
import com.caduco.music.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

class DlnaManager(private val context: Context) {

    private val ssdp = SsdpDiscovery(context)
    private var server: LocalMediaServer? = null
    private val client = OkHttpClient()

    var activeDevice: DlnaDevice? = null
        private set

    fun startServer() {
        if (server == null) {
            try {
                server = LocalMediaServer(8998)
                server?.start()
            } catch (_: Exception) {}
        }
    }

    fun stopServer() {
        try {
            server?.stop()
            server = null
        } catch (_: Exception) {}
    }

    suspend fun discoverRenderers(): List<DlnaDevice> {
        return ssdp.discoverDevices()
    }

    suspend fun castTrack(device: DlnaDevice, track: Track): Boolean = withContext(Dispatchers.IO) {
        startServer()
        val file = File(track.path)
        if (!file.exists()) return@withContext false

        val streamUrl = server?.getStreamUrl(file) ?: return@withContext false
        activeDevice = device

        val setUriSuccess = sendSoapAction(
            device.controlUrl,
            "SetAVTransportURI",
            """
            <u:SetAVTransportURI xmlns:u="urn:schemas-upnp-org:service:AVTransport:1">
                <InstanceID>0</InstanceID>
                <CurrentURI>$streamUrl</CurrentURI>
                <CurrentURIMetaData></CurrentURIMetaData>
            </u:SetAVTransportURI>
            """.trimIndent()
        )

        if (setUriSuccess) {
            sendSoapAction(
                device.controlUrl,
                "Play",
                """
                <u:Play xmlns:u="urn:schemas-upnp-org:service:AVTransport:1">
                    <InstanceID>0</InstanceID>
                    <Speed>1</Speed>
                </u:Play>
                """.trimIndent()
            )
        } else {
            false
        }
    }

    suspend fun stopCasting(): Boolean = withContext(Dispatchers.IO) {
        val device = activeDevice ?: return@withContext false
        val ok = sendSoapAction(
            device.controlUrl,
            "Stop",
            """
            <u:Stop xmlns:u="urn:schemas-upnp-org:service:AVTransport:1">
                <InstanceID>0</InstanceID>
            </u:Stop>
            """.trimIndent()
        )
        activeDevice = null
        ok
    }

    private fun sendSoapAction(controlUrl: String, action: String, actionBody: String): Boolean {
        return try {
            val soapEnvelope = """<?xml version="1.0" encoding="utf-8"?>
<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
    <s:Body>
        $actionBody
    </s:Body>
</s:Envelope>"""

            val mediaType = "text/xml; charset=\"utf-8\"".toMediaType()
            val body = soapEnvelope.toRequestBody(mediaType)

            val request = Request.Builder()
                .url(controlUrl)
                .addHeader("SOAPAction", "\"urn:schemas-upnp-org:service:AVTransport:1#$action\"")
                .post(body)
                .build()

            client.newCall(request).execute().use { it.isSuccessful }
        } catch (_: Exception) {
            false
        }
    }
}
