package com.karasuma.hoamen.protocol

import kotlinx.serialization.json.Json

val ProtocolJson: Json = Json {
    prettyPrint = false
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
    useArrayPolymorphism = false
    classDiscriminator = "type"
}