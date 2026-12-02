package com.example.parkolohaz.data

data class ParkingItem(
    val id: Long,
    val plate: String,
    val arrivalTime: Long,
    val departureTime: Long?,
    val fee: Int?
)
