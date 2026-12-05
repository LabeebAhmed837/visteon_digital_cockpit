
package com.example.visteondigitalcockpit.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VehicleData(
    val speed: Int = 0,
    val battery: Int = 78,
    val fuel: Int = 64,
    val range: Int = 420
)

class CockpitViewModel : ViewModel() {

    private val _vehicleData = MutableStateFlow(VehicleData())

    val vehicleData: StateFlow<VehicleData> =
        _vehicleData.asStateFlow()

    fun updateSpeed(speed: Int) {
        _vehicleData.value =
            _vehicleData.value.copy(speed = speed)
    }

    fun updateBattery(battery: Int) {
        _vehicleData.value =
            _vehicleData.value.copy(battery = battery)
    }

    fun updateFuel(fuel: Int) {
        _vehicleData.value =
            _vehicleData.value.copy(fuel = fuel)
    }

    fun updateRange(range: Int) {
        _vehicleData.value =
            _vehicleData.value.copy(range = range)
    }
}
