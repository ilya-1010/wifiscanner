package com.example.wifiscanner

data class Device(
    val ip: String,
    val mac: String,
    val reachable: Boolean,
    var hostname: String,
    var vendor: String = "",
    var kind: String = "",
    var model: String = ""
)
