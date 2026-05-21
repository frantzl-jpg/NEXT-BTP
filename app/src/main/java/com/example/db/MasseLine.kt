package com.example.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "masse_lines")
data class MasseLine(
    @PrimaryKey val id: String,
    val projectId: String,
    val discipline: String, // "bat", "routes", "ponts", "hydro", "aero", "elecmec"
    val subDiscipline: String, // e.g. "soussol", "fond", "struct", "terre"
    val code: String = "",
    val zone: String = "",
    val location: String = "",
    val type: String = "",
    val formulaType: String = "L×l×h", // "L×l×h", "L×l", "L", "πR²H", "forfait", "multi"
    val formulaText: String = "",
    val quantity: Double = 0.0,
    val unit: String = "m²",
    val unitPrice: Double = 0.0,
    val totalHtg: Double = 0.0,
    val note: String = "",
    val subLinesText: String = "", // serialized sublines e.g. "nb,d1,d2,d3,ded;..."
    val steelWeightKg: Double = 0.0,
    val steelDetailsText: String = "", // serialized steel rebars e.g. "diam,nb,length;..."
    val createdAt: Long = System.currentTimeMillis()
)
