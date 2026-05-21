package com.example.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class Project(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val client: String = "",
    val location: String = "Port-au-Prince, Haïti",
    val usdRate: Double = 132.0,
    val tvaPercent: Double = 10.0,
    val currencyPreference: String = "both", // "both", "htg", "usd"
    val company: String = "Next BTP",
    val engineer: String = "Ingénieur BTP",
    val createdAt: Long = System.currentTimeMillis(),

    // Project-specific SDPU prices and multipliers
    val coefK: Double = 1.35,
    val cimentPriceHtg: Double = 1350.0,
    val sablePriceHtg: Double = 3200.0,
    val gravierPriceHtg: Double = 4500.0,
    val acierPriceHtg: Double = 180.0,
    val bloc20PriceHtg: Double = 120.0,
    val bloc15PriceHtg: Double = 95.0,
    val maconRateHtg: Double = 500.0,
    val manoeuvreRateHtg: Double = 250.0
)
