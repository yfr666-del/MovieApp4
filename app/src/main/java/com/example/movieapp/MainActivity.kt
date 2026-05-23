package com.example.movieapp

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// ========== 数据模型（与原 Compose 版完全相同）==========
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

// ========== API 接口（与原 Compose 版完全相同）==========
interface ApiService {
    @GET("/")
    suspend fun searchMovies(
        @Query("apikey") apiKey: String,
        @Query("s") query: String
    ): SearchResponse
}

// ========== ViewModel（改用 LiveData 替代 mutableStateOf）==========
class MovieViewModel : ViewModel() {
    // 请将下面的字符串替换成你自己的 OMDB API Key
    private val apiKey = "你的_API_KEY"

    private val api = Retrofit.Builder()
        .baseUrl("https://www.omdbapi.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ApiService::class.java)

    // 用 MutableLiveData 替代 mutableStateOf
    private val _results = MutableLiveData<List<SearchResult>>()
    val results: LiveData<List<SearchResult>> = _results

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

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

// ========== MainActivity（XML View 方式）==========
class MainActivity : ComponentActivity() {

    private lateinit var viewModel: MovieViewModel
    private lateinit var etQuery: EditText
    private lateinit var btnSearch: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var tvEmpty: TextView
    private lateinit var rvResults: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 获取 ViewModel
        viewModel = ViewModelProvider(this)[MovieViewModel::class.java]

        // findViewById 绑定视图
        etQuery = findViewById(R.id.et_query)
        btnSearch = findViewById(R.id.btn_search)
        progressBar = findViewById(R.id.progress_bar)
        tvEmpty = findViewById(R.id.tv_empty)
        rvResults = findViewById(R.id.rv_results)

        // 配置 RecyclerView
        rvResults.layoutManager = LinearLayoutManager(this)

        // 观察 ViewModel 的 LiveData
        viewModel.loading.observe(this) { isLoading ->
            progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }

        viewModel.results.observe(this) { movies ->
            if (movies.isEmpty()) {
                rvResults.visibility = View.GONE
                tvEmpty.visibility = View.VISIBLE
                tvEmpty.text = "没有找到相关电影"
            } else {
                tvEmpty.visibility = View.GONE
                rvResults.visibility = View.VISIBLE
                rvResults.adapter = MovieAdapter(movies) { movie ->
                    Toast.makeText(this, movie.Title, Toast.LENGTH_SHORT).show()
                }
            }
        }

        // 搜索按钮点击
        btnSearch.setOnClickListener {
            val query = etQuery.text.toString().trim()
            if (query.isNotEmpty()) {
                viewModel.search(query)
            }
        }
    }
}