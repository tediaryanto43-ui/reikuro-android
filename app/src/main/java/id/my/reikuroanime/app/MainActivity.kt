package id.my.reikuroanime.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

sealed interface ListState {
    data object Loading : ListState
    data class Success(val data: AnimeListResponse) : ListState
    data class Failure(val message: String) : ListState
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    HomeScreen()
                }
            }
        }
    }
}

@Composable
fun HomeScreen() {
    var state by remember { mutableStateOf<ListState>(ListState.Loading) }

    LaunchedEffect(Unit) {
        state = try {
            ListState.Success(AnimeApi.getAnimeList())
        } catch (e: Exception) {
            ListState.Failure(e.message ?: e.javaClass.simpleName)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "Reikuro Anime", style = MaterialTheme.typography.headlineSmall)
        when (val s = state) {
            is ListState.Loading -> Text(text = "Memuat...")
            is ListState.Failure -> Text(text = "Gagal: " + s.message)
            is ListState.Success -> {
                Text(text = "Terhubung. Total: " + s.data.total + " anime")
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(s.data.items) { anime ->
                        Text(text = anime.title + " (" + anime.status + ")")
                    }
                }
            }
        }
    }
}
