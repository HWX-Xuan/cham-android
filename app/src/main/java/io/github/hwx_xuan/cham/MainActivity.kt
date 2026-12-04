package io.github.hwx_xuan.cham

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.hwx_xuan.cham.data.CountryDataset
import kotlinx.serialization.json.Json

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val json = Json { ignoreUnknownKeys = true }
        val dataset = runCatching {
            val text = assets.open("data/countries.json").bufferedReader().use { it.readText() }
            json.decodeFromString<CountryDataset>(text)
        }.getOrNull()
        setContent {
            MaterialTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(stringResource(R.string.home_title), style = MaterialTheme.typography.headlineMedium)
                        Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            stringResource(
                                R.string.home_data_summary,
                                dataset?.countries?.size ?: 0,
                                dataset?.countries?.sumOf { it.languages.size } ?: 0,
                            ),
                            modifier = Modifier.padding(top = 24.dp),
                        )
                        Text(
                            stringResource(R.string.home_scaffold_note),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }
}
