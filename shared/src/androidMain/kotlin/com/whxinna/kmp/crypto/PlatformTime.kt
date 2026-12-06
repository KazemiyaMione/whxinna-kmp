package com.whxinna.kmp.crypto

actual fun currentEpochSeconds(): Long = System.currentTimeMillis() / 1000L
