package com.ltenetwork.mode.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.CellInfoLte
import android.telephony.TelephonyManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat

data class LiveNetworkInfo(
    val carrier: String = "نامشخص",
    val networkType: String = "نامشخص",
    val signalDbm: Int? = null,
    val rsrp: Int? = null,
    val rsrq: Int? = null,
    val roaming: Boolean = false,
    val service: String = "نامشخص",
    val simState: String = "نامشخص",
    val simSlots: List<String> = emptyList()
)

fun readLiveNetwork(context: Context): LiveNetworkInfo {
    val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    val hasPhone = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
    val hasLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!hasPhone) return LiveNetworkInfo(service = "برای اطلاعات سیم‌کارت مجوز تلفن لازم است")
    val type = when (tm.dataNetworkType) {
        TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
        TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
        TelephonyManager.NETWORK_TYPE_HSPAP, TelephonyManager.NETWORK_TYPE_HSPA,
        TelephonyManager.NETWORK_TYPE_HSDPA, TelephonyManager.NETWORK_TYPE_HSUPA -> "3G HSPA"
        TelephonyManager.NETWORK_TYPE_UMTS -> "3G UMTS"
        TelephonyManager.NETWORK_TYPE_EDGE, TelephonyManager.NETWORK_TYPE_GPRS -> "2G"
        TelephonyManager.NETWORK_TYPE_GSM -> "2G GSM"
        else -> "سایر / بدون اتصال داده"
    }
    var dbm: Int? = null
    var rsrp: Int? = null
    var rsrq: Int? = null
    if (hasLocation) {
        try {
            val serving = tm.allCellInfo?.firstOrNull { it.isRegistered }
            if (serving != null) {
                dbm = serving.cellSignalStrength.dbm.takeIf { it < 0 && it > -200 }
                if (serving is CellInfoLte && Build.VERSION.SDK_INT >= 29) {
                    rsrp = serving.cellSignalStrength.rsrp.takeIf { it < 0 && it > -200 }
                    rsrq = serving.cellSignalStrength.rsrq.takeIf { it < 0 && it > -50 }
                }
            }
        } catch (_: SecurityException) { }
    }
    val sim = when (tm.simState) {
        TelephonyManager.SIM_STATE_READY -> "آماده"
        TelephonyManager.SIM_STATE_ABSENT -> "سیم‌کارت موجود نیست"
        TelephonyManager.SIM_STATE_PIN_REQUIRED -> "نیازمند PIN"
        TelephonyManager.SIM_STATE_PUK_REQUIRED -> "نیازمند PUK"
        else -> "نامشخص"
    }
    val service = try {
        if (tm.serviceState?.state == android.telephony.ServiceState.STATE_IN_SERVICE) "در حال سرویس‌دهی" else "خارج از سرویس"
    } catch (_: Exception) { "نامشخص" }
    val slots = try {
        SubscriptionManager.from(context).activeSubscriptionInfoList?.map { info ->
            "سیم‌کارت ${info.simSlotIndex + 1}: ${info.carrierName ?: info.displayName}"
        } ?: emptyList()
    } catch (_: Exception) { emptyList() }
    return LiveNetworkInfo(
        carrier = tm.networkOperatorName?.takeIf { it.isNotBlank() } ?: "نامشخص",
        networkType = type,
        signalDbm = dbm,
        rsrp = rsrp,
        rsrq = rsrq,
        roaming = tm.isNetworkRoaming,
        service = service,
        simState = sim,
        simSlots = slots
    )
}
