package com.example

import android.os.Bundle
import android.widget.Toast
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.db.MasseLine
import com.example.db.Project
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.MetroViewModel
import com.example.viewmodel.SdpItem
import com.example.viewmodel.SteelRowInput
import com.example.viewmodel.SubLineInput
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: MetroViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xD0E14) // Ambient luxury slate background
                ) {
                    MetroProApp(viewModel = viewModel)
                }
            }
        }
    }
}

// Global App Composable
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetroProApp(viewModel: MetroViewModel) {
    val context = LocalContext.current
    val activeScreen by viewModel.activeScreen.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val allProjects by viewModel.allProjects.collectAsStateWithLifecycle()
    val lines by viewModel.currentLines.collectAsStateWithLifecycle()

    // Dialog state for project creation
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var newProjName by remember { mutableStateOf("") }
    var newProjClient by remember { mutableStateOf("") }
    var newProjLoc by remember { mutableStateOf("") }

    // Dialog state for general metadata settings
    var showSettingsDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            val isDisciplineScreen = activeScreen != "home" && activeScreen != "devis" && activeScreen != "approv" && activeScreen != "sdpu" && activeScreen != "dashboard"
            TopAppBar(
                navigationIcon = {
                    if (isDisciplineScreen) {
                        IconButton(onClick = { viewModel.navigateTo("home") }) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Retour aux disciplines",
                                tint = Color.LightGray
                            )
                        }
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "MetroPro",
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.SansSerif,
                            color = Color(0xFF4ECDC4), // Soft ocean-green theme
                            fontSize = 20.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF4ECDC4)),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Text(
                                text = "V5",
                                color = Color.Black,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                },
                actions = {
                    // Autosave light dot indicator
                    Icon(
                        imageVector = Icons.Default.Done,
                        contentDescription = "Saved",
                        tint = Color(0xFF22C55E),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Sauvegardé (local ok)",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 0.dp, end = 12.dp, bottom = 0.dp)
                    )

                    // Project selection dropdown trigger
                    activeProject?.let { proj ->
                        Box {
                            var expanded by remember { mutableStateOf(false) }
                            Button(
                                onClick = { expanded = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1A1E28),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.padding(start = 0.dp, top = 0.dp, end = 8.dp, bottom = 0.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(Color(0xFF4ECDC4), RoundedCornerShape(50))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = proj.name,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 120.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                modifier = Modifier.background(Color(0xFF13161D))
                            ) {
                                allProjects.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text(p.name, color = Color.White, fontSize = 13.sp) },
                                        onClick = {
                                            viewModel.selectProject(p.id)
                                            expanded = false
                                        }
                                    )
                                }
                                Divider(color = Color.DarkGray)
                                DropdownMenuItem(
                                    text = { Text("+ Créer Nouveau", color = Color(0xFF4ECDC4), fontSize = 13.sp) },
                                    onClick = {
                                        expanded = false
                                        showNewProjectDialog = true
                                    }
                                )
                            }
                        }
                    }

                    // Global PDF Export emulator
                    IconButton(onClick = {
                        Toast.makeText(context, "Export PDF en cours : MetroPro_Devis_Métré.pdf généré avec succès.", Toast.LENGTH_LONG).show()
                    }) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "PDF Export", tint = Color.LightGray)
                    }

                    // Configuration parameters gear icon
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(imageVector = Icons.Default.Settings, contentDescription = "Paramètres", tint = Color.LightGray)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF13161D),
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            // Highly intuitive core Navigation Bar
            NavigationBar(
                containerColor = Color(0xFF13161D),
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = activeScreen != "devis" && activeScreen != "approv" && activeScreen != "sdpu" && activeScreen != "dashboard" && activeScreen != "settings",
                    onClick = { viewModel.navigateTo("home") },
                    icon = { Icon(imageVector = Icons.Default.Home, contentDescription = null) },
                    label = { Text("Disciplines", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = Color(0xFF4ECDC4),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = Color(0xFF4ECDC4)
                    )
                )
                NavigationBarItem(
                    selected = activeScreen == "devis",
                    onClick = { viewModel.navigateTo("devis") },
                    icon = { Icon(imageVector = Icons.Default.List, contentDescription = null) },
                    label = { Text("Devis Global", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = Color(0xFF4ECDC4),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = Color(0xFF4ECDC4)
                    )
                )
                NavigationBarItem(
                    selected = activeScreen == "approv",
                    onClick = { viewModel.navigateTo("approv") },
                    icon = { Icon(imageVector = Icons.Default.ShoppingCart, contentDescription = null) },
                    label = { Text("Approv.", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = Color(0xFF4ECDC4),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = Color(0xFF4ECDC4)
                    )
                )
                NavigationBarItem(
                    selected = activeScreen == "sdpu",
                    onClick = { viewModel.navigateTo("sdpu") },
                    icon = { Icon(imageVector = Icons.Default.Build, contentDescription = null) },
                    label = { Text("Prix SDPU", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = Color(0xFF4ECDC4),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = Color(0xFF4ECDC4)
                    )
                )
                NavigationBarItem(
                    selected = activeScreen == "dashboard",
                    onClick = { viewModel.navigateTo("dashboard") },
                    icon = { Icon(imageVector = Icons.Default.Star, contentDescription = null) },
                    label = { Text("Analytiques", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = Color(0xFF4ECDC4),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray,
                        indicatorColor = Color(0xFF4ECDC4)
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF0D0F14))
        ) {
            when (activeScreen) {
                "home" -> HomeScreen(viewModel = viewModel, lines = lines)
                "devis" -> DevisConsolideScreen(viewModel = viewModel, lines = lines, activeProject = activeProject)
                "approv" -> ApprovisionnementScreen(viewModel = viewModel, lines = lines, activeProject = activeProject)
                "sdpu" -> SdpCatalogScreen(viewModel = viewModel, activeProject = activeProject)
                "dashboard" -> DashboardScreen(viewModel = viewModel, lines = lines, activeProject = activeProject)
                else -> {
                    // This constitutes a multi-disciplinary entry pane (BAT, ROUTES, PONTS, HYDRO, AERO, ELECMEC)
                    DisciplineEntryScreen(viewModel = viewModel, disciplineId = activeScreen, lines = lines.filter { it.discipline == activeScreen })
                }
            }
        }
    }

    // New Project Dialog Scaffolding
    if (showNewProjectDialog) {
        AlertDialog(
            onDismissRequest = { showNewProjectDialog = false },
            containerColor = Color(0xFF13161D),
            title = { Text("Nouveau Projet de Construction", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newProjName,
                        onValueChange = { newProjName = it },
                        label = { Text("Nom de l'Ouvrage / Projet", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF4ECDC4),
                            unfocusedBorderColor = Color.DarkGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newProjClient,
                        onValueChange = { newProjClient = it },
                        label = { Text("Maître d'Ouvrage (Client)", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF4ECDC4),
                            unfocusedBorderColor = Color.DarkGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newProjLoc,
                        onValueChange = { newProjLoc = it },
                        label = { Text("Localisation des Travaux", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF4ECDC4),
                            unfocusedBorderColor = Color.DarkGray
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newProjName.isNotBlank()) {
                            viewModel.addNewProject(newProjName, newProjClient, newProjLoc)
                            showNewProjectDialog = false
                            newProjName = ""
                            newProjClient = ""
                            newProjLoc = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4ECDC4))
                ) {
                    Text("Créer le Cahier", color = Color.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewProjectDialog = false }) {
                    Text("Fermer", color = Color.Gray)
                }
            }
        )
    }

    // Settings Configuration Modal Drawer
    if (showSettingsDialog && activeProject != null) {
        val proj = activeProject!!
        var companyName by remember { mutableStateOf(proj.company) }
        var engName by remember { mutableStateOf(proj.engineer) }
        var clientName by remember { mutableStateOf(proj.client) }
        var locTravaux by remember { mutableStateOf(proj.location) }
        var rawRate by remember { mutableStateOf(proj.usdRate.toString()) }
        var rawTva by remember { mutableStateOf(proj.tvaPercent.toString()) }
        var currencySelect by remember { mutableStateOf(proj.currencyPreference) }

        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = Color(0xFF13161D),
            title = { Text("Paramètres du Devis de Métré", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("🏢 ENTREPRISE & INVENTAIRE", color = Color(0xFF4ECDC4), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    OutlinedTextField(
                        value = companyName,
                        onValueChange = { companyName = it },
                        label = { Text("Nom de l'Entreprise de BTP", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = engName,
                        onValueChange = { engName = it },
                        label = { Text("Ingénieur Responsable", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = clientName,
                        onValueChange = { clientName = it },
                        label = { Text("Client (Maître d'Ouvrage)", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = locTravaux,
                        onValueChange = { locTravaux = it },
                        label = { Text("Lieu d'éxécution", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("💱 DEVISE & TAXES CARAÏBES", color = Color(0xFF4ECDC4), fontWeight = FontWeight.Bold, fontSize = 11.sp)

                    OutlinedTextField(
                        value = rawRate,
                        onValueChange = { rawRate = it },
                        label = { Text("Taux de Change (Ex: 132.0 USD->HTG)", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = rawTva,
                        onValueChange = { rawTva = it },
                        label = { Text("Taux TVA (%) Haïti", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            viewModel.clearActiveProjectLines()
                            Toast.makeText(context, "Tous les métrés de ce projet ont été effacés.", Toast.LENGTH_SHORT).show()
                            showSettingsDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🗑 Vider tous les métrés du Projet", color = Color.White)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val rate = rawRate.toDoubleOrNull() ?: proj.usdRate
                        val tva = rawTva.toDoubleOrNull() ?: proj.tvaPercent
                        viewModel.updateProjectSettings(
                            name = proj.name,
                            client = clientName,
                            location = locTravaux,
                            rate = rate,
                            tva = tva,
                            currencyPref = currencySelect,
                            company = companyName,
                            engineer = engName,
                            desc = proj.description
                        )
                        showSettingsDialog = false
                        Toast.makeText(context, "Paramètres d'estimation enregistrés.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4ECDC4))
                ) {
                    Text("Sauvegarder", color = Color.Black)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Annuler", color = Color.Gray)
                }
            }
        )
    }
}

// Grid list representing all Civil Engineering disciplines
@Composable
fun HomeScreen(viewModel: MetroViewModel, lines: List<MasseLine>) {
    val items = listOf(
        Pair("bat", "🏠 BÂTIMENT"),
        Pair("routes", "🛣 INFRASTRUCTURES ROUTIÈRES"),
        Pair("ponts", "🌉 PONTS & OUVRAGES D'ART"),
        Pair("hydro", "💧 HYDRAULIQUE ET ASSAINISSEMENT"),
        Pair("aero", "✈ OUVRAGES AÉROPORTUAIRES"),
        Pair("elecmec", "⚙ ÉLECTROMÉCANIQUE & PHOTOVOLTAÏQUE")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(
                text = "Cahier de Métrés Multi-Disciplines",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Sélectionnez un domaine d'ingénierie pour renseigner vos métrés et calculer les quantités.",
                fontSize = 12.sp,
                color = Color.Gray
            )
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(items) { (id, label) ->
                val discLines = lines.filter { it.discipline == id }
                val count = discLines.size
                val sumHtg = discLines.sumOf { it.totalHtg }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.navigateTo(id)
                            // default reset to first sub-category
                            val firstSub = when (id) {
                                "bat" -> "soussol"
                                "routes" -> "terre"
                                "ponts" -> "install"
                                "hydro" -> "aep"
                                "aero" -> "terre"
                                else -> "hta"
                            }
                            viewModel.setSubDiscipline(firstSub)
                        },
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF13161D)),
                    border = BorderStroke(1.dp, Color(0xFF1F2432))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                            Text(
                                text = "$count calculs enregistrés · Sous-détails actifs",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (sumHtg > 0.0) formatHTG(sumHtg) else "0.00 HTG",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFE66D),
                                fontSize = 13.sp
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Live estimate aggregate summary banner
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0x1A4ECDC4)),
            border = BorderStroke(1.dp, Color(0xFF4ECDC4)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = Color(0xFF4ECDC4),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Note administrative et légale",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Les bases d'estimations intègrent les normes ACI 318-19, AASHTO LRFD 9e, les régulations de l'aviation civile OACI Annexe 14, ainsi que de la douane. Sauvegardes synchronisées locale.",
                        color = Color.LightGray,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}

// Panel showing selected engineering trade sub-form, calculation sub-lines, pricing catalogs, and item streams.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisciplineEntryScreen(
    viewModel: MetroViewModel,
    disciplineId: String,
    lines: List<MasseLine>
) {
    val activeSub by viewModel.activeSubDiscipline.collectAsStateWithLifecycle()
    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()

    // Retrieve corresponding lists
    val subs = when (disciplineId) {
        "bat" -> listOf("soussol" to "Sous-sol", "fond" to "Fondations", "struct" to "Structure BA", "macon" to "Maçonnerie", "plancher" to "Planchers", "parquet" to "Parquet/Sol", "toiture" to "Toiture", "enduits" to "Enduits", "menuiserie" to "Menuiseries", "elec" to "Électricité", "plomb" to "Plomberie", "peinture" to "Peinture")
        "routes" -> listOf("terre" to "Terrassements", "forme" to "Couche de forme", "base" to "Couche de base", "bitu" to "Bitumineux", "beton" to "Chaussée béton", "assain" to "Assainissement", "signal" to "Signalisation", "rural" to "HIMO / Rural")
        "ponts" -> listOf("install" to "Installation ch.", "fond" to "Fondations / Pieux", "piles" to "Piles & Culées", "tablier" to "Tablier Béton", "hourdis" to "Hourdis / Dalots", "equip" to "Équipements", "chaussee" to "Chaussée ouvrage")
        "hydro" -> listOf("aep" to "Adduction AEP", "assain" to "Assainissement", "irrig" to "Irrigation", "pluvial" to "Drainage pluvial", "barrage" to "Retenue/Barrage", "forage" to "Forage & Puits", "station" to "Station traitement")
        "aero" -> listOf("terre" to "Terrassements", "piste" to "Piste & Taxiway", "aire" to "Aire stationnement", "bali" to "Balisage ICAO", "terminal" to "Terminal", "drainage" to "Drainage piste", "cloture" to "Clôture")
        else -> listOf("hta" to "HTA / Transfo", "bt" to "Distribution BT", "gen" to "Groupe élec.", "solar" to "Solaire PV", "pompe" to "Pompes", "clim" to "Clim.", "telecom" to "Télécom")
    }

    val disciplineHeader = when (disciplineId) {
        "bat" -> "🏠 BÂTIMENT"
        "routes" -> "🛣 ROUTES"
        "ponts" -> "🌉 PONTS"
        "hydro" -> "💧 HYDRAULIQUE"
        "aero" -> "✈ AÉROPORTUAIRE"
        else -> "⚙ ÉLECTROMÉCANIQUE"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Horizontal navigation sub-tabs
        ScrollableTabRow(
            selectedTabIndex = subs.indexOfFirst { it.first == activeSub }.coerceAtLeast(0),
            containerColor = Color(0xFF13161D),
            contentColor = Color(0xFF4ECDC4),
            edgePadding = 8.dp
        ) {
            subs.forEach { (key, label) ->
                Tab(
                    selected = activeSub == key,
                    onClick = { viewModel.setSubDiscipline(key) },
                    text = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            // LEFT COLUMN: Saisie Multi-forms (scrollable)
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1.2f)
                    .background(Color(0xFF0D0F14))
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { viewModel.navigateTo("home") },
                        modifier = Modifier
                            .background(Color(0xFF1B202E), RoundedCornerShape(4.dp))
                            .size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Retour aux disciplines",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "Saisie Quantitatif — $disciplineHeader › ${activeSub.uppercase(Locale.ROOT)}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row inputs 1
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val inputTypeVal by viewModel.inputType.collectAsStateWithLifecycle()
                    OutlinedTextField(
                        value = inputTypeVal,
                        onValueChange = { viewModel.inputType.value = it },
                        label = { Text("Désignation ouvrage", color = Color.Gray, fontSize = 11.sp) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                        modifier = Modifier.weight(1f)
                    )

                    val inputCodeVal by viewModel.inputCode.collectAsStateWithLifecycle()
                    OutlinedTextField(
                        value = inputCodeVal,
                        onValueChange = { viewModel.inputCode.value = it },
                        label = { Text("Code SDPU", color = Color.Gray, fontSize = 11.sp) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                        modifier = Modifier.weight(0.7f)
                    )
                }

                // Row inputs 2
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val inputZoneVal by viewModel.inputZone.collectAsStateWithLifecycle()
                    OutlinedTextField(
                        value = inputZoneVal,
                        onValueChange = { viewModel.inputZone.value = it },
                        label = { Text("Zone / Niveau (ex: RDC)", color = Color.Gray, fontSize = 11.sp) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                        modifier = Modifier.weight(1f)
                    )

                    val inputLocVal by viewModel.inputLocalisation.collectAsStateWithLifecycle()
                    OutlinedTextField(
                        value = inputLocVal,
                        onValueChange = { viewModel.inputLocalisation.value = it },
                        label = { Text("Localisation précise", color = Color.Gray, fontSize = 11.sp) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                        modifier = Modifier.weight(1f)
                    )
                }

                Divider(color = Color(0xFF1F2432))

                // Formula parameters picker
                val selectedFormula by viewModel.formulaType.collectAsStateWithLifecycle()
                Column {
                    Text("Sélectionnez la méthode de calcul", color = Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("L×l×h", "L×l", "L", "πR²H", "forfait", "multi").forEach { type ->
                            FilterChip(
                                selected = selectedFormula == type,
                                onClick = { viewModel.formulaType.value = type },
                                label = { Text(type, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF4ECDC4),
                                    selectedLabelColor = Color.Black
                                )
                            )
                        }
                    }
                }

                // Conditional subparts depending on selected formula
                if (selectedFormula == "multi") {
                    Text("Calcul Multi-lignes actif", color = Color(0xFF4ECDC4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        viewModel.subLines.forEachIndexed { i, sub ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = sub.nb.toString(),
                                    onValueChange = { v -> viewModel.updateSubLine(i, sub.copy(nb = v.toDoubleOrNull() ?: 1.0)) },
                                    label = { Text("N", fontSize = 9.sp) },
                                    modifier = Modifier.weight(0.5f),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4))
                                )
                                OutlinedTextField(
                                    value = sub.d1.toString(),
                                    onValueChange = { v -> viewModel.updateSubLine(i, sub.copy(d1 = v.toDoubleOrNull() ?: 0.0)) },
                                    label = { Text("D1", fontSize = 9.sp) },
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4))
                                )
                                OutlinedTextField(
                                    value = sub.d2.toString(),
                                    onValueChange = { v -> viewModel.updateSubLine(i, sub.copy(d2 = v.toDoubleOrNull() ?: 0.0)) },
                                    label = { Text("D2", fontSize = 9.sp) },
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4))
                                )
                                OutlinedTextField(
                                    value = sub.d3.toString(),
                                    onValueChange = { v -> viewModel.updateSubLine(i, sub.copy(d3 = v.toDoubleOrNull() ?: 0.0)) },
                                    label = { Text("D3", fontSize = 9.sp) },
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4))
                                )
                                OutlinedTextField(
                                    value = sub.ded.toString(),
                                    onValueChange = { v -> viewModel.updateSubLine(i, sub.copy(ded = v.toDoubleOrNull() ?: 0.0)) },
                                    label = { Text("Ded", fontSize = 9.sp) },
                                    modifier = Modifier.weight(0.7f),
                                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4))
                                )
                                IconButton(onClick = { viewModel.removeSubLine(i) }) {
                                    Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = Color.Red, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        TextButton(onClick = { viewModel.addSubLine() }) {
                            Text("+ Ajouter ligne de calcul", color = Color(0xFF4ECDC4), fontSize = 11.sp)
                        }
                    }
                } else {
                    // Standard single dimensions form representation
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val dimNbVal by viewModel.dimNb.collectAsStateWithLifecycle()
                        OutlinedTextField(
                            value = dimNbVal,
                            onValueChange = { viewModel.dimNb.value = it },
                            label = { Text("Nb", fontSize = 10.sp, color = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            modifier = Modifier.weight(0.5f)
                        )

                        val d1Val by viewModel.dimD1.collectAsStateWithLifecycle()
                        OutlinedTextField(
                            value = d1Val,
                            onValueChange = { viewModel.dimD1.value = it },
                            label = { Text("L (m)", fontSize = 10.sp, color = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            modifier = Modifier.weight(1f)
                        )

                        if (selectedFormula == "L×l" || selectedFormula == "L×l×h" || selectedFormula == "πR²H") {
                            val d2Val by viewModel.dimD2.collectAsStateWithLifecycle()
                            OutlinedTextField(
                                value = d2Val,
                                onValueChange = { viewModel.dimD2.value = it },
                                label = { Text(if (selectedFormula == "πR²H") "H (m)" else "l (m)", fontSize = 10.sp, color = Color.Gray) },
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (selectedFormula == "L×l×h") {
                            val d3Val by viewModel.dimD3.collectAsStateWithLifecycle()
                            OutlinedTextField(
                                value = d3Val,
                                onValueChange = { viewModel.dimD3.value = it },
                                label = { Text("h (m)", fontSize = 10.sp, color = Color.Gray) },
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (selectedFormula != "forfait") {
                            val dedVal by viewModel.dimDed.collectAsStateWithLifecycle()
                            OutlinedTextField(
                                value = dedVal,
                                onValueChange = { viewModel.dimDed.value = it },
                                label = { Text("Déduc.", fontSize = 10.sp, color = Color.Gray) },
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                    }
                }

                // STEEL MODULE REINFORCEMENTS SUBSECTION
                val matchesSteelDiscipline = listOf("struct", "fond", "tablier", "piles", "hourdis").contains(activeSub)
                if (matchesSteelDiscipline) {
                    val isSteelEnabled by viewModel.isSteelModuleEnabled.collectAsStateWithLifecycle()
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF13161D)),
                        border = BorderStroke(1.dp, Color(0xFF2E3548)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("🔩 Calcul des aciers HA (Armatures)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Switch(
                                    checked = isSteelEnabled,
                                    onCheckedChange = { viewModel.isSteelModuleEnabled.value = it },
                                    colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF4ECDC4))
                                )
                            }

                            if (isSteelEnabled) {
                                Spacer(modifier = Modifier.height(6.dp))
                                viewModel.steelRows.forEachIndexed { idx, row ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${idx + 1}.", color = Color.Gray, fontSize = 10.sp)
                                        Box(modifier = Modifier.weight(1f)) {
                                            var dropDownOpen by remember { mutableStateOf(false) }
                                            Button(
                                                onClick = { dropDownOpen = true },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                                                shape = RoundedCornerShape(4.dp),
                                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                                            ) {
                                                Text("ø ${row.diameter} mm", fontSize = 10.sp)
                                            }
                                            DropdownMenu(
                                                expanded = dropDownOpen,
                                                onDismissRequest = { dropDownOpen = false }
                                            ) {
                                                listOf(6, 8, 10, 12, 14, 16, 20, 25, 32).forEach { d ->
                                                    DropdownMenuItem(
                                                        text = { Text("$d mm") },
                                                        onClick = {
                                                            viewModel.updateSteelRow(idx, row.copy(diameter = d))
                                                            dropDownOpen = false
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        OutlinedTextField(
                                            value = row.count.toString(),
                                            onValueChange = { v -> viewModel.updateSteelRow(idx, row.copy(count = v.toIntOrNull() ?: 1)) },
                                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                                            label = { Text("Nbr", fontSize = 8.sp) },
                                            modifier = Modifier.weight(0.8f)
                                        )

                                        OutlinedTextField(
                                            value = row.length.toString(),
                                            onValueChange = { v -> viewModel.updateSteelRow(idx, row.copy(length = v.toDoubleOrNull() ?: 3.0)) },
                                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                                            label = { Text("Long. (m)", fontSize = 8.sp) },
                                            modifier = Modifier.weight(1f)
                                        )

                                        IconButton(onClick = { viewModel.removeSteelRow(idx) }) {
                                            Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = Color.Red, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    TextButton(onClick = { viewModel.addSteelRow() }) {
                                        Text("+ Ajouter Barre", color = Color(0xFF4ECDC4), fontSize = 10.sp)
                                    }

                                    val calculatedWeight = viewModel.calculateSteelWeightKg()
                                    Text(
                                        text = "Cumul : ${String.format("%.2f", calculatedWeight)} kg acier",
                                        color = Color(0xFF22C55E),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Row inputs 3
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val inputUnitVal by viewModel.inputUnit.collectAsStateWithLifecycle()
                    Box(modifier = Modifier.weight(1f)) {
                        var expandedUnit by remember { mutableStateOf(false) }
                        OutlinedTextField(
                            value = inputUnitVal,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Unité", color = Color.Gray, fontSize = 11.sp) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                            trailingIcon = {
                                IconButton(onClick = { expandedUnit = true }) {
                                    Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Color.Gray)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(
                            expanded = expandedUnit,
                            onDismissRequest = { expandedUnit = false },
                            modifier = Modifier.background(Color(0xFF13161D))
                        ) {
                            listOf("m²", "m³", "ml", "km", "pce", "Un", "kg", "T", "forfait", "ha", "kW", "kVA").forEach { u ->
                                DropdownMenuItem(
                                    text = { Text(u, color = Color.White) },
                                    onClick = {
                                        viewModel.inputUnit.value = u
                                        expandedUnit = false
                                    }
                                )
                            }
                        }
                    }

                    val inputPuHtgVal by viewModel.inputPuHtg.collectAsStateWithLifecycle()
                    OutlinedTextField(
                        value = inputPuHtgVal,
                        onValueChange = { viewModel.inputPuHtg.value = it },
                        label = { Text("Prix Unitaire (HTG)", color = Color.Gray, fontSize = 11.sp) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                val inputNoteVal by viewModel.inputNote.collectAsStateWithLifecycle()
                OutlinedTextField(
                    value = inputNoteVal,
                    onValueChange = { viewModel.inputNote.value = it },
                    label = { Text("Observations / Notes techniques", color = Color.Gray, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                    textStyle = LocalTextStyle.current.copy(fontSize = 12.sp),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { viewModel.insertMasseLine() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4ECDC4)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ ENREGISTRER CE MÉTRÉ", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }

            // RIGHT COLUMN: Saved Lines Table & Suggested SDPU Book split view
            val activeProjLines = lines.filter { it.subDiscipline == activeSub }
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1.5f)
                    .background(Color(0xFF13161D))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("Saisies Locales Enregistrées", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("${activeProjLines.size} éléments", color = Color.Gray, fontSize = 11.sp)
                    }

                    Button(
                        onClick = { viewModel.clearSubDisciplineLines(disciplineId, activeSub) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444).copy(alpha = 0.2f)),
                        border = BorderStroke(1.dp, Color(0xFFEF4444)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("🗑 Vider", color = Color(0xFFEF4444), fontSize = 11.sp)
                    }
                }

                // Table viewport lists
                Box(modifier = Modifier.weight(1f)) {
                    if (activeProjLines.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Aucune saisie dans cette sous-discipline. Renseignez le formulaire de gauche.", color = Color.Gray, fontSize = 11.sp, textAlign = TextAlign.Center)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(activeProjLines) { l ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0D0F14)),
                                    border = BorderStroke(1.dp, Color(0xFF1F2432)),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = if (l.type.isNotBlank()) l.type else "Ouvrage courant",
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { viewModel.deleteLine(l) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(imageVector = Icons.Default.Delete, contentDescription = "Supprimer", tint = Color.Red, modifier = Modifier.size(16.dp))
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Zone: ${l.zone.ifBlank { "—" }}", color = Color.LightGray, fontSize = 11.sp)
                                            Text("Calcul: ${l.formulaText}", color = Color.Gray, fontSize = 10.sp)
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "${String.format("%.3f", l.quantity)} ${l.unit} @ ${String.format("%.0f", l.unitPrice)} HTG",
                                                color = Color(0xFF4ECDC4),
                                                fontSize = 11.sp
                                            )
                                            Text(
                                                text = formatHTG(l.totalHtg),
                                                color = Color(0xFFFFE66D),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }

                                        if (l.steelWeightKg > 0.0) {
                                            Text(
                                                text = "⛓ Poids d'acier calculé : ${String.format("%.2f", l.steelWeightKg)} kg",
                                                color = Color(0xFF22C55E),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Divider(color = Color(0xFF2E3548))

                // Suggestion Catalogs
                Text("📋 SDPU Suggérés pour la Rubrique", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                val activeRate = activeProject?.usdRate ?: 132.0

                val matchesCat = when (activeSub) {
                    "soussol", "fond" -> listOf("II", "III", "IV", "V")
                    "struct" -> listOf("V", "STR")
                    "macon" -> listOf("V")
                    "plancher" -> listOf("V", "STR")
                    "toiture" -> listOf("V1", "STR")
                    "enduits", "parquet", "peinture" -> listOf("VI")
                    "elec" -> listOf("VII")
                    "plomb" -> listOf("VIII")
                    "terre", "forme", "base", "bitu", "beton" -> listOf("ROU", "II", "III", "IX")
                    "assain", "pluvial" -> listOf("IX", "ASS")
                    "piles", "tablier", "hourdis" -> listOf("PON", "V", "STR")
                    else -> listOf("EMC", "TEL")
                }

                val recommended = viewModel.catalog.filter { matchesCat.contains(it.cat) }.take(3)
                recommended.forEach { sdp ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.applySdpItem(sdp, activeProject) },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1F2432).copy(alpha = 0.5f)),
                        border = BorderStroke(1.dp, Color(0xFF2E3548))
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("[${sdp.id}] ${sdp.designation}", color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Text("${String.format("%.2f", sdp.priceUsd)} USD", color = Color(0xFFFFE66D), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Text("Unité: ${sdp.unit} · Mo/Mat/Eq: ${sdp.moPercent}/${sdp.matPercent}/${sdp.equipPercent}%", color = Color.Gray, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

// Global Statement of Quantities Consolidated view with sort controls, search inputs, and sections summaries.
@Composable
fun DevisConsolideScreen(
    viewModel: MetroViewModel,
    lines: List<MasseLine>,
    activeProject: Project?
) {
    val context = LocalContext.current
    val clipManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    val searchableQuery by viewModel.devisSearchQuery.collectAsStateWithLifecycle()
    val sectionFilter by viewModel.devisSectionFilter.collectAsStateWithLifecycle()

    var showZeroQty by remember { mutableStateOf(false) }
    var showRegionalPricesDialog by remember { mutableStateOf(false) }
    var activeEditingLine by remember { mutableStateOf<MasseLine?>(null) }

    val rate = activeProject?.usdRate ?: 132.0
    val tvaRate = (activeProject?.tvaPercent ?: 10.0) / 100.0

    // Filter computation
    val displayedLines = lines.filter { r ->
        val queryMatches = r.type.contains(searchableQuery, ignoreCase = true) || r.code.contains(searchableQuery, ignoreCase = true)
        val sectionMatches = sectionFilter.isEmpty() || r.subDiscipline == sectionFilter
        val qtyMatches = showZeroQty || r.quantity > 0.0
        queryMatches && sectionMatches && qtyMatches
    }

    val sumHtHtg = displayedLines.sumOf { it.totalHtg }
    val sumTva = sumHtHtg * tvaRate
    val sumTtc = sumHtHtg + sumTva

    // Collapsible states for standard BTP chapters / lots
    var lot1Exp by remember { mutableStateOf(true) }
    var lot2Exp by remember { mutableStateOf(true) }
    var lot3Exp by remember { mutableStateOf(true) }
    var lot4Exp by remember { mutableStateOf(true) }
    var lot5Exp by remember { mutableStateOf(true) }

    // Sort and categorise into structured BTP lots
    val lot1 = displayedLines.filter { r ->
        val code = r.code.uppercase(Locale.ROOT)
        val desc = r.type.lowercase(Locale.ROOT)
        (r.discipline == "bat" && (r.subDiscipline == "soussol" || r.subDiscipline == "fond" || r.subDiscipline == "terre")) ||
                (r.discipline == "routes" && r.subDiscipline == "terre") ||
                (r.discipline == "ponts" && (r.subDiscipline == "install" || r.subDiscipline == "fond")) ||
                (r.discipline == "aero" && r.subDiscipline == "terre") ||
                code.startsWith("I") || code.startsWith("II") || code.startsWith("III") || code.startsWith("ROU.1") ||
                desc.contains("terrassement") || desc.contains("fouille") || desc.contains("remblai") || desc.contains("implantation") || desc.contains("clôture")
    }

    val lot2 = displayedLines.filter { r ->
        val code = r.code.uppercase(Locale.ROOT)
        val desc = r.type.lowercase(Locale.ROOT)
        (r.discipline == "bat" && (r.subDiscipline == "struct" || r.subDiscipline == "plancher" || r.subDiscipline == "beton")) ||
                (r.discipline == "routes" && (r.subDiscipline == "forme" || r.subDiscipline == "base" || r.subDiscipline == "beton" || r.subDiscipline == "bitu")) ||
                (r.discipline == "ponts" && (r.subDiscipline == "piles" || r.subDiscipline == "tablier" || r.subDiscipline == "hourdis" || r.subDiscipline == "chaussee")) ||
                (r.discipline == "hydro" && (r.subDiscipline == "barrage" || r.subDiscipline == "forage")) ||
                (r.discipline == "aero" && (r.subDiscipline == "piste" || r.subDiscipline == "aire")) ||
                code.startsWith("IV.1") || code.startsWith("V.1") || code.startsWith("V.2") || code.startsWith("V.3") || code.startsWith("V.4") || code.startsWith("V.5") || code.startsWith("PON.1") || code.startsWith("HYD.1") ||
                desc.contains("béton") || desc.contains("semelle") || desc.contains("poteau") || desc.contains("dalle") || desc.contains("poutre") || desc.contains("chaînage") || desc.contains("voile")
    }

    val lot3 = displayedLines.filter { r ->
        val code = r.code.uppercase(Locale.ROOT)
        val desc = r.type.lowercase(Locale.ROOT)
        (r.discipline == "bat" && (r.subDiscipline == "macon" || r.subDiscipline == "enduits" || r.subDiscipline == "parquet" || r.subDiscipline == "toiture" || r.subDiscipline == "forme" || r.subDiscipline == "menuiserie" || r.subDiscipline == "peinture")) ||
                (r.discipline == "routes" && r.subDiscipline == "signal") ||
                (r.discipline == "ponts" && r.subDiscipline == "equip") ||
                (r.discipline == "aero" && (r.subDiscipline == "cloture" || r.subDiscipline == "terminal")) ||
                code.startsWith("V.6") || code.startsWith("V.7") || code.startsWith("V.8") || code.startsWith("V.9") || code.startsWith("VI.") ||
                desc.contains("maçonnerie") || desc.contains("enduit") || desc.contains("crépi") || desc.contains("carrelage") || desc.contains("peinture") || desc.contains("porte") || desc.contains("fenêtre") || desc.contains("charpente") || desc.contains("tôle")
    }

    val lot4 = displayedLines.filter { r ->
        val code = r.code.uppercase(Locale.ROOT)
        val desc = r.type.lowercase(Locale.ROOT)
        (r.discipline == "bat" && (r.subDiscipline == "assain" || r.subDiscipline == "aep" || r.subDiscipline == "elec" || r.subDiscipline == "plomb")) ||
                (r.discipline == "routes" && r.subDiscipline == "assain") ||
                (r.discipline == "hydro" && (r.subDiscipline == "aep" || r.subDiscipline == "assain" || r.subDiscipline == "irrig" || r.subDiscipline == "pluvial" || r.subDiscipline == "station")) ||
                (r.discipline == "aero" && (r.subDiscipline == "drainage" || r.subDiscipline == "bali")) ||
                (r.discipline == "elecmec") ||
                code.startsWith("VII") || code.startsWith("VIII") || code.startsWith("EMC") ||
                desc.contains("plomberie") || desc.contains("wc") || desc.contains("électricité") || desc.contains("conduit") || desc.contains("solaire") || desc.contains("groupe") || desc.contains("prise") || desc.contains("point lumineux") || desc.contains("eau brute")
    }

    val lot5 = displayedLines.filter { r ->
        r !in lot1 && r !in lot2 && r !in lot3 && r !in lot4
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("📋 Devis Estimatif Consolidé", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 18.sp)
                Text(
                    text = "${activeProject?.name} · TVA ${activeProject?.tvaPercent}% · Change : 1$ = $rate G.",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }
            
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                // EXPORT CSV BUTTON (Copier)
                IconButton(
                    onClick = {
                        val csv = StringBuilder()
                        csv.append("Lot/Chapitre;Code;Ouvrage;Spécifications;Zone;Localisation;Quantité;Unité;Prix Unitaire (HTG);Total Hors Taxes (HTG)\n")
                        
                        fun appendLotRows(name: String, rows: List<MasseLine>) {
                            rows.forEach { r ->
                                csv.append("\"$name\";\"${r.code}\";\"${r.type}\";\"${r.formulaText}\";\"${r.zone}\";\"${r.location}\";${r.quantity};\"${r.unit}\";${r.unitPrice};${r.totalHtg}\n")
                            }
                        }
                        appendLotRows("Lot I : Travaux Préparatoires & Terrassements", lot1)
                        appendLotRows("Lot II : Gros Œuvre & Superstructure", lot2)
                        appendLotRows("Lot III : Second Œuvre & Finitions", lot3)
                        appendLotRows("Lot IV : Courants Forts/Faibles & Plomberie", lot4)
                        appendLotRows("Lot V : Ouvrages Connexes & Divers", lot5)

                        clipManager.setText(androidx.compose.ui.text.AnnotatedString(csv.toString()))
                        Toast.makeText(context, "Devis copié au format CSV (Prêt pour Excel) !", Toast.LENGTH_LONG).show()
                    },
                    modifier = Modifier.background(Color(0xFF13161D), RoundedCornerShape(4.dp))
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = "Exporter Excel (CSV)", tint = Color(0xFF4ECDC4))
                }

                // CLEAR ALL LINES WITH CONFIRMATION
                var confirmClear by remember { mutableStateOf(false) }
                IconButton(
                    onClick = {
                        if (confirmClear) {
                            viewModel.clearActiveProjectLines()
                            confirmClear = false
                            Toast.makeText(context, "Devis vidé avec succès.", Toast.LENGTH_SHORT).show()
                        } else {
                            confirmClear = true
                            Toast.makeText(context, "Appuyez à nouveau pour valider la suppression totale", Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.background(if (confirmClear) Color.Red else Color(0xFF13161D), RoundedCornerShape(4.dp))
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "Vider le devis", tint = Color.White)
                }
            }
        }

        // Live analytical top cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF13161D)),
                border = BorderStroke(1.dp, Color(0xFF4ECDC4).copy(alpha = 0.3f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("NET HORS TAXES (HTG)", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(formatHTG(sumHtHtg), color = Color(0xFF4ECDC4), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("≈ ${String.format("%,.2f", sumHtHtg / rate)} USD", color = Color.LightGray, fontSize = 10.sp)
                }
            }

            Card(
                colors = CardColors(containerColor = Color(0xFF13161D), contentColor = Color.White, disabledContainerColor = Color.Transparent, disabledContentColor = Color.Transparent),
                border = BorderStroke(1.dp, Color(0xFFFFE66D).copy(alpha = 0.3f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("TTC ESTIMÉ (TVA ${activeProject?.tvaPercent ?: 10.0}%)", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(formatHTG(sumTtc), color = Color(0xFFFFE66D), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("TVA: ${formatHTG(sumTva)}", color = Color.LightGray, fontSize = 10.sp)
                }
            }
        }

        // Search options panel row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchableQuery,
                onValueChange = { viewModel.devisSearchQuery.value = it },
                placeholder = { Text("Filtrer par code ou ouvrage…", color = Color.Gray, fontSize = 11.sp) },
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                textStyle = LocalTextStyle.current.copy(fontSize = 11.sp),
                leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                modifier = Modifier.weight(1f),
                singleLine = true
            )

            // Chapter Dropdown Filter
            var dOpen by remember { mutableStateOf(false) }
            Box(modifier = Modifier.wrapContentSize()) {
                Button(
                    onClick = { dOpen = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B202E)),
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    val label = if (sectionFilter.isEmpty()) "Tous Ch." else getSubDisciplineLabel("", sectionFilter)
                    Text(label, fontSize = 10.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(imageVector = Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(12.dp))
                }

                DropdownMenu(
                    expanded = dOpen,
                    onDismissRequest = { dOpen = false },
                    modifier = Modifier.background(Color(0xFF13161D))
                ) {
                    DropdownMenuItem(
                        text = { Text("Tous Chapitres", color = Color.White, fontSize = 12.sp) },
                        onClick = { viewModel.devisSectionFilter.value = ""; dOpen = false }
                    )
                    Divider(color = Color.DarkGray)
                    listOf(
                        "soussol" to "Sous-sol", "fond" to "Fondations", "struct" to "Structure",
                        "macon" to "Maçonnerie", "plancher" to "Planchers", "parquet" to "Sol",
                        "toiture" to "Toiture", "enduits" to "Enduits", "terre" to "Terrassements",
                        "forme" to "Couche de forme", "base" to "Couche de base", "bitu" to "Bitumineux",
                        "beton" to "Béton/Chaussée", "assain" to "Assainissement", "aep" to "Adduction AEP",
                        "solar" to "Solaire PV", "barrage" to "Barrage/Retenue", "forage" to "Forage & Puits"
                    ).forEach { (sub, label) ->
                        DropdownMenuItem(
                            text = { Text(label, color = Color.White, fontSize = 12.sp) },
                            onClick = { viewModel.devisSectionFilter.value = sub; dOpen = false }
                        )
                    }
                }
            }
        }

        // Action controls toolbar row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // SHOW ALL ZERO QUANTITIES TOGGLE
            Button(
                onClick = { showZeroQty = !showZeroQty },
                colors = ButtonDefaults.buttonColors(containerColor = if (showZeroQty) Color(0xFF1F2E29) else Color(0xFF1B202D)),
                modifier = Modifier.weight(1.1f),
                shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = if (showZeroQty) Icons.Default.List else Icons.Default.Check,
                    contentDescription = null,
                    tint = if (showZeroQty) Color(0xFF4ECDC4) else Color.LightGray,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                val label = if (showZeroQty) "Cadre complet" else "Métrés uniquement"
                Text(label, color = Color.White, fontSize = 9.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            // BORDEREAU REGIONAL PRICING BUTTON
            Button(
                onClick = { showRegionalPricesDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B202D)),
                modifier = Modifier.weight(0.9f),
                shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = Color(0xFFFFB627),
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("Prix de base Zone", color = Color.White, fontSize = 9.5.sp)
            }

            // UNDO BUTTON
            Button(
                onClick = {
                    viewModel.undoDelete()
                    Toast.makeText(context, "Annulation effectuée", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B202D)),
                modifier = Modifier.weight(0.6f),
                shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Undo",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text("Undo", color = Color.White, fontSize = 9.5.sp)
            }
        }

        // Expanded list with collapsible headers
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF13161D)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (displayedLines.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Aucune quantité métrée n'est enregistrée pour le moment.", color = Color.Gray, fontSize = 11.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // LOT 1
                    if (lot1.isNotEmpty()) {
                        item {
                            CollapsibleLotHeader(
                                title = "Lot I : Travaux Préparatoires & Terrassements",
                                totalHT = lot1.sumOf { it.totalHtg },
                                expanded = lot1Exp,
                                onToggle = { lot1Exp = !lot1Exp }
                            )
                        }
                        if (lot1Exp) {
                            items(lot1) { line ->
                                DevisRowCard(line = line, rate = rate, onDelete = { viewModel.deleteLine(line) }, onEdit = { activeEditingLine = line })
                            }
                        }
                    }

                    // LOT 2
                    if (lot2.isNotEmpty()) {
                        item {
                            CollapsibleLotHeader(
                                title = "Lot II : Gros Œuvre & Superstructure",
                                totalHT = lot2.sumOf { it.totalHtg },
                                expanded = lot2Exp,
                                onToggle = { lot2Exp = !lot2Exp }
                            )
                        }
                        if (lot2Exp) {
                            items(lot2) { line ->
                                DevisRowCard(line = line, rate = rate, onDelete = { viewModel.deleteLine(line) }, onEdit = { activeEditingLine = line })
                            }
                        }
                    }

                    // LOT 3
                    if (lot3.isNotEmpty()) {
                        item {
                            CollapsibleLotHeader(
                                title = "Lot III : Second Œuvre & Finitions",
                                totalHT = lot3.sumOf { it.totalHtg },
                                expanded = lot3Exp,
                                onToggle = { lot3Exp = !lot3Exp }
                            )
                        }
                        if (lot3Exp) {
                            items(lot3) { line ->
                                DevisRowCard(line = line, rate = rate, onDelete = { viewModel.deleteLine(line) }, onEdit = { activeEditingLine = line })
                            }
                        }
                    }

                    // LOT 4
                    if (lot4.isNotEmpty()) {
                        item {
                            CollapsibleLotHeader(
                                title = "Lot IV : Courants Forts/Faibles & Plomberie",
                                totalHT = lot4.sumOf { it.totalHtg },
                                expanded = lot4Exp,
                                onToggle = { lot4Exp = !lot4Exp }
                            )
                        }
                        if (lot4Exp) {
                            items(lot4) { line ->
                                DevisRowCard(line = line, rate = rate, onDelete = { viewModel.deleteLine(line) }, onEdit = { activeEditingLine = line })
                            }
                        }
                    }

                    // LOT 5
                    if (lot5.isNotEmpty()) {
                        item {
                            CollapsibleLotHeader(
                                title = "Lot V : Ouvrages Connexes & Divers",
                                totalHT = lot5.sumOf { it.totalHtg },
                                expanded = lot5Exp,
                                onToggle = { lot5Exp = !lot5Exp }
                            )
                        }
                        if (lot5Exp) {
                            items(lot5) { line ->
                                DevisRowCard(line = line, rate = rate, onDelete = { viewModel.deleteLine(line) }, onEdit = { activeEditingLine = line })
                            }
                        }
                    }
                }
            }
        }
    }

    // REGIONAL BASE CONTRACT PRICE LIST DIALOG
    if (showRegionalPricesDialog && activeProject != null) {
        val proj = activeProject
        var editedK by remember { mutableStateOf(proj.coefK.toString()) }
        var editedCiment by remember { mutableStateOf(proj.cimentPriceHtg.toString()) }
        var editedSable by remember { mutableStateOf(proj.sablePriceHtg.toString()) }
        var editedGravier by remember { mutableStateOf(proj.gravierPriceHtg.toString()) }
        var editedAcier by remember { mutableStateOf(proj.acierPriceHtg.toString()) }
        var editedB20 by remember { mutableStateOf(proj.bloc20PriceHtg.toString()) }
        var editedB15 by remember { mutableStateOf(proj.bloc15PriceHtg.toString()) }
        var editedMacon by remember { mutableStateOf(proj.maconRateHtg.toString()) }
        var editedMan by remember { mutableStateOf(proj.manoeuvreRateHtg.toString()) }

        AlertDialog(
            onDismissRequest = { showRegionalPricesDialog = false },
            containerColor = Color(0xFF13161D),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFFFFB627))
                    Text("📍 Bordereau des prix de la zone", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Configurez le bordereau des prix unitaires de base appliqués aux calculs analytiques de prix unitaire (SDPU) du projet.", color = Color.Gray, fontSize = 10.sp)

                    Spacer(modifier = Modifier.height(2.dp))
                    Text("🏷️ PARAMÈTRES GÉNÉRAUX", color = Color(0xFF4ECDC4), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    OutlinedTextField(
                        value = editedK,
                        onValueChange = { editedK = it },
                        label = { Text("Coefficient de vente K", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("🧱 MATÉRIAUX DE BASE", color = Color(0xFF4ECDC4), fontWeight = FontWeight.Bold, fontSize = 11.sp)

                    OutlinedTextField(
                        value = editedCiment,
                        onValueChange = { editedCiment = it },
                        label = { Text("Ciment Portland (HTG/Sac 42.5kg)", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editedSable,
                            onValueChange = { editedSable = it },
                            label = { Text("Sable (HTG/m³)", color = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editedGravier,
                            onValueChange = { editedGravier = it },
                            label = { Text("Gravier (HTG/m³)", color = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editedAcier,
                            onValueChange = { editedAcier = it },
                            label = { Text("Acier de structure (HTG/kg)", color = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editedB20,
                            onValueChange = { editedB20 = it },
                            label = { Text("Blocs 20x20x40 (HTG/pc)", color = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editedB15,
                            onValueChange = { editedB15 = it },
                            label = { Text("Blocs 15x20x40 (HTG/pc)", color = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("👷 MAIN-D'ŒUVRE", color = Color(0xFF4ECDC4), fontWeight = FontWeight.Bold, fontSize = 11.sp)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editedMacon,
                            onValueChange = { editedMacon = it },
                            label = { Text("Maitre-Maçon (HTG/heure)", color = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = editedMan,
                            onValueChange = { editedMan = it },
                            label = { Text("Manoeuvre (HTG/heure)", color = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val k = editedK.toDoubleOrNull()
                        val ciment = editedCiment.toDoubleOrNull()
                        val sable = editedSable.toDoubleOrNull()
                        val gravier = editedGravier.toDoubleOrNull()
                        val acier = editedAcier.toDoubleOrNull()
                        val b20 = editedB20.toDoubleOrNull()
                        val b15 = editedB15.toDoubleOrNull()
                        val macon = editedMacon.toDoubleOrNull()
                        val man = editedMan.toDoubleOrNull()

                        viewModel.updateActiveProjectRates(
                            k = k,
                            ciment = ciment,
                            sable = sable,
                            gravier = gravier,
                            acier = acier,
                            b20 = b20,
                            b15 = b15,
                            macon = macon,
                            manoeuvre = man
                        )

                        // Force update prices for all auto-calculated lines in the active project as well!
                        coroutineScope.launch {
                            viewModel.currentLines.value.forEach { line ->
                                val match = viewModel.catalog.find { it.id == line.code }
                                if (match != null) {
                                    val newPu = viewModel.getSdpItemPriceHtg(match, rate)
                                    val updatedLine = line.copy(
                                        unitPrice = newPu,
                                        totalHtg = line.quantity * newPu
                                    )
                                    viewModel.updateMasseLine(updatedLine)
                                }
                            }
                        }

                        showRegionalPricesDialog = false
                        Toast.makeText(context, "Bordereau régional & SDPU mis à jour !", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Appliquer à la zone", color = Color(0xFF4ECDC4), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRegionalPricesDialog = false }) {
                    Text("Annuler", color = Color.White)
                }
            }
        )
    }

    // ANALYTICAL SDPU DETAIL AND ROW METADATA EDIT DIALOG
    if (activeEditingLine != null) {
        val line = activeEditingLine!!
        var editedType by remember { mutableStateOf(line.type) }
        var editedQtyStr by remember { mutableStateOf(line.quantity.toString()) }
        var editedPuStr by remember { mutableStateOf(line.unitPrice.toString()) }
        var isManualPu by remember { mutableStateOf(false) }

        val matchingSdp = viewModel.catalog.find { it.id == line.code }
        val resourceBreakdown = remember(line.code, activeProject?.coefK, activeProject?.cimentPriceHtg, activeProject?.sablePriceHtg, activeProject?.gravierPriceHtg, activeProject?.acierPriceHtg, activeProject?.bloc20PriceHtg, activeProject?.bloc15PriceHtg, activeProject?.maconRateHtg, activeProject?.manoeuvreRateHtg) {
            matchingSdp?.let { viewModel.getSdpBreakdown(it, rate) } ?: emptyList()
        }
        val computedDryCost = resourceBreakdown.sumOf { it.totalHtg }
        val currentCoefK = activeProject?.coefK ?: 1.35
        val computedPu = computedDryCost * currentCoefK

        LaunchedEffect(computedPu, isManualPu) {
            if (!isManualPu && computedPu > 0.0) {
                editedPuStr = Math.round(computedPu).toString()
            }
        }

        AlertDialog(
            onDismissRequest = { activeEditingLine = null },
            containerColor = Color(0xFF13161D),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Build, contentDescription = null, tint = Color(0xFF4ECDC4))
                    Text("SDPU & Édition – Code ${line.code}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("📋 DESCRIPTION & MÉTRÉ", color = Color(0xFFFFB627), fontWeight = FontWeight.Bold, fontSize = 11.sp)

                    OutlinedTextField(
                        value = editedType,
                        onValueChange = { editedType = it },
                        label = { Text("Désignation de l'Ouvrage", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = editedQtyStr,
                            onValueChange = { editedQtyStr = it },
                            label = { Text("Quantité (${line.unit})", color = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = editedPuStr,
                            onValueChange = { editedPuStr = it },
                            label = { Text("Prix Unitaire (G.)", color = Color.Gray) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            enabled = isManualPu,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1B202D), RoundedCornerShape(4.dp))
                            .padding(8.dp)
                    ) {
                        RadioButton(
                            selected = !isManualPu,
                            onClick = { isManualPu = false },
                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF4ECDC4))
                        )
                        Column(modifier = Modifier.weight(1f).clickable { isManualPu = false }) {
                            Text("Calcul SDPU Automatique", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text("Prix calculé selon le sous-détail de la zone", color = Color.LightGray, fontSize = 9.sp)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1B202D), RoundedCornerShape(4.dp))
                            .padding(8.dp)
                    ) {
                        RadioButton(
                            selected = isManualPu,
                            onClick = { isManualPu = true },
                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF4ECDC4))
                        )
                        Column(modifier = Modifier.weight(1f).clickable { isManualPu = true }) {
                            Text("Prix de variante libre (Ajusté)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text("Saisie directe pour complexité ou prix négocié", color = Color.LightGray, fontSize = 9.sp)
                        }
                    }

                    if (matchingSdp != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("🏗️ SOUS-DÉTAIL DE PRIX UNITAIRE (SDPU)", color = Color(0xFF4ECDC4), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF0D0F14)),
                            border = BorderStroke(0.5.dp, Color.Gray.copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Composant du Prix", color = Color.Gray, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.weight(1.5f))
                                    Text("Rendement", color = Color.Gray, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.weight(0.7f), textAlign = TextAlign.End)
                                    Text("PU base", color = Color.Gray, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
                                    Text("Total G.", color = Color.Gray, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                                }
                                Divider(color = Color.DarkGray, modifier = Modifier.padding(vertical = 2.dp))

                                resourceBreakdown.forEach { r ->
                                    val resourceCost = r.totalHtg
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Text(r.designation, color = Color.White, fontSize = 9.5.sp, modifier = Modifier.weight(1.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${String.format("%.3f", r.quantity)} ${r.unit}", color = Color.LightGray, fontSize = 9.sp, modifier = Modifier.weight(0.7f), textAlign = TextAlign.End)
                                        Text("${String.format("%.0f", r.unitPriceHtg)} G.", color = Color.LightGray, fontSize = 9.sp, modifier = Modifier.weight(0.8f), textAlign = TextAlign.End)
                                        Text("${String.format("%.1f", resourceCost)} G.", color = Color(0xFFFFE66D), fontSize = 9.5.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                                    }
                                }

                                Divider(color = Color.DarkGray, modifier = Modifier.padding(vertical = 4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Coût Sec Estimé (HT)", color = Color.LightGray, fontSize = 10.sp)
                                    Text("${String.format("%.2f", computedDryCost)} G.", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("K de structure (FG bénéfices)", color = Color.LightGray, fontSize = 10.sp)
                                    Text(String.format("%.2f", currentCoefK), color = Color.White, fontSize = 10.sp)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Prix Devis Calculé", color = Color(0xFF4ECDC4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text("${String.format("%.2f", computedPu)} G.", color = Color(0xFF4ECDC4), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Text("💡 Cette activité a été créée manuellement. L'Ingénieur peut saisir directement son Prix Unitaire.", color = Color.Gray, fontSize = 10.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val finalQty = editedQtyStr.toDoubleOrNull() ?: 0.0
                        val finalPu = editedPuStr.toDoubleOrNull() ?: 0.0
                        val updated = line.copy(
                            type = editedType,
                            quantity = finalQty,
                            unitPrice = finalPu,
                            totalHtg = finalQty * finalPu
                        )
                        viewModel.updateMasseLine(updated)
                        activeEditingLine = null
                        Toast.makeText(context, "Poste de devis enregistré !", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text("Enregistrer", color = Color(0xFF4ECDC4), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeEditingLine = null }) {
                    Text("Annuler", color = Color.White)
                }
            }
        )
    }
}

@Composable
fun CollapsibleLotHeader(
    title: String,
    totalHT: Double,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .background(Color(0xFF1B202D), RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = if (expanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFF4ECDC4),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        Text(
            text = formatHTG(totalHT),
            color = Color(0xFF4ECDC4),
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}

fun getDisciplineLabel(id: String): String {
    return when (id) {
        "bat" -> "Bâtiment"
        "routes" -> "Route"
        "ponts" -> "Pont"
        "hydro" -> "Hydraulique"
        "aero" -> "Aéroport"
        "elecmec" -> "Élec/Méc"
        else -> id.uppercase(Locale.ROOT)
    }
}

fun getSubDisciplineLabel(disciplineId: String, subKey: String): String {
    val subs = when (disciplineId) {
        "bat", "" -> listOf("soussol" to "Sous-sol", "fond" to "Fondations", "struct" to "Structure", "macon" to "Maçonnerie", "plancher" to "Planchers", "parquet" to "Sol", "toiture" to "Toiture", "enduits" to "Enduits", "menuiserie" to "Menuiseries", "elec" to "Électricité", "plomb" to "Plomberie", "peinture" to "Peinture") +
                listOf("terre" to "Terrassements", "forme" to "Couche de forme", "base" to "Couche de base", "bitu" to "Bitumineux", "beton" to "Béton/Chaussée", "assain" to "Assainissement", "signal" to "Signalisation", "rural" to "HIMO / Rural") +
                listOf("install" to "Installation ch.", "piles" to "Piles & Culées", "tablier" to "Tablier Béton", "hourdis" to "Hourdis / Dalots", "equip" to "Équipements", "chaussee" to "Chaussée ouvrage") +
                listOf("aep" to "Adduction AEP", "irrig" to "Irrigation", "pluvial" to "Drainage pluvial", "barrage" to "Retenue/Barrage", "forage" to "Forage & Puits", "station" to "Station traitement") +
                listOf("piste" to "Piste & Taxiway", "aire" to "Aire stationnement", "bali" to "Balisage ICAO", "terminal" to "Terminal", "drainage" to "Drainage piste", "cloture" to "Clôture") +
                listOf("hta" to "HTA / Transfo", "bt" to "Distribution BT", "gen" to "Groupe élec.", "solar" to "Solaire PV", "pompe" to "Pompes", "clim" to "Climatisation", "telecom" to "Télécom")
        else -> emptyList()
    }
    val matched = subs.find { it.first == subKey }?.second
    if (matched != null) return matched
    
    // Fallback search across all definitions if discipline mismatched or empty
    val allSubs = listOf(
        "soussol" to "Sous-sol", "fond" to "Fondations", "struct" to "Structure", "macon" to "Maçonnerie", 
        "plancher" to "Planchers", "parquet" to "Sol", "toiture" to "Toiture", "enduits" to "Enduits", 
        "menuiserie" to "Menuiseries", "elec" to "Électricité", "plomb" to "Plomberie", "peinture" to "Peinture",
        "terre" to "Terrassements", "forme" to "Couche de forme", "base" to "Couche de base", "bitu" to "Bitumineux", 
        "beton" to "Béton/Chaussée", "assain" to "Assainissement", "signal" to "Signalisation", "rural" to "HIMO / Rural",
        "install" to "Installation ch.", "piles" to "Piles & Culées", "tablier" to "Tablier Béton", "hourdis" to "Hourdis / Dalots", 
        "equip" to "Équipements", "chaussee" to "Chaussée ouvrage", "aep" to "Adduction AEP", "irrig" to "Irrigation", 
        "pluvial" to "Drainage pluvial", "barrage" to "Retenue/Barrage", "forage" to "Forage & Puits", "station" to "Station traitement",
        "piste" to "Piste & Taxiway", "aire" to "Aire de stationnement", "bali" to "Balisage ICAO", "terminal" to "Terminal", 
        "drainage" to "Drainage piste", "cloture" to "Clôture", "hta" to "HTA / Transfo", "bt" to "Distribution BT", 
        "gen" to "Groupe élec.", "solar" to "Solaire PV", "pompe" to "Pompes", "clim" to "Climatisation", "telecom" to "Télécom"
    )
    return allSubs.find { it.first == subKey }?.second ?: subKey.replaceFirstChar { it.uppercase() }
}

@Composable
fun DevisRowCard(
    line: MasseLine,
    rate: Double,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0D0F14), RoundedCornerShape(4.dp))
            .border(0.5.dp, Color.Gray.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
            .clickable { onEdit() }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = line.code.ifBlank { "Métré" },
                    color = Color(0xFF4ECDC4),
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.background(Color(0xFF13161D), RoundedCornerShape(2.dp)).padding(horizontal = 4.dp, vertical = 1.dp)
                )
                // Discipline tag
                val discLabel = getDisciplineLabel(line.discipline)
                val subLabel = getSubDisciplineLabel(line.discipline, line.subDiscipline)
                Text(
                    text = "$discLabel › $subLabel",
                    color = Color(0xFFFFB627),
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    modifier = Modifier.background(Color(0xFF1F2432), RoundedCornerShape(2.dp)).padding(horizontal = 4.dp, vertical = 1.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "${line.zone} · ${line.location}",
                    color = Color.LightGray,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = line.type,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Color.White
            )
            Text(
                text = "Formule calcul : ${line.formulaText}",
                color = Color.Gray,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
            if (line.steelWeightKg > 0.0) {
                Text(
                    text = "⚙️ Armatures : +${String.format("%.1f", line.steelWeightKg)} kg d'Acier HA",
                    color = Color(0xFFFF9F1C),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (line.note.isNotBlank()) {
                Text(
                    text = "✎ Note : ${line.note}",
                    color = Color.Gray,
                    fontSize = 9.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${String.format(Locale.US, "%,.2f", line.quantity)} ${line.unit}",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "PU: ${String.format(Locale.US, "%,.0f", line.unitPrice)} G.",
                color = Color.LightGray,
                fontSize = 9.sp
            )
            Text(
                text = formatHTG(line.totalHtg),
                color = Color(0xFFFFE66D),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        IconButton(
            onClick = onEdit,
            modifier = Modifier.size(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Modifier",
                tint = Color(0xFF4ECDC4),
                modifier = Modifier.size(14.dp)
            )
        }

        Spacer(modifier = Modifier.width(2.dp))

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Supprimer",
                tint = Color.Red.copy(alpha = 0.7f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

// Planification Rationnelle des Approvisionnements
@Composable
fun ApprovisionnementScreen(
    viewModel: MetroViewModel,
    lines: List<MasseLine>,
    activeProject: Project?
) {
    val context = LocalContext.current
    val clipManager = androidx.compose.ui.platform.LocalClipboardManager.current
    val rate = activeProject?.usdRate ?: 132.0

    val procurementList = viewModel.getMaterialProcurementReport(lines)
    val totalProcurementCost = procurementList.sumOf { it.totalPriceHtg }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("🚚 Plan de Sourcing & Approvisionnement", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
                Text(
                    text = "Dosages et cubages calculés pour ${activeProject?.name}",
                    color = Color.Gray,
                    fontSize = 11.sp
                )
            }

            Button(
                onClick = {
                    val formattedChecklist = StringBuilder()
                    formattedChecklist.append("======== BON D'ACCORD DE COMMANDE / APPROVISIONNEMENT ========\n")
                    formattedChecklist.append("PROJET : ${activeProject?.name}\n")
                    formattedChecklist.append("COMPOSANTS REQUIS (Ratios Standards BTP) :\n\n")
                    procurementList.forEach { item ->
                        if (item.quantity > 0.0) {
                            formattedChecklist.append("- ${item.name} : ${String.format(Locale.US, "%,.2f", item.quantity)} ${item.unit} (PU : ${String.format(Locale.US, "%,.0f", item.unitPriceHtg)} HTG) -> Total : ${String.format(Locale.US, "%,.0f", item.totalPriceHtg)} HTG\n")
                        }
                    }
                    formattedChecklist.append("\nESTIMATION BRUTE TOTALE FOURNISSEURS : ${String.format(Locale.US, "%,.2f", totalProcurementCost)} HTG (≈ ${String.format(Locale.US, "%,.2f", totalProcurementCost / rate)} USD)\n")
                    formattedChecklist.append("===============================================================")
                    
                    clipManager.setText(androidx.compose.ui.text.AnnotatedString(formattedChecklist.toString()))
                    Toast.makeText(context, "Bon d'approvisionnement copié au presse-papiers !", Toast.LENGTH_LONG).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4ECDC4)),
                shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copier Bon", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Top Procurement summary analysis card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF13161D)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, Color(0xFF4ECDC4).copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("COÛT TOTAL ESTIMÉ DES ACHATS DIRECTS DE MATÉRIAUX", color = Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(formatHTG(totalProcurementCost), color = Color(0xFFFFB627), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("≈ ${String.format("%,.2f", totalProcurementCost / rate)} USD", color = Color.LightGray, fontSize = 12.sp)
                    Text("Ne comprend pas la marge commerciale (K)", color = Color.Gray, fontSize = 9.sp)
                }
            }
        }

        // Checklist of Materials
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF13161D)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            val validProcurement = procurementList.filter { it.quantity > 0.0 }
            if (validProcurement.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("⚠️ Aucun matériau mesurable détecté.", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Veuillez d'abord saisir des métrés dans un module (Bâtiment, Routes, etc.) !", color = Color.Gray, fontSize = 10.sp, textAlign = TextAlign.Center)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("📦 LISTE D'ACHATS QUANTIFIÉE (AVEC PRIX CHANTIER)", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    items(validProcurement) { mat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF0D0F14), RoundedCornerShape(4.dp))
                                .border(0.5.dp, Color.Gray.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1.2f)) {
                                Text(mat.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${String.format("%,.1f", mat.quantity)} ${mat.unit}",
                                        color = Color(0xFF4ECDC4),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    )
                                    Text("·", color = Color.Gray)
                                    Text("PU: ${String.format("%,.0f", mat.unitPriceHtg)} G.", color = Color.Gray, fontSize = 9.sp)
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatHTG(mat.totalPriceHtg), color = Color(0xFFFFE66D), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("≈ ${String.format("%,.1f", mat.totalPriceHtg / rate)} $", color = Color.Gray, fontSize = 9.sp)
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(10.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0x1F2E3548)),
                            border = BorderStroke(1.dp, Color.DarkGray)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("📝 Méthodologie et Formules de Recette (LNBTP) :", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                Text("• Béton de Structure : Dosé à 350 kg/m³ standard. Utilise 8,24 sacs de ciment de 42.5kg, 400L de sable, et 800L de gravier par m³ de béton coulé.", color = Color.Gray, fontSize = 9.sp)
                                Text("• Maçonnerie de Blocs (20cm et 15cm) : Compte 12,5 blocs par m² de façade. Le mortier d'assemblage consomme 15 à 20 sacs de ciment pour 100 m² de maçonnerie.", color = Color.Gray, fontSize = 9.sp)
                                Text("• Aciers HA (Armature/Ferraillage) : Agrégation directe des diamètres entrés dans le sous-système de calcul de ferraillage de l'application.", color = Color.Gray, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// Standard full SDPU master catalog browser
@Composable
fun SdpCatalogScreen(viewModel: MetroViewModel, activeProject: Project?) {
    var activeTab by remember { mutableStateOf(0) } // 0: Catalogue, 1: Grille Ressources, 2: Créer SDPU
    val context = LocalContext.current
    val rate = activeProject?.usdRate ?: 132.0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column {
            Text("📚 Bibliothèque des Sous-Détails de Prix Unitaires (SDPU)", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 16.sp)
            Text("Estimez les coûts et configurez votre base d'achats pour chantiers en Haïti.", color = Color.Gray, fontSize = 11.sp)
        }

        // Professional Tab Bar
        TabRow(
            selectedTabIndex = activeTab,
            containerColor = Color(0xFF13161D),
            contentColor = Color(0xFF4ECDC4)
        ) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("Postes SDPU", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text("Base Ressources", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = { Text("+ Créer SDPU", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            )
        }

        when (activeTab) {
            0 -> {
                // CATALOG TABS
                var query by remember { mutableStateOf("") }
                var catSelected by remember { mutableStateOf("") }

                val filteredList = viewModel.catalog.filter { sdp ->
                    (sdp.id.contains(query, ignoreCase = true) || sdp.designation.contains(query, ignoreCase = true)) &&
                            (catSelected.isEmpty() || sdp.cat == catSelected)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Saisissez un mot de recherche...", color = Color.Gray, fontSize = 12.sp) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                        textStyle = LocalTextStyle.current.copy(fontSize = 11.sp),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )

                    Box(modifier = Modifier.weight(0.7f)) {
                        var expandedCat by remember { mutableStateOf(false) }
                        Button(
                            onClick = { expandedCat = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF13161D)),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (catSelected.isEmpty()) "Tous les lots" else "Lot $catSelected", fontSize = 11.sp)
                        }

                        DropdownMenu(expanded = expandedCat, onDismissRequest = { expandedCat = false }) {
                            DropdownMenuItem(text = { Text("Toutes catégories") }, onClick = { catSelected = ""; expandedCat = false })
                            listOf("I", "II", "III", "IV", "V", "V1", "VI", "VII", "VIII", "IX", "STR", "ROU", "PON", "HYD", "AER", "EMC", "X").forEach { c ->
                                DropdownMenuItem(text = { Text("Lot $c") }, onClick = { catSelected = c; expandedCat = false })
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredList) { sdp ->
                        var detailsOpen by remember { mutableStateOf(false) }
                        val customPriceHtg = viewModel.getSdpItemPriceHtg(sdp, rate)
                        val defaultPriceHtg = sdp.priceUsd * rate

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { detailsOpen = !detailsOpen },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF13161D)),
                            border = BorderStroke(1.dp, Color(0xFF2E3548))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "[${sdp.id}] ${sdp.designation}",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%,.0f", customPriceHtg)} HTG",
                                        color = Color(0xFF4ECDC4),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Unité: per ${sdp.unit} · Réf: ${sdp.normRef}", color = Color.Gray, fontSize = 10.sp)
                                    Text("Estimé Sec: ${String.format(Locale.US, "%,.1f", defaultPriceHtg)} HTG", color = Color.LightGray, fontSize = 10.sp)
                                }

                                if (detailsOpen) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Divider(color = Color(0xFF2E3548))
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "Décomposition Analytique du SDPU (pour 1 ${sdp.unit.uppercase(Locale.ROOT)}) :",
                                        color = Color(0xFF4ECDC4),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )

                                    val resources = viewModel.getSdpBreakdown(sdp, rate)
                                    var sumDryLabor = 0.0
                                    var sumDryMaterial = 0.0
                                    var sumDryEquip = 0.0

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF1B202E), RoundedCornerShape(4.dp))
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // Header Row
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Ressource / Composant", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.8f))
                                            Text("Qté", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.5f))
                                            Text("P.U. HTG", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.8f))
                                            Text("Total HTG", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                                        }
                                        Divider(color = Color.DarkGray, thickness = 0.5.dp)

                                        resources.forEach { res ->
                                            if (res.category.contains("œuvre")) sumDryLabor += res.totalHtg
                                            else if (res.category.contains("tériaux")) sumDryMaterial += res.totalHtg
                                            else sumDryEquip += res.totalHtg

                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1.8f)) {
                                                    Text(res.designation, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
                                                    Text(res.category, color = Color.LightGray, fontSize = 8.sp)
                                                }
                                                Text(String.format(Locale.US, "%.2f", res.quantity) + " " + res.unit, color = Color.LightGray, fontSize = 9.sp, modifier = Modifier.weight(0.5f))
                                                Text(String.format(Locale.US, "%,.0f", res.unitPriceHtg) + " HT", color = Color.LightGray, fontSize = 9.sp, modifier = Modifier.weight(0.8f))
                                                Text(String.format(Locale.US, "%,.0f", res.totalHtg) + " HTG", color = Color(0xFFFFB627), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                                            }
                                        }

                                        val dryTotal = sumDryLabor + sumDryMaterial + sumDryEquip
                                        val kCoeff = viewModel.coefK.value
                                        val finalSdpTotal = dryTotal * kCoeff

                                        Divider(color = Color.DarkGray, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))

                                        // Summary elements
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Coût Sec Total (Sans K) :", color = Color.LightGray, fontSize = 9.sp)
                                            Text(String.format(Locale.US, "%,.0f", dryTotal) + " HTG", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Répartition (MO / MAT / MATÉRU) :", color = Color.Gray, fontSize = 8.sp)
                                            Text(
                                                text = String.format(Locale.US, "%,.0f", sumDryLabor) + " | " + String.format(Locale.US, "%,.0f", sumDryMaterial) + " | " + String.format(Locale.US, "%,.0f", sumDryEquip) + " HTG",
                                                color = Color.LightGray,
                                                fontSize = 8.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Coefficient de Vente K :", color = Color.LightGray, fontSize = 9.sp)
                                            Text("× " + String.format(Locale.US, "%.2f", kCoeff), color = Color(0xFF4ECDC4), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("PRIX DE VENTE UNITAIRE APPLIQUÉ :", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            Text(String.format(Locale.US, "%,.0f", finalSdpTotal) + " HTG", color = Color(0xFF4ECDC4), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        horizontalArrangement = Arrangement.End,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = {
                                                viewModel.applySdpItem(sdp, activeProject)
                                                Toast.makeText(context, "Poste ${sdp.id} injecté dans la saisie !", Toast.LENGTH_SHORT).show()
                                                viewModel.navigateTo("home")
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4ECDC4)),
                                            shape = RoundedCornerShape(4.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text("Injecter dans la Saisie", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // EDITABLE BASE RESOURCE RATES IN HTG
                val ciment by viewModel.cimentPriceHtg.collectAsStateWithLifecycle()
                val sable by viewModel.sablePriceHtg.collectAsStateWithLifecycle()
                val gravier by viewModel.gravierPriceHtg.collectAsStateWithLifecycle()
                val acier by viewModel.acierPriceHtg.collectAsStateWithLifecycle()
                val bloc20 by viewModel.bloc20PriceHtg.collectAsStateWithLifecycle()
                val bloc15 by viewModel.bloc15PriceHtg.collectAsStateWithLifecycle()
                val macon by viewModel.maconRateHtg.collectAsStateWithLifecycle()
                val manoeuvre by viewModel.manoeuvreRateHtg.collectAsStateWithLifecycle()
                val multiplierK by viewModel.coefK.collectAsStateWithLifecycle()

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1B202D))) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("📈 Coefficient de Vente Général K", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Ce coefficient multiplie le coût sec brut (Main-d'oeuvre + Matériaux) pour couvrir les Frais Généraux (FG), aléas et bénéfices du bordereau.", color = Color.Gray, fontSize = 10.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Slider(
                                        value = multiplierK.toFloat(),
                                        onValueChange = { viewModel.coefK.value = it.toDouble() },
                                        valueRange = 1.0f..2.0f,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(text = "K = ${String.format("%.2f", multiplierK)}", color = Color(0xFF4ECDC4), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                        }
                    }

                    item {
                        Text("🧱 Matériaux d'Infrastructures (BPU de Base)", color = Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    item {
                        ResourceInputCard(title = "Ciment Portland Gris I (Sac 42.5kg)", value = ciment, onValueChange = { viewModel.cimentPriceHtg.value = it }, unitLabel = "HTG / sac")
                        Spacer(modifier = Modifier.height(4.dp))
                        ResourceInputCard(title = "Sable de rivière brut", value = sable, onValueChange = { viewModel.sablePriceHtg.value = it }, unitLabel = "HTG / m³")
                        Spacer(modifier = Modifier.height(4.dp))
                        ResourceInputCard(title = "Gravier consolidé 1/2 calibré", value = gravier, onValueChange = { viewModel.gravierPriceHtg.value = it }, unitLabel = "HTG / m³")
                        Spacer(modifier = Modifier.height(4.dp))
                        ResourceInputCard(title = "Acier HA (FeE500)", value = acier, onValueChange = { viewModel.acierPriceHtg.value = it }, unitLabel = "HTG / kg")
                        Spacer(modifier = Modifier.height(4.dp))
                        ResourceInputCard(title = "Blocs Béton Creux de 20cm vibré", value = bloc20, onValueChange = { viewModel.bloc20PriceHtg.value = it }, unitLabel = "HTG / pièce")
                        Spacer(modifier = Modifier.height(4.dp))
                        ResourceInputCard(title = "Blocs Béton Creux de 15cm vibré", value = bloc15, onValueChange = { viewModel.bloc15PriceHtg.value = it }, unitLabel = "HTG / pièce")
                    }

                    item {
                        Text("👷 Main-d'œuvre & Ouvriers de Chantier", color = Color.LightGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    item {
                        ResourceInputCard(title = "Maçon professionnel qualifié", value = macon, onValueChange = { viewModel.maconRateHtg.value = it }, unitLabel = "HTG / heure")
                        Spacer(modifier = Modifier.height(4.dp))
                        ResourceInputCard(title = "Manœuvre / Aide-maçon (HIMO)", value = manoeuvre, onValueChange = { viewModel.manoeuvreRateHtg.value = it }, unitLabel = "HTG / heure")
                    }
                }
            }

            2 -> {
                // CREATE SPECIAL CUSTOM SDPU FORM
                var newId by remember { mutableStateOf("") }
                var newCat by remember { mutableStateOf("V") }
                var newDesig by remember { mutableStateOf("") }
                var newUnit by remember { mutableStateOf("m²") }
                var newPriceUsd by remember { mutableStateOf("") }
                var newMo by remember { mutableStateOf("30") }
                var newMat by remember { mutableStateOf("50") }
                var newEq by remember { mutableStateOf("20") }
                var newRef by remember { mutableStateOf("Réglementation CNBH") }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text("⚙️ Formulaire de Création Custom d'un Sous-Détail de Prix", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newId,
                                onValueChange = { newId = it },
                                label = { Text("Code (ex: V.10)", fontSize = 11.sp) },
                                textStyle = LocalTextStyle.current.copy(fontSize = 11.sp),
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newCat,
                                onValueChange = { newCat = it },
                                label = { Text("Section (ex: V)", fontSize = 11.sp) },
                                textStyle = LocalTextStyle.current.copy(fontSize = 11.sp),
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = newDesig,
                            onValueChange = { newDesig = it },
                            label = { Text("Désignation de l'ouvrage", fontSize = 11.sp) },
                            textStyle = LocalTextStyle.current.copy(fontSize = 11.sp),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newUnit,
                                onValueChange = { newUnit = it },
                                label = { Text("Unité de Métré (ml, m², m³, pce)", fontSize = 11.sp) },
                                textStyle = LocalTextStyle.current.copy(fontSize = 11.sp),
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newPriceUsd,
                                onValueChange = { newPriceUsd = it },
                                label = { Text("Coût Sec de Référence (USD)", fontSize = 11.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = LocalTextStyle.current.copy(fontSize = 11.sp),
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Text("📊 Répartition de Coût (%) - Somme doit égaler 100", color = Color.LightGray, fontSize = 11.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = newMo,
                                onValueChange = { newMo = it },
                                label = { Text("MO %", fontSize = 10.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = LocalTextStyle.current.copy(fontSize = 10.sp),
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newMat,
                                onValueChange = { newMat = it },
                                label = { Text("Matériaux %", fontSize = 10.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = LocalTextStyle.current.copy(fontSize = 10.sp),
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newEq,
                                onValueChange = { newEq = it },
                                label = { Text("Matériel %", fontSize = 10.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = LocalTextStyle.current.copy(fontSize = 10.sp),
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = newRef,
                            onValueChange = { newRef = it },
                            label = { Text("Norme ou Référence d'évaluation (FIDIC, CNBH)", fontSize = 11.sp) },
                            textStyle = LocalTextStyle.current.copy(fontSize = 11.sp),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        Button(
                            onClick = {
                                val costSec = newPriceUsd.toDoubleOrNull() ?: 0.0
                                val moP = newMo.toIntOrNull() ?: 30
                                val matP = newMat.toIntOrNull() ?: 50
                                val eqP = newEq.toIntOrNull() ?: 20
                                
                                if (newId.isBlank() || newDesig.isBlank()) {
                                    Toast.makeText(context, "Erreur: Renseignez le Code et la Désignation", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                
                                if (moP + matP + eqP != 100) {
                                    Toast.makeText(context, "Avertissement: Les pourcentages Mo+Mat+Eq n'égalent pas 100. (Actuel: ${moP+matP+eqP}%)", Toast.LENGTH_LONG).show()
                                }

                                viewModel.addCustomSdpItem(
                                    id = newId,
                                    cat = newCat,
                                    designation = newDesig,
                                    unit = newUnit,
                                    priceUsd = costSec,
                                    mo = moP,
                                    mat = matP,
                                    eq = eqP,
                                    ref = newRef
                                )
                                Toast.makeText(context, "Nouveau SDPU $newId enregistré !", Toast.LENGTH_SHORT).show()
                                activeTab = 0 // return to catalog
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4ECDC4)),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Enregistrer le poste dans la Bibliothèque", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResourceInputCard(
    title: String,
    value: Double,
    onValueChange: (Double) -> Unit,
    unitLabel: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF13161D), RoundedCornerShape(4.dp))
            .border(0.5.dp, Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1.2f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
            Text(unitLabel, color = Color.Gray, fontSize = 9.sp)
        }

        OutlinedTextField(
            value = if (value == 0.0) "" else value.toString(),
            onValueChange = { onValueChange(it.toDoubleOrNull() ?: 0.0) },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = Color(0xFF4ECDC4)),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = LocalTextStyle.current.copy(fontSize = 11.sp, textAlign = TextAlign.End),
            modifier = Modifier.weight(0.8f).height(46.dp),
            singleLine = true
        )
    }
}

// Analytics and dynamic chart render (SVG equivalent drawings in Canvas or simple structured layouts)
@Composable
fun DashboardScreen(
    viewModel: MetroViewModel,
    lines: List<MasseLine>,
    activeProject: Project?
) {
    val rate = activeProject?.usdRate ?: 132.0
    val totalHtg = lines.sumOf { it.totalHtg }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text("📊 Dashboard Analytique des Travaux", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 18.sp)
            Text("Synthèse et répartition du budget par lot et par discipline de génie civil.", color = Color.Gray, fontSize = 12.sp)
        }

        // Cards representation of statistics
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF13161D)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CUMUL CONSOLIDÉ DE L'ESTIMATION", color = Color.LightGray, fontSize = 11.sp)
                Text(
                    text = formatHTG(totalHtg),
                    color = Color(0xFFFFE66D),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp
                )
                Text(
                    text = "≈ ${String.format("%,.2f", totalHtg / rate)} USD  ·  1 USD = $rate HTG (Next BTP change officiel)",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }

        // Progressive Bar representing each discipline percentage
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF13161D)),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("RÉPARTITION ANALYTIQUE DES COÛTS", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)

                val trades = listOf(
                    Triple("bat", "🏠 Bâtiment", Color(0xFF4ECDC4)),
                    Triple("routes", "🛣 Routes & Voiries", Color(0xFFEF4444)),
                    Triple("ponts", "🌉 Ponts & Art", Color(0xFF06B6D4)),
                    Triple("hydro", "💧 Hydraulique", Color(0xFF3B82F6)),
                    Triple("aero", "✈ Aéroportuaire", Color(0xFF8B5CF6)),
                    Triple("elecmec", "⚙ Électromécanique", Color(0xFFF59E0B))
                )

                trades.forEach { (id, label, color) ->
                    val sum = lines.filter { it.discipline == id }.sumOf { it.totalHtg }
                    val percent = if (totalHtg > 0.0) sum / totalHtg else 0.0

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(label, color = Color.White, fontSize = 12.sp)
                            Text("${String.format("%.1f", percent * 100)}% (${formatHTG(sum)})", color = Color.LightGray, fontSize = 11.sp)
                        }

                        // Custom linear progress bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .background(Color.DarkGray, RoundedCornerShape(4.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = percent.toFloat().coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(color, RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

// Secondary helper for currency formatting
fun formatHTG(value: Double): String {
    return if (value >= 1_000_000.0) {
        String.format(Locale.US, "%,.2f M HTG", value / 1_000_000.0)
    } else {
        String.format(Locale.US, "%,.0f HTG", value)
    }
}
