package com.example.homework2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RecipeApp()
                }
            }
        }
    }
}

enum class RecipeStatus {
    Planned, Process, Done
}

data class Recipe(
    val id: Int,
    val title: String,
    val category: String,
    val time: String,
    val difficulty: String,
    val description: String,
    val ingredients: String,
    val status: RecipeStatus = RecipeStatus.Planned
)

val sampleRecipes = listOf(
    Recipe(1, "Pasta", "Italian", "30 min", "Easy", "Tasty pasta", "Pasta, cheese"),
    Recipe(2, "Burger", "Fast food", "20 min", "Easy", "Juicy burger", "Meat, bun"),
    Recipe(3, "Sushi", "Japanese", "50 min", "Hard", "Fresh sushi", "Rice, fish")
)

data class RecipeUiState(
    val searchQuery: String = "",
    val filterStatus: RecipeStatus? = null,
    val recipes: List<Recipe> = sampleRecipes
)

class RecipeViewModel : ViewModel() {

    var uiState by mutableStateOf(RecipeUiState())
        private set

    private var allRecipes by mutableStateOf(sampleRecipes)

    fun onSearchChange(newValue: String) {
        uiState = uiState.copy(
            searchQuery = newValue,
            recipes = filterRecipes(newValue, uiState.filterStatus)
        )
    }

    fun onFilterChange(status: RecipeStatus?) {
        uiState = uiState.copy(
            filterStatus = status,
            recipes = filterRecipes(uiState.searchQuery, status)
        )
    }

    fun changeStatus(id: Int) {
        val updated = allRecipes.map {
            if (it.id == id) {
                it.copy(
                    status = when (it.status) {
                        RecipeStatus.Planned -> RecipeStatus.Process
                        RecipeStatus.Process -> RecipeStatus.Done
                        RecipeStatus.Done -> RecipeStatus.Planned
                    }
                )
            } else it
        }

        allRecipes = updated

        uiState = uiState.copy(
            recipes = filterRecipes(uiState.searchQuery, uiState.filterStatus, updated)
        )
    }

    private fun filterRecipes(
        query: String,
        status: RecipeStatus?,
        source: List<Recipe> = allRecipes
    ): List<Recipe> {
        return source
            .filter {
                query.isBlank() || it.title.contains(query, true)
            }
            .filter {
                status == null || it.status == status
            }
    }

    fun getRecipe(id: Int): Recipe? {
        return allRecipes.find { it.id == id }
    }

    val total get() = allRecipes.size
    val want get() = allRecipes.count { it.status == RecipeStatus.Planned }
    val cooking get() = allRecipes.count { it.status == RecipeStatus.Process }
    val cooked get() = allRecipes.count { it.status == RecipeStatus.Done }
}

object Routes {
    const val LIST = "list"
    const val DETAILS = "details"
}

@Composable
fun RecipeApp() {
    val vm: RecipeViewModel = viewModel()
    val navController = rememberNavController()

    NavHost(navController, startDestination = Routes.LIST) {

        composable(Routes.LIST) {
            RecipeListScreen(vm) {
                navController.navigate("${Routes.DETAILS}/$it")
            }
        }

        composable(
            "${Routes.DETAILS}/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) {
            val id = it.arguments?.getInt("id") ?: 0
            RecipeDetailsScreen(vm, id) {
                navController.popBackStack()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeListScreen(vm: RecipeViewModel, onClick: (Int) -> Unit) {

    val state = vm.uiState

    Scaffold(
        topBar = { TopAppBar(title = { Text("Recipe Book") }) }
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
        ) {

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = vm::onSearchChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Search") }
            )

            Spacer(modifier = Modifier.height(8.dp))

            FilterRow(vm)

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                "Total: ${vm.total}  Want: ${vm.want}  Cooking: ${vm.cooking}  Cooked: ${vm.cooked}"
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (state.recipes.isEmpty()) {
                Text("Nothing found")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.recipes) {
                        RecipeCard(it,
                            onStatus = { vm.changeStatus(it.id) },
                            onClick = { onClick(it.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FilterRow(vm: RecipeViewModel) {

    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {

        Button(onClick = { vm.onFilterChange(null) }) {
            Text("All")
        }

        RecipeStatus.entries.forEach { status ->
            Button(onClick = { vm.onFilterChange(status) }) {
                Text(
                    when (status) {
                        RecipeStatus.Planned -> "Want"
                        RecipeStatus.Process -> "Cooking"
                        RecipeStatus.Done -> "Cooked"
                    }
                )
            }
        }
    }
}

@Composable
fun RecipeCard(
    recipe: Recipe,
    onStatus: () -> Unit,
    onClick: () -> Unit
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {

        Column(modifier = Modifier.weight(1f)) {
            Text(recipe.title, fontWeight = FontWeight.Bold)
            Text("${recipe.category} • ${recipe.time}")
            Text("Status: ${recipe.status}")
        }

        Button(onClick = onStatus) {
            Text("Next")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetailsScreen(
    vm: RecipeViewModel,
    id: Int,
    onBack: () -> Unit
) {

    val recipe = vm.getRecipe(id)

    Scaffold(
        topBar = { TopAppBar(title = { Text("Details") }) }
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
        ) {

            Spacer(modifier = Modifier.height(16.dp))

            Button(onClick = onBack) {
                Text("Back")
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (recipe == null) {
                Text("Not found")
            } else {

                Text(recipe.title, fontWeight = FontWeight.Bold)

                Spacer(modifier = Modifier.height(8.dp))

                Text("Category: ${recipe.category}")
                Text("Time: ${recipe.time}")
                Text("Difficulty: ${recipe.difficulty}")
                Text("Status: ${recipe.status}")

                Spacer(modifier = Modifier.height(8.dp))

                Text("Ingredients: ${recipe.ingredients}")

                Spacer(modifier = Modifier.height(8.dp))

                Text(recipe.description)

                Spacer(modifier = Modifier.height(16.dp))

                Button(onClick = { vm.changeStatus(recipe.id) }) {
                    Text("Change status")
                }
            }
        }
    }
}