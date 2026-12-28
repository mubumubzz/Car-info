package com.example.platform

import android.content.Context
import android.content.Intent
import android.net.Uri

object NavigationIntents {
    fun launchNavigation(context: Context, destinationQuery: String): Boolean {
        val trimmed = destinationQuery.trim()
        if (trimmed.isEmpty()) return false
        val encoded = Uri.encode(trimmed)

        val turnByTurnIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("google.navigation:q=$encoded&mode=d"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        if (runCatching { context.startActivity(turnByTurnIntent) }.isSuccess) {
            return true
        }

        val geoIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("geo:0,0?q=$encoded"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return runCatching { context.startActivity(geoIntent) }.isSuccess
    }

    fun openMapsHome(context: Context, latitude: Double?, longitude: Double?): Boolean {
        val uri = if (latitude != null && longitude != null) {
            Uri.parse("geo:$latitude,$longitude?z=15")
        } else {
            Uri.parse("geo:0,0?q=gas+station")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent) }.isSuccess
    }
}
