package com.example.jetpacknavigatepeopleroomcrudmediastarter

import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.io.File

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
fun PeopleNavHost(dao: PersonDao) {
    val navController: NavHostController = rememberNavController()
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (dao.count() == 0) {
            dao.insertAll(seedPeople)
        }
    }

    // Every time the database table changes, Room emits a new list and Compose recomposes.
    val people by dao.getAll().collectAsState(initial = emptyList())

    NavHost(navController = navController, startDestination = PeopleList) {
        composable<PeopleList> {
            PeopleListScreen(
                people = people,
                onPersonClick = { person ->
                    navController.navigate(PersonDetails(personId = person.id))
                },
                onAddPerson = { name, age ->
                    scope.launch { dao.insert(Person(name = name, age = age)) }
                },
                onDeletePerson = { person ->
                    scope.launch {
                        // DB-first, file-second cleanup
                        dao.delete(person)
                        person.photoPath?.let { File(it).delete() }
                        person.audioPath?.let { File(it).delete() }
                    }
                }
            )
        }
        composable<PersonDetails> { backStackEntry ->
            val details: PersonDetails = backStackEntry.toRoute()
            val person = people.first { it.id == details.personId }
            PersonDetailsScreen(
                person = person,
                onBackClick = { navController.popBackStack() },
                onUpdatePerson = { updatedName, updatedAge ->
                    scope.launch {
                        dao.update(person.copy(name = updatedName, age = updatedAge))
                    }
                },
                onPhotoTaken = { newPhotoPath ->
                    val oldPhotoPath = person.photoPath
                    scope.launch {
                        dao.update(person.copy(photoPath = newPhotoPath))
                        if (oldPhotoPath != null && oldPhotoPath != newPhotoPath) {
                            File(oldPhotoPath).delete()
                        }
                    }
                },
                onDeletePhoto = {
                    val oldPhotoPath = person.photoPath
                    if (oldPhotoPath != null) {
                        scope.launch {
                            dao.update(person.copy(photoPath = null))
                            File(oldPhotoPath).delete()
                        }
                    }
                },
                onAudioRecorded = { newAudioPath ->
                    val oldAudioPath = person.audioPath
                    scope.launch {
                        dao.update(person.copy(audioPath = newAudioPath))
                        if (oldAudioPath != null && oldAudioPath != newAudioPath) {
                            File(oldAudioPath).delete()
                        }
                    }
                },
                onDeleteAudio = {
                    val oldAudioPath = person.audioPath
                    if (oldAudioPath != null) {
                        scope.launch {
                            dao.update(person.copy(audioPath = null))
                            File(oldAudioPath).delete()
                        }
                    }
                }
            )
        }
    }
}

@Composable
fun PeopleListScreen(
    people: List<Person>,
    onPersonClick: (Person) -> Unit,
    onAddPerson: (name: String, age: Int) -> Unit,
    onDeletePerson: (Person) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        AddPersonForm(onAddPerson = onAddPerson)
        HorizontalDivider()
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(items = people, key = { person -> person.id }) { person ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPersonClick(person) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${person.name} (${person.age})",
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onDeletePerson(person) }) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete ${person.name}"
                        )
                    }
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun AddPersonForm(onAddPerson: (name: String, age: Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = ageText,
                onValueChange = { ageText = it.filter(Char::isDigit) },
                label = { Text("Age") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            )
        }
        Button(
            onClick = {
                val age = ageText.toIntOrNull()
                if (name.isNotBlank() && age != null) {
                    onAddPerson(name.trim(), age)
                    name = ""
                    ageText = ""
                }
            },
            enabled = name.isNotBlank() && ageText.toIntOrNull() != null,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text("Add")
        }
    }
}

@Composable
fun PersonDetailsScreen(
    person: Person,
    onBackClick: () -> Unit,
    onUpdatePerson: (name: String, age: Int) -> Unit,
    onPhotoTaken: (photoPath: String) -> Unit,
    onDeletePhoto: () -> Unit,
    onAudioRecorded: (audioPath: String) -> Unit,
    onDeleteAudio: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PersonPhoto(
            person = person,
            onPhotoTaken = onPhotoTaken,
            onDeletePhoto = onDeletePhoto
        )
        PersonAudio(
            person = person,
            onAudioRecorded = onAudioRecorded,
            onDeleteAudio = onDeleteAudio
        )
        Text(
            text = "Name: ${person.name}",
            fontSize = 24.sp,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = "Age: ${person.age}",
            fontSize = 24.sp,
            modifier = Modifier.padding(top = 8.dp)
        )
        EditPersonForm(person = person, onUpdatePerson = onUpdatePerson)
        Button(onClick = onBackClick, modifier = Modifier.padding(top = 24.dp)) {
            Text("Back")
        }
    }
}

@Composable
fun PersonPhoto(
    person: Person,
    onPhotoTaken: (photoPath: String) -> Unit,
    onDeletePhoto: () -> Unit
) {
    val context = LocalContext.current

    var pendingPhotoFile by remember(person.id) { mutableStateOf<File?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingPhotoFile
        if (success && file != null) {
            onPhotoTaken(file.absolutePath)
        } else {
            // User canceled the camera: remove the empty pre-created file
            file?.delete()
        }
        pendingPhotoFile = null
    }

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val destFile = newPhotoFile(context, person.id)
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            onPhotoTaken(destFile.absolutePath)
        }
    }

    fun launchCamera() {
        val file = newPhotoFile(context, person.id)
        pendingPhotoFile = file
        takePictureLauncher.launch(uriForPhotoFile(context, file))
    }

    val requestCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) launchCamera() }

    val photoPath = person.photoPath
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .clickable {
                    val alreadyGranted = ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED

                    if (alreadyGranted) launchCamera() else {
                        requestCameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // WITH remember(photoPath): caches the decoded Bitmap in memory and ONLY re-runs
            // BitmapFactory.decodeFile(it) when photoPath actually changes.
            // WITHOUT remember(photoPath): still works, but re-reads and decodes the JPEG from disk
            // on EVERY recomposition in PersonPhoto (even when photoPath didn't change), causing UI lag.
            val bitmap = remember(photoPath) {
                photoPath?.let { BitmapFactory.decodeFile(it) }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Photo of ${person.name}",
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = "No photo of ${person.name} yet — tap to take one",
                    modifier = Modifier.fillMaxSize(),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Filled.CameraAlt,
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(28.dp)
                    .clip(CircleShape),
                tint = MaterialTheme.colorScheme.primary
            )
        }

        Row(
            modifier = Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    pickPhotoLauncher.launch(
                        PickVisualMediaRequest(PickVisualMedia.ImageOnly)
                    )
                }
            ) {
                Text("Choose from Album")
            }

            if (person.photoPath != null) {
                Button(onClick = onDeletePhoto) {
                    Text("Remove Photo")
                }
            }
        }
    }
}

@Composable
fun PersonAudio(
    person: Person,
    onAudioRecorded: (audioPath: String) -> Unit,
    onDeleteAudio: () -> Unit
) {
    val context = LocalContext.current

    var isRecording by remember(person.id) { mutableStateOf(false) }
    var isPlaying by remember(person.id) { mutableStateOf(false) }
    var recorder by remember(person.id) { mutableStateOf<MediaRecorder?>(null) }
    var player by remember(person.id) { mutableStateOf<MediaPlayer?>(null) }
    var pendingAudioFile by remember(person.id) { mutableStateOf<File?>(null) }

    // Always release native microphone/player locks if the user leaves the screen
    DisposableEffect(person.id) {
        onDispose {
            try {
                recorder?.stop()
            } catch (_: Exception) { }
            recorder?.release()
            if (isRecording) {
                pendingAudioFile?.delete()
            }
            player?.release()
        }
    }

    fun startRecording() {
        player?.release()
        player = null
        isPlaying = false

        val file = newAudioFile(context, person.id)
        pendingAudioFile = file

        val newRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = newRecorder
        isRecording = true
    }

    fun stopRecording() {
        try {
            recorder?.stop()
        } catch (_: RuntimeException) {
            pendingAudioFile?.delete()
            pendingAudioFile = null
        } finally {
            recorder?.release()
            recorder = null
            isRecording = false
        }
        pendingAudioFile?.let { file ->
            if (file.exists() && file.length() > 0L) {
                onAudioRecorded(file.absolutePath)
            } else {
                file.delete()
            }
        }
        pendingAudioFile = null
    }

    fun togglePlayback() {
        val path = person.audioPath ?: return
        if (isPlaying) {
            player?.stop()
            player?.release()
            player = null
            isPlaying = false
        } else {
            val newPlayer = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                setOnCompletionListener {
                    it.release()
                    player = null
                    isPlaying = false
                }
                start()
            }
            player = newPlayer
            isPlaying = true
        }
    }

    val requestMicPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording()
    }

    Row(
        modifier = Modifier.padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = {
                if (isRecording) {
                    stopRecording()
                } else {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) startRecording()
                    else requestMicPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                }
            }
        ) {
            Text(if (isRecording) "Stop Recording" else "Record Voice")
        }

        if (person.audioPath != null && !isRecording) {
            Button(onClick = { togglePlayback() }) {
                Text(if (isPlaying) "Stop" else "Play")
            }
            Button(
                onClick = {
                    player?.release()
                    player = null
                    isPlaying = false
                    onDeleteAudio()
                }
            ) {
                Text("Delete Audio")
            }
        }
    }
}

@Composable
fun EditPersonForm(person: Person, onUpdatePerson: (name: String, age: Int) -> Unit) {
    var name by remember(person.id) { mutableStateOf(person.name) }
    var ageText by remember(person.id) { mutableStateOf(person.age.toString()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = ageText,
                onValueChange = { ageText = it.filter(Char::isDigit) },
                label = { Text("Age") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp)
            )
        }
        Button(
            onClick = {
                val age = ageText.toIntOrNull()
                if (name.isNotBlank() && age != null) {
                    onUpdatePerson(name.trim(), age)
                }
            },
            enabled = name.isNotBlank() && ageText.toIntOrNull() != null,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Text("Save")
        }
    }
}