package com.example.lifeos.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.lifeos.domain.health.HealthConnectGateway
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class HealthConnectClientGateway @Inject constructor(
    @ApplicationContext private val context: Context,
) : HealthConnectGateway {

    private val stepsPermission = HealthPermission.getReadPermission(StepsRecord::class)

    override fun isAvailable(): Boolean {
        return HealthConnectClient.getSdkStatus(context) ==
            HealthConnectClient.SDK_AVAILABLE
    }

    override suspend fun hasReadPermission(): Boolean = withContext(Dispatchers.IO) {
        if (!isAvailable()) return@withContext false
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        stepsPermission in granted
    }

    override suspend fun readSteps(date: LocalDate): Long? = withContext(Dispatchers.IO) {
        if (!isAvailable() || !hasReadPermission()) return@withContext null
        val client = HealthConnectClient.getOrCreate(context)
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant()
        val response = client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(start, end),
            ),
        )
        response[StepsRecord.COUNT_TOTAL]
    }
}
