package com.caduco.music.data.model

data class DlnaDevice(
    val udn: String,
    val friendlyName: String,
    val controlUrl: String,
    val location: String,
    val serviceType: String = "urn:schemas-upnp-org:service:AVTransport:1"
)
