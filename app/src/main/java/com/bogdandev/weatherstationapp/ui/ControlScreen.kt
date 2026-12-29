package com.bogdandev.weatherstationapp.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.bogdandev.weatherstationapp.R
import com.bogdandev.weatherstationapp.app.WeatherStationViewModel

@Composable
fun ControlScreen(
    modifier: Modifier = Modifier,
    model: WeatherStationViewModel = hiltViewModel(),
    navController: NavController = rememberNavController(),
) {
    val isActuatorOn = model.isActuatorOn.collectAsStateWithLifecycle()
    Surface(modifier.fillMaxSize()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp, top = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            WeatherPredictionCard(
                model = model,
                modifier = Modifier.padding(12.dp)
            )
            ActuatorControls(modifier = modifier, checked = isActuatorOn.value, onCheckedChange = {
                it
                model.toggleActuator(it, model.savedProvider.value.url)
            })

            DisplayBar(modifier = modifier) {
                GoBack(modifier = modifier, navController = navController)
            }

        }
    }

}

@Preview
@Composable
fun ActuatorControls(
    modifier: Modifier = Modifier,
    checked: Boolean = false,
    onCheckedChange: (Boolean) -> Unit = {}
) {
    val icon = if (checked) {
        R.mipmap.led_on_foreground
    } else {
        R.mipmap.led_off_foreground
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(150.dp))
        Image(
            painter = painterResource(
                icon
            ),
            contentDescription = null
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}