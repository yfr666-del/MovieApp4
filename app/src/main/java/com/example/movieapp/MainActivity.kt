package com.example.movieapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// ---------- 数据模型 ----------
data class SearchResult(
    val Title: String,
    val Year: String,
    val imdbID: String,
    val Poster: String
)

data class SearchResponse(
    val Search: List<SearchResult>?,
    val Response: String,
    val Error: String?
)

// ---------- API 接口 ----------
interface ApiService {
    @GET("/")
    suspend fun searchMovies(
        @Query("apikey") apiKey: String,
        @Query("s") query: String
    ): SearchResponse
}

// ---------- ViewModel ----------
class MovieViewModel : ViewModel() {
    // ！！！请将下面的字符串替换成你自己的 OMDB API Key ！！！
    private val apiKey = "你的_API_KEY"

    private val api = Retrofit.Builder()
        .baseUrl("https://www.omdbapi.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ApiService::class.java)

    private val _results = mutableStateOf<List<SearchResult>>(emptyList())
    val results: List<SearchResult> get() = _results.value

    private val _loading = mutableStateOf(false)
    val loading: Boolean get() = _loading.value

    fun search(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _loading.value = true
            try {
                val response = api.searchMovies(apiKey, query)
                if (response.Response == "True") {
                    _results.value = response.Search ?: emptyList()
                } else {
                    _results.value = emptyList()
                }
            } catch (e: Exception) {
                _results.value = emptyList()
            } finally {
                _loading.value = false
            }
        }
    }
}

// ---------- UI ----------
// 自定义一个简单的主题，不依赖外部文件
@Composable
fun MovieAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(content = content)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MovieAppTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val viewModel: MovieViewModel = viewModel()
                    var query by remember { mutableStateOf("") }

                    Column(modifier = Modifier.padding(16.dp)) {
                        Row {
                            OutlinedTextField(
                                value = query,
