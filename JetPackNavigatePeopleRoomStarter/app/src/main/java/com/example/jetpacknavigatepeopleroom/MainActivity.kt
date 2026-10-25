package com.example.jetpacknavigatepeopleroom

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable

private val seedPeople = listOf(
    Person(name = "Ada", age = 36),
    Person(name = "Bob", age = 24),
    Person(name = "Cleo", age = 41),
    Person(name = "Dan", age = 19)
)

@Serializable
object PeopleList

@Serializable
data class PersonDetails(val personId: Int)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = PeopleDatabase.getInstance(applicationContext)
        val dao = db.personDao()

        setContent {
            PeopleNavHost(dao = dao)
        }
    }
}

@Composable
fun StarterScreen() {
    Text(
        text = "JetPackNavigatePeopleRoom starter project",
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
fun PeopleNavHost(dao: PersonDao) {
    val navController: NavHostController = rememberNavController()

    LaunchedEffect(Unit) {
        if (dao.count() == 0) {
            dao.insertAll(seedPeople)
        }
    }

    var onlyOver30 by rememberSaveable { mutableStateOf(false) }

    // Unfiltered list, used by the details screen so a filter can never break the lookup.
    val allPeople by dao.getAll().collectAsState(initial = emptyList())

    // Switching the toggle swaps which Room Flow is collected; Room re-emits on table changes.
    val visiblePeople by remember(onlyOver30) {
        if (onlyOver30) dao.getAdults(30) else dao.getAll()
    }.collectAsState(initial = emptyList())

    NavHost(navController = navController, startDestination = PeopleList) {
        composable<PeopleList> {
            PeopleListScreen(
                people = visiblePeople,
                onlyOver30 = onlyOver30,
                onToggle = { onlyOver30 = it },
                onPersonClick = { person ->
                    navController.navigate(PersonDetails(personId = person.id))
                }
            )
        }
        composable<PersonDetails> { backStackEntry ->
            val details: PersonDetails = backStackEntry.toRoute()
            allPeople.firstOrNull { it.id == details.personId }?.let { person ->
                PersonDetailsScreen(
                    person = person,
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
fun PeopleListScreen(
    people: List<Person>,
    onlyOver30: Boolean,
    onToggle: (Boolean) -> Unit,
    onPersonClick: (Person) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(if (onlyOver30) "Showing: over 30" else "Showing: everyone")
            Switch(checked = onlyOver30, onCheckedChange = onToggle)
        }
        HorizontalDivider()

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(items = people, key = { person -> person.id }) { person ->
                Text(
                    text = "${person.name} (${person.age})",
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPersonClick(person) }
                        .padding(16.dp)
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun PersonDetailsScreen(person: Person, onBackClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Name: ${person.name}", fontSize = 24.sp)
        Text(text = "Age: ${person.age}", fontSize = 24.sp, modifier = Modifier.padding(top = 8.dp))
        Button(onClick = onBackClick, modifier = Modifier.padding(top = 24.dp)) {
            Text("Back")
        }
    }
}