package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.db.AppDatabase
import com.example.db.MasseLine
import com.example.db.Project
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

// Sub-line dimensions model
data class SubLineInput(
    val nb: Double = 1.0,
    val d1: Double = 0.0,
    val d2: Double = 0.0,
    val d3: Double = 0.0,
    val ded: Double = 0.0
)

// Reinforcing steel bar dimensions model (ACI 318-19)
data class SteelRowInput(
    val diameter: Int = 12, // 6, 8, 10, 12, 14, 16, 20, 25, 32 mm
    val count: Int = 4,
    val length: Double = 3.0
)

// Standard SDPU Suggesion Model
data class SdpItem(
    val id: String,
    val cat: String,
    val designation: String,
    val unit: String,
    val priceUsd: Double,
    val moPercent: Int,
    val matPercent: Int,
    val equipPercent: Int,
    val normRef: String
)

// Detailed resources breakdown/sous-detail model
data class SdpResourceBreakdown(
    val category: String, // "👷 Main-d'œuvre", "🧱 Matériaux", "🚛 Matériel & Transport"
    val designation: String,
    val quantity: Double,
    val unit: String,
    val unitPriceHtg: Double,
    val totalHtg: Double = quantity * unitPriceHtg
)

class MetroViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val projectDao = db.projectDao()
    private val lineDao = db.masseLineDao()

    // Caches the deleted line for the "Annuler (Undo)" feature
    private var lastDeletedLine: MasseLine? = null

    // Multi-projects state management
    val allProjects: StateFlow<List<Project>> = projectDao.getAllProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _currentProjectId = MutableStateFlow("")
    val currentProjectId: StateFlow<String> = _currentProjectId.asStateFlow()

    // Emits the currently active project
    val activeProject: StateFlow<Project?> = currentProjectId
        .flatMapLatest { id ->
            if (id.isEmpty()) {
                flowOf(null)
            } else {
                allProjects.map { list -> list.find { it.id == id } }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Emits all measurement lines belonging to the active project
    val currentLines: StateFlow<List<MasseLine>> = currentProjectId
        .flatMapLatest { id ->
            if (id.isEmpty()) flowOf(emptyList()) else lineDao.getLinesForProject(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active screen navigation logic
    private val _activeScreen = MutableStateFlow("home") // "home", "devis", "sdpu", "dashboard", "settings", or active discipline key
    val activeScreen: StateFlow<String> = _activeScreen.asStateFlow()

    private val _activeSubDiscipline = MutableStateFlow("soussol") // Active nested tab key
    val activeSubDiscipline: StateFlow<String> = _activeSubDiscipline.asStateFlow()

    // Saisie input states
    val inputType = MutableStateFlow("")
    val inputCode = MutableStateFlow("")
    val inputZone = MutableStateFlow("")
    val inputLocalisation = MutableStateFlow("")
    val inputNote = MutableStateFlow("")
    val inputUnit = MutableStateFlow("m²")
    val inputPuHtg = MutableStateFlow("")

    val formulaType = MutableStateFlow("L×l×h") // Formula selector state

    // Basic standard dimension fields
    val dimNb = MutableStateFlow("1")
    val dimD1 = MutableStateFlow("")
    val dimD2 = MutableStateFlow("")
    val dimD3 = MutableStateFlow("")
    val dimDed = MutableStateFlow("0")

    // Dynamic Multi-Line items
    val subLines = mutableStateListOf<SubLineInput>()

    // Reinforcing steel submodule state
    val isSteelModuleEnabled = MutableStateFlow(false)
    val steelRows = mutableStateListOf<SteelRowInput>()

    // Global filters and searching
    val devisSearchQuery = MutableStateFlow("")
    val devisSectionFilter = MutableStateFlow("")
    val devisSortColumn = MutableStateFlow("mht") // "code", "qty", "pu", "mht", "ttc"
    val devisSortDirection = MutableStateFlow(-1) // 1 = Asc, -1 = Desc
    val devisOnlyActive = MutableStateFlow(false)

    // Dynamic Base Resource Material and Labor Prices (HTG)
    val cimentPriceHtg = MutableStateFlow(1350.0)    // sac 42.5kg
    val sablePriceHtg = MutableStateFlow(3200.0)      // m³
    val gravierPriceHtg = MutableStateFlow(4500.0)    // m³
    val acierPriceHtg = MutableStateFlow(180.0)       // kg
    val bloc20PriceHtg = MutableStateFlow(120.0)      // morceau 20x20x40
    val bloc15PriceHtg = MutableStateFlow(95.0)       // morceau 15x20x40
    val maconRateHtg = MutableStateFlow(500.0)        // heure maçon
    val manoeuvreRateHtg = MutableStateFlow(250.0)    // heure manœuvre
    val coefK = MutableStateFlow(1.35)                // Coefficient de vente K (FG + bénéfices)

    // Custom SdpItems added by the user
    private val _customSdpItems = MutableStateFlow<List<SdpItem>>(emptyList())
    val customSdpItems: StateFlow<List<SdpItem>> = _customSdpItems.asStateFlow()

    // Standard static steel weight calculation ratios (weight in kg per meter)
    val steelWeights = mapOf(
        6 to 0.222,
        8 to 0.395,
        10 to 0.617,
        12 to 0.888,
        14 to 1.208,
        16 to 1.578,
        20 to 2.466,
        25 to 3.853,
        32 to 6.313
    )

    // Complete reference catalog of Caribbean pricing and regulations (SDPU Book)
    val defaultCatalog = listOf(
        SdpItem("I.1", "I", "Installation de chantier - clôture, base-vie, eau & élec provisoire", "forfait", 3500.0, 30, 50, 20, "FIDIC Red Book"),
        SdpItem("I.2", "I", "Nettoyage, implantation et nivellement terrain - chaux, piquets", "m²", 3.20, 60, 20, 20, "CNBH 2024"),
        SdpItem("II.1", "II", "Fouille manuelle en tranchées - terrain cl. II argileux (prof. 0-1.5m)", "m³", 18.0, 85, 5, 10, "Polyvert TU Jan 2025"),
        SdpItem("II.2", "II", "Fouille mécanique en tranchées - pelle rétrocaveuse 0.8m³ (0-2.5m)", "m³", 10.0, 15, 0, 85, "Polyvert TU Jan 2025"),
        SdpItem("II.3", "II", "Fouille manuelle puits - terrain calcaire dur, prof. 1.5-3m, blindée", "m³", 28.0, 80, 10, 10, "CNBH 2024"),
        SdpItem("III.1", "III", "Remblai compacté matériaux de fouille - couches 20cm, pilon", "m³", 10.0, 55, 0, 45, "Polyvert TU Jan 2025"),
        SdpItem("III.2", "III", "Remblai d'apport - grave naturelle sélectionnée 0/31.5 compactée OPM95%", "m³", 22.0, 20, 55, 25, "Polyvert TU Jan 2025"),
        SdpItem("IV.1", "IV", "Béton de propreté dosé à 150 kg/m³, épaisseur 7cm lissé", "m²", 8.70, 40, 55, 5, "CNBH 2024"),
        SdpItem("V.1", "V", "Semelle isolée BA - HA12, f'c=210 kg/cm² (3000 psi) coffré", "pce", 285.0, 35, 55, 10, "ACI 318-19"),
        SdpItem("V.2", "V", "Semelle filante BA 0.50x0.25m - HA10, épingles HA8, coulée", "ml", 68.0, 35, 55, 10, "ACI 318-19"),
        SdpItem("V.3", "V", "Poteau BA carré 30x30cm - 4HA12 + cadres HA8@15, h=3m", "pce", 320.0, 40, 50, 10, "ACI 318-19"),
        SdpItem("V.4", "V", "Voile BA épaisseur 20cm - HA10@20cm double nappe coffré", "m²", 110.0, 40, 50, 10, "ACI 318-19"),
        SdpItem("V.5", "V", "Dalle pleine BA épaisseur 15cm - HA10@15cm (2 sens)", "m²", 95.0, 35, 55, 10, "ACI 318-19"),
        SdpItem("V.6", "V", "Maçonnerie de blocs béton creux de 20cm vibré, mortier 1:4", "m²", 18.0, 55, 40, 5, "CNBH 2024"),
        SdpItem("V.7", "V", "Maçonnerie brique 18 alvéoles argile type IV, mortier 1:1:4", "m²", 22.0, 55, 40, 5, "CNBH 2024"),
        SdpItem("V.8", "V1", "Charpente bois traité acajou local / pin d'Haïti L<=5m", "m²", 28.0, 50, 45, 5, "CNBH 2024"),
        SdpItem("V.9", "V1", "Couverture tôle galvanisée ondulée N-26 posée", "m²", 16.0, 40, 55, 5, "CNBH 2024"),
        SdpItem("VI.1", "VI", "Enduit ciment lissé (gobetis + corps) mortier 1:4 (ép. 1.5cm)", "m²", 6.0, 60, 35, 5, "CNBH 2024"),
        SdpItem("VI.2", "VI", "Revêtement sol carrelage grès cérame 60x60, joint hydrofuge", "m²", 32.0, 35, 60, 5, "Polyvert Jan 2025"),
        SdpItem("VI.3", "VI", "Peinture façade acrylique extérieure 2 couches Premium antichoc", "m²", 7.50, 50, 45, 5, "CNBH 2024"),
        SdpItem("VI.4", "VI", "Porte intérieure acajou massif sculpté (style colonial)", "pce", 290.0, 25, 70, 5, "Polyvert Jan 2025"),
        SdpItem("VII.1", "VII", "Conduit PVC renforcé ø3/4\" posé en apparent, boîtes dérivation", "ml", 4.50, 55, 40, 5, "NEC 70 / NEC 2011"),
        SdpItem("VII.2", "VII", "Point lumineux encastré LED 12W, câbles, sortie interrupteur", "pce", 45.0, 40, 55, 5, "NEC 70"),
        SdpItem("VIII.1", "VIII", "Alimentation eau froide PVC-U ø1/2\" PN10 app., colliers, robinet", "ml", 6.80, 50, 45, 5, "CNBH 2024"),
        SdpItem("VIII.2", "VIII", "WC complet avec cuvette blanche double chasse éco 3/6L", "pce", 220.0, 35, 60, 5, "CNBH 2024"),
        SdpItem("IX.1", "IX", "Structure métallique légère - pannes IPE 140 assemblé", "m²", 45.0, 30, 60, 10, "Eurocode 3"),
        SdpItem("ROU.1", "ROU", "Terrassement routier mécanique - décapage terre ép. 20cm", "m²", 2.50, 10, 0, 90, "AASHTO Green Book"),
        SdpItem("ROU.2", "ROU", "Couche de roulement béton bitumineux dense BB 0/14 (ép. 6cm)", "m²", 38.0, 10, 55, 35, "SETRA"),
        SdpItem("PON.1", "PON", "Tablier pont dalle pleine béton armé f'c=280 kg/cm² posé", "m²", 520.0, 25, 60, 15, "AASHTO LRFD 9e"),
        SdpItem("HYD.1", "HYD", "Canal d'irrigation béton trapézoïdal - paroi 12cm armé", "ml", 320.0, 35, 55, 10, "OMS / ISO 4064"),
        SdpItem("AER.1", "AER", "Balisage de piste standard OACI - feux LED étanches", "pce", 850.0, 20, 70, 10, "OACI Annexe 14"),
        SdpItem("EMC.1", "EMC", "Transformateur HTA/BT 250 kVA - cellules SF6 incluses", "pce", 22000.0, 15, 80, 5, "IEC 60076"),
        SdpItem("EMC.2", "EMC", "Groupe électrogène diesel 100 kVA capoté insonorisé ATS", "pce", 14500.0, 12, 83, 5, "ISO 8528"),
        SdpItem("EMC.3", "EMC", "Kit solaire photovoltaïque 5 kWc - batteries lithium 10kWh", "pce", 7800.0, 15, 80, 5, "CEI 62109"),
        SdpItem("X.1", "X", "Ciment Portland gris type I (sac 42.5kg) Polyciment", "sac", 10.50, 5, 90, 5, "Polyvert TU Jan 2025"),
        SdpItem("X.2", "X", "Acier HA (FeE500) façonné et posé au kilo", "kg", 1.80, 35, 60, 5, "CNBH 2024")
    )

    val catalog: List<SdpItem> get() = defaultCatalog + _customSdpItems.value

    fun addCustomSdpItem(
        id: String,
        cat: String,
        designation: String,
        unit: String,
        priceUsd: Double,
        mo: Int,
        mat: Int,
        eq: Int,
        ref: String
    ) {
        val sdp = SdpItem(id, cat, designation, unit, priceUsd, mo, mat, eq, ref)
        _customSdpItems.value = _customSdpItems.value + sdp
    }

    // Secondary helper for dynamic material recipe calculation (Materials Dosage)
    data class MaterialEstimate(
        val name: String,
        val quantity: Double,
        val unit: String,
        val unitPriceHtg: Double,
        val totalPriceHtg: Double
    )

    fun getMaterialProcurementReport(lines: List<MasseLine>): List<MaterialEstimate> {
        var cementSacks = 0.0
        var sandM3 = 0.0
        var gravelM3 = 0.0
        var steelKg = 0.0
        var blocs20 = 0.0
        var blocs15 = 0.0
        var waterLiters = 0.0

        lines.forEach { line ->
            val codeUpper = line.code.uppercase(java.util.Locale.ROOT)
            val descLower = line.type.lowercase(java.util.Locale.ROOT)
            val subUpper = line.subDiscipline.uppercase(java.util.Locale.ROOT)
            val isConcrete = codeUpper.startsWith("V.") && (codeUpper == "V.1" || codeUpper == "V.2" || codeUpper == "V.3" || codeUpper == "V.4" || codeUpper == "V.5") ||
                    codeUpper == "PON.1" || codeUpper == "HYD.1" ||
                    descLower.contains("béton") || descLower.contains("concrete") || descLower.contains("semelle") || descLower.contains("poteau") || descLower.contains("dalle") || descLower.contains("tablier")

            val qty = line.quantity

            if (isConcrete) {
                // assume structural concrete 350 kg/m3 (8.24 sacks @ 42.5kg per m3)
                // sand 0.40 m3, gravel 0.80 m3, water 180L
                val vol = if (line.unit == "m³") qty else if (line.unit == "m²") qty * 0.15 else qty * 0.10 // fallback thickness
                cementSacks += vol * 8.24
                sandM3 += vol * 0.40
                gravelM3 += vol * 0.80
                waterLiters += vol * 180.0
            } else if (codeUpper == "IV.1" || descLower.contains("propreté")) {
                // beton de proprete 150 kg/m3 (3.53 sacks per m3)
                val vol = if (line.unit == "m³") qty else qty * 0.07 // 7cm thickness
                cementSacks += vol * 3.53
                sandM3 += vol * 0.40
                gravelM3 += vol * 0.80
                waterLiters += vol * 150.0
            } else if (codeUpper == "V.6" || descLower.contains("blocs de 20") || descLower.contains("bloc 20") || (descLower.contains("maçonnerie") && !descLower.contains("15") && !descLower.contains("brique"))) {
                // blocks of 20 - typically 12.5 pieces per m2
                // mortar: 0.2 bags cement, 0.04 m3 sand per m2
                val surf = if (line.unit == "m²") qty else qty * 3.0 // fallback
                blocs20 += surf * 12.5
                cementSacks += surf * 0.20
                sandM3 += surf * 0.04
                waterLiters += surf * 20.0
            } else if (codeUpper == "V.7" || descLower.contains("blocs de 15") || descLower.contains("bloc 15") || descLower.contains("brique")) {
                // blocks of 15
                // mortar: 0.15 bags cement, 0.03 m3 sand per m2
                val surf = if (line.unit == "m²") qty else qty * 3.0
                blocs15 += surf * 12.5
                cementSacks += surf * 0.15
                sandM3 += surf * 0.03
                waterLiters += surf * 18.0
            } else if (codeUpper == "VI.1" || descLower.contains("enduit") || descLower.contains("crepi") || descLower.contains("plâtre")) {
                // enduits mortier - 0.10 bags cement, 0.02 m3 sand per m2
                val surf = if (line.unit == "m²") qty else qty
                cementSacks += surf * 0.10
                sandM3 += surf * 0.02
                waterLiters += surf * 8.0
            }

            // steel accumulation (custom steel modules or static items)
            if (line.steelWeightKg > 0.0) {
                steelKg += line.steelWeightKg
            } else if (codeUpper == "X.2" || descLower.contains("acier") || descLower.contains("armature") || descLower.contains("fer")) {
                if (line.unit == "kg") {
                    steelKg += qty
                } else if (line.unit == "T" || line.unit == "tonne") {
                    steelKg += qty * 1000.0
                }
            }
        }

        return listOf(
            MaterialEstimate("Ciment Portland Gris Type I (Sacs de 42.5kg)", Math.ceil(cementSacks), "sacs", cimentPriceHtg.value, Math.ceil(cementSacks) * cimentPriceHtg.value),
            MaterialEstimate("Sable de rivière tamisé", sandM3, "m³", sablePriceHtg.value, sandM3 * sablePriceHtg.value),
            MaterialEstimate("Gravier de rivière 1/2 calibré", gravelM3, "m³", gravierPriceHtg.value, gravelM3 * gravierPriceHtg.value),
            MaterialEstimate("Ronds HA d'Acier de Construction (FeE500)", steelKg, "kg", acierPriceHtg.value, steelKg * acierPriceHtg.value),
            MaterialEstimate("Blocs creux en béton vibrés (20x20x40)", Math.ceil(blocs20), "pcs", bloc20PriceHtg.value, Math.ceil(blocs20) * bloc20PriceHtg.value),
            MaterialEstimate("Blocs creux en béton vibrés (15x20x40)", Math.ceil(blocs15), "pcs", bloc15PriceHtg.value, Math.ceil(blocs15) * bloc15PriceHtg.value),
            MaterialEstimate("Eau courante de gâchage", waterLiters, "L", 2.50, waterLiters * 2.50) // 2.5 HTG per Liter
        )
    }

    init {
        // Automatically check if a default project exists, otherwise generate it
        viewModelScope.launch {
            allProjects.collectLatest { list ->
                if (list.isEmpty()) {
                    createDefaultProject()
                } else if (_currentProjectId.value.isEmpty()) {
                    _currentProjectId.value = list.first().id
                }
            }
        }
        // Dynamically bind pricing state flows of active project
        viewModelScope.launch {
            activeProject.collectLatest { proj ->
                if (proj != null) {
                    coefK.value = proj.coefK
                    cimentPriceHtg.value = proj.cimentPriceHtg
                    sablePriceHtg.value = proj.sablePriceHtg
                    gravierPriceHtg.value = proj.gravierPriceHtg
                    acierPriceHtg.value = proj.acierPriceHtg
                    bloc20PriceHtg.value = proj.bloc20PriceHtg
                    bloc15PriceHtg.value = proj.bloc15PriceHtg
                    maconRateHtg.value = proj.maconRateHtg
                    manoeuvreRateHtg.value = proj.manoeuvreRateHtg
                }
            }
        }
        // Initialize dynamic lists
        resetSubLines()
        resetSteelRows()
    }

    fun getDisciplineAndSubForSdp(sdp: SdpItem): Pair<String, String> {
        return when (sdp.id) {
            "I.1", "I.2" -> Pair("bat", "soussol")
            "II.1", "II.2", "II.3" -> Pair("bat", "soussol")
            "III.1", "III.2" -> Pair("bat", "soussol")
            "IV.1" -> Pair("bat", "fond")
            "V.1", "V.2" -> Pair("bat", "fond")
            "V.3" -> Pair("bat", "struct")
            "V.4" -> Pair("bat", "struct")
            "V.5" -> Pair("bat", "plancher")
            "V.6", "V.7" -> Pair("bat", "macon")
            "V.8", "V.9" -> Pair("bat", "toiture")
            "VI.1" -> Pair("bat", "enduits")
            "VI.2" -> Pair("bat", "parquet")
            "VI.3" -> Pair("bat", "enduits")
            "VI.4" -> Pair("bat", "macon")
            "VII.1", "VII.2" -> Pair("bat", "elec")
            "VIII.1", "VIII.2" -> Pair("bat", "aep")
            "IX.1" -> Pair("bat", "struct")
            "ROU.1" -> Pair("routes", "terre")
            "ROU.2" -> Pair("routes", "bitu")
            "PON.1" -> Pair("ponts", "tablier")
            "HYD.1" -> Pair("hydro", "irrig")
            "AER.1" -> Pair("aero", "bali")
            "EMC.1" -> Pair("elecmec", "hta")
            "EMC.2" -> Pair("elecmec", "groupe")
            "EMC.3" -> Pair("elecmec", "solar")
            else -> Pair("bat", "struct")
        }
    }

    private suspend fun createDefaultProject() {
        val def = Project(
            id = "proj_default",
            name = "Projet Principal",
            description = "Fichier d'estimation principal pour chantiers en Haïti",
            client = "UNOPS / MTPTC",
            location = "Port-au-Prince",
            usdRate = 132.0,
            tvaPercent = 10.0,
            currencyPreference = "both",
            company = "Next BTP",
            engineer = "Ingénieur BTP"
        )
        projectDao.insertProject(def)

        // Prepopulate the default project with clean default entries for the entire BTP catalog
        defaultCatalog.forEach { sdp ->
            val discSub = getDisciplineAndSubForSdp(sdp)
            val initialPu = getSdpItemPriceHtg(sdp, 132.0)
            val line = MasseLine(
                id = "line_proj_default_${sdp.id}",
                projectId = "proj_default",
                discipline = discSub.first,
                subDiscipline = discSub.second,
                code = sdp.id,
                type = sdp.designation,
                formulaType = "forfait",
                formulaText = "Cadre de prix initial",
                quantity = 0.0,
                unit = sdp.unit,
                unitPrice = initialPu,
                totalHtg = 0.0,
                createdAt = System.currentTimeMillis() + defaultCatalog.indexOf(sdp)
            )
            lineDao.insertLine(line)
        }

        _currentProjectId.value = "proj_default"
    }

    fun selectProject(id: String) {
        _currentProjectId.value = id
    }

    fun navigateTo(screen: String) {
        _activeScreen.value = screen
    }

    fun setSubDiscipline(sub: String) {
        _activeSubDiscipline.value = sub
        // Auto prep inputs for specific fields or type categories
        clearInputs()
    }

    // Input management
    fun clearInputs() {
        inputType.value = ""
        inputCode.value = ""
        inputZone.value = ""
        inputLocalisation.value = ""
        inputNote.value = ""
        dimD1.value = ""
        dimD2.value = ""
        dimD3.value = ""
        dimNb.value = "1"
        dimDed.value = "0"
        resetSubLines()
        resetSteelRows()
        isSteelModuleEnabled.value = false
    }

    fun resetSubLines() {
        subLines.clear()
        subLines.add(SubLineInput()) // start with one default row
    }

    fun addSubLine() {
        subLines.add(SubLineInput())
    }

    fun removeSubLine(index: Int) {
        if (subLines.size > 1) {
            subLines.removeAt(index)
        } else {
            subLines[0] = SubLineInput()
        }
    }

    fun updateSubLine(index: Int, line: SubLineInput) {
        if (index in subLines.indices) {
            subLines[index] = line
        }
    }

    fun resetSteelRows() {
        steelRows.clear()
        steelRows.add(SteelRowInput())
    }

    fun addSteelRow() {
        steelRows.add(SteelRowInput())
    }

    fun removeSteelRow(index: Int) {
        if (steelRows.size > 1) {
            steelRows.removeAt(index)
        } else {
            steelRows[0] = SteelRowInput()
        }
    }

    fun updateSteelRow(index: Int, row: SteelRowInput) {
        if (index in steelRows.indices) {
            steelRows[index] = row
        }
    }

    // Formulas Evaluators
    fun evaluateQuantities(
        type: String = formulaType.value,
        nb: Double = dimNb.value.toDoubleOrNull() ?: 1.0,
        d1: Double = dimD1.value.toDoubleOrNull() ?: 0.0,
        d2: Double = dimD2.value.toDoubleOrNull() ?: 0.0,
        d3: Double = dimD3.value.toDoubleOrNull() ?: 0.0,
        ded: Double = dimDed.value.toDoubleOrNull() ?: 0.0
    ): Double {
        return when (type) {
            "L" -> {
                val q = (nb * d1) - ded
                if (q < 0.0) 0.0 else q
            }
            "L×l" -> {
                val q = (nb * d1 * d2) - ded
                if (q < 0.0) 0.0 else q
            }
            "L×l×h" -> {
                val q = if (d3 > 0.0) {
                    (nb * d1 * d2 * d3) - ded
                } else if (d2 > 0.0) {
                    (nb * d1 * d2) - ded
                } else {
                    (nb * d1) - ded
                }
                if (q < 0.0) 0.0 else q
            }
            "πR²H" -> {
                val q = (nb * Math.PI * d1 * d1 * d2) - ded
                if (q < 0.0) 0.0 else q
            }
            "forfait" -> {
                nb
            }
            "multi" -> {
                var sum = 0.0
                subLines.forEach { s ->
                    val rowQ = if (s.d3 > 0.0) {
                        (s.nb * s.d1 * s.d2 * s.d3) - s.ded
                    } else if (s.d2 > 0.0) {
                        (s.nb * s.d1 * s.d2) - s.ded
                    } else {
                        (s.nb * s.d1) - s.ded
                    }
                    if (rowQ > 0.0) sum += rowQ
                }
                sum
            }
            else -> 0.0
        }
    }

    fun makeFormulaText(
        type: String = formulaType.value,
        nb: Double = dimNb.value.toDoubleOrNull() ?: 1.0,
        d1: Double = dimD1.value.toDoubleOrNull() ?: 0.0,
        d2: Double = dimD2.value.toDoubleOrNull() ?: 0.0,
        d3: Double = dimD3.value.toDoubleOrNull() ?: 0.0,
        ded: Double = dimDed.value.toDoubleOrNull() ?: 0.0
    ): String {
        return when (type) {
            "L" -> "$nb × $d1 - $ded"
            "L×l" -> "$nb × $d1 × $d2 - $ded"
            "L×l×h" -> {
                if (d3 > 0.0) "$nb × $d1 × $d2 × $d3 - $ded"
                else if (d2 > 0.0) "$nb × $d1 × $d2 - $ded"
                else "$nb × $d1 - $ded"
            }
            "πR²H" -> "$nb × π × $d1² × $d2 - $ded"
            "forfait" -> "$nb × forfait"
            "multi" -> "Complex Multi-lignes (${subLines.size} lignes)"
            else -> "Formule standard"
        }
    }

    fun calculateSteelWeightKg(): Double {
        if (!isSteelModuleEnabled.value) return 0.0
        var total = 0.0
        steelRows.forEach { row ->
            val wPerM = steelWeights[row.diameter] ?: 0.0
            total += row.count * row.length * wPerM
        }
        return total
    }

    // Serializes lists to lightweight custom formats for Room persistence
    fun serializeSubLines(): String {
        return subLines.joinToString(";") { "${it.nb},${it.d1},${it.d2},${it.d3},${it.ded}" }
    }

    fun serializeSteelRows(): String {
        return steelRows.joinToString(";") { "${it.diameter},${it.count},${it.length}" }
    }

    fun deserializeSubLines(text: String) {
        subLines.clear()
        if (text.isEmpty()) {
            subLines.add(SubLineInput())
            return
        }
        try {
            text.split(";").forEach { row ->
                val p = row.split(",")
                if (p.size >= 5) {
                    subLines.add(
                        SubLineInput(
                            nb = p[0].toDoubleOrNull() ?: 1.0,
                            d1 = p[1].toDoubleOrNull() ?: 0.0,
                            d2 = p[2].toDoubleOrNull() ?: 0.0,
                            d3 = p[3].toDoubleOrNull() ?: 0.0,
                            ded = p[4].toDoubleOrNull() ?: 0.0
                        )
                    )
                }
            }
        } catch (e: Exception) {
            subLines.add(SubLineInput())
        }
    }

    fun deserializeSteelRows(text: String) {
        steelRows.clear()
        if (text.isEmpty()) {
            steelRows.add(SteelRowInput())
            return
        }
        try {
            text.split(";").forEach { row ->
                val p = row.split(",")
                if (p.size >= 3) {
                    steelRows.add(
                        SteelRowInput(
                            diameter = p[0].toIntOrNull() ?: 12,
                            count = p[1].toIntOrNull() ?: 4,
                            length = p[2].toDoubleOrNull() ?: 3.0
                        )
                    )
                }
            }
        } catch (e: Exception) {
            steelRows.add(SteelRowInput())
        }
    }

    // Adds a record to the database
    fun insertMasseLine() {
        val projId = currentProjectId.value
        if (projId.isEmpty()) return

        viewModelScope.launch {
            val nb = dimNb.value.toDoubleOrNull() ?: 1.0
            val d1 = dimD1.value.toDoubleOrNull() ?: 0.0
            val d2 = dimD2.value.toDoubleOrNull() ?: 0.0
            val d3 = dimD3.value.toDoubleOrNull() ?: 0.0
            val ded = dimDed.value.toDoubleOrNull() ?: 0.0

            val qty = evaluateQuantities(nb = nb, d1 = d1, d2 = d2, d3 = d3, ded = ded)
            val formatText = makeFormulaText(nb = nb, d1 = d1, d2 = d2, d3 = d3, ded = ded)
            val pu = inputPuHtg.value.toDoubleOrNull() ?: 0.0
            val total = qty * pu

            val steelW = calculateSteelWeightKg()

            val line = MasseLine(
                id = UUID.randomUUID().toString(),
                projectId = projId,
                discipline = _activeScreen.value,
                subDiscipline = _activeSubDiscipline.value,
                code = inputCode.value,
                zone = inputZone.value,
                location = inputLocalisation.value,
                type = inputType.value,
                formulaType = formulaType.value,
                formulaText = formatText,
                quantity = qty,
                unit = inputUnit.value,
                unitPrice = pu,
                totalHtg = total,
                note = inputNote.value,
                subLinesText = if (formulaType.value == "multi") serializeSubLines() else "",
                steelWeightKg = steelW,
                steelDetailsText = if (isSteelModuleEnabled.value) serializeSteelRows() else ""
            )

            lineDao.insertLine(line)
            clearInputs()
        }
    }

    fun computeSdpDryCost(sdp: SdpItem, rate: Double): Double {
        return when (sdp.id) {
            "X.1" -> cimentPriceHtg.value
            "X.2" -> acierPriceHtg.value
            "V.6" -> (bloc20PriceHtg.value * 12.5) + (cimentPriceHtg.value * 0.20) + (sablePriceHtg.value * 0.04) + (maconRateHtg.value * 1.5) + (manoeuvreRateHtg.value * 1.5) + 100.0
            "V.7" -> (bloc15PriceHtg.value * 12.5) + (cimentPriceHtg.value * 0.15) + (sablePriceHtg.value * 0.03) + (maconRateHtg.value * 1.5) + (manoeuvreRateHtg.value * 1.5) + 80.0
            "VI.1" -> (cimentPriceHtg.value * 0.10) + (sablePriceHtg.value * 0.02) + (maconRateHtg.value * 0.8) + (manoeuvreRateHtg.value * 0.8) + 40.0
            "II.1" -> (manoeuvreRateHtg.value * 3.0) + 50.0
            "III.1" -> (manoeuvreRateHtg.value * 1.5) + 120.0
            "IV.1" -> { // Béton de propreté dosé à 150 kg/m³, épaisseur 7cm (0.07 m³) per m²
                val vol = 0.07
                val cement = vol * 3.53 * cimentPriceHtg.value
                val sand = vol * 0.40 * sablePriceHtg.value
                val gravel = vol * 0.80 * gravierPriceHtg.value
                val labor = (1.0 * maconRateHtg.value) + (2.0 * manoeuvreRateHtg.value)
                cement + sand + gravel + labor + (150.0 * vol)
            }
            "V.1" -> { // Semelle isolée BA (pce, typical 0.4 m³ concrete, 30kg steel)
                val vol = 0.4
                val cement = vol * 8.24 * cimentPriceHtg.value
                val sand = vol * 0.40 * sablePriceHtg.value
                val gravel = vol * 0.80 * gravierPriceHtg.value
                val steel = 30.0 * acierPriceHtg.value
                val labor = (2.5 * maconRateHtg.value) + (5.0 * manoeuvreRateHtg.value)
                cement + sand + gravel + steel + labor + (1500.0 * vol)
            }
            "V.2" -> { // Semelle filante BA 0.50x0.25 (ml, typical 0.125 m³ concrete, 10kg steel)
                val vol = 0.125
                val cement = vol * 8.24 * cimentPriceHtg.value
                val sand = vol * 0.40 * sablePriceHtg.value
                val gravel = vol * 0.80 * gravierPriceHtg.value
                val steel = 10.0 * acierPriceHtg.value
                val labor = (1.0 * maconRateHtg.value) + (2.0 * manoeuvreRateHtg.value)
                cement + sand + gravel + steel + labor + (1500.0 * vol)
            }
            "V.3" -> { // Poteau BA carré 30x30 (pce, typical 0.27 m³ concrete, 25kg steel)
                val vol = 0.27
                val cement = vol * 8.24 * cimentPriceHtg.value
                val sand = vol * 0.40 * sablePriceHtg.value
                val gravel = vol * 0.80 * gravierPriceHtg.value
                val steel = 25.0 * acierPriceHtg.value
                val labor = (2.5 * maconRateHtg.value) + (4.0 * manoeuvreRateHtg.value)
                cement + sand + gravel + steel + labor + (1500.0 * vol)
            }
            "V.4" -> { // Voile BA ép. 20cm (m², typical 0.20 m³ concrete, 16kg steel)
                val vol = 0.20
                val cement = vol * 8.24 * cimentPriceHtg.value
                val sand = vol * 0.40 * sablePriceHtg.value
                val gravel = vol * 0.80 * gravierPriceHtg.value
                val steel = 16.0 * acierPriceHtg.value
                val labor = (2.0 * maconRateHtg.value) + (4.0 * manoeuvreRateHtg.value)
                cement + sand + gravel + steel + labor + (1500.0 * vol)
            }
            "V.5" -> { // Dalle pleine BA ép. 15cm (m², typical 0.15 m³ concrete, 12kg steel)
                val vol = 0.15
                val cement = vol * 8.24 * cimentPriceHtg.value
                val sand = vol * 0.40 * sablePriceHtg.value
                val gravel = vol * 0.80 * gravierPriceHtg.value
                val steel = 12.0 * acierPriceHtg.value
                val labor = (1.5 * maconRateHtg.value) + (3.0 * manoeuvreRateHtg.value)
                cement + sand + gravel + steel + labor + (1500.0 * vol)
            }
            "PON.1" -> { // Tablier pont (m², typical 0.45 m³ concrete, 45kg steel)
                val vol = 0.45
                val cement = vol * 8.24 * cimentPriceHtg.value
                val sand = vol * 0.40 * sablePriceHtg.value
                val gravel = vol * 0.80 * gravierPriceHtg.value
                val steel = 45.0 * acierPriceHtg.value
                val labor = (4.0 * maconRateHtg.value) + (8.0 * manoeuvreRateHtg.value)
                cement + sand + gravel + steel + labor + (3000.0 * vol)
            }
            "HYD.1" -> { // Canal d'irrigation (ml, typical 0.15 m³ concrete, 10kg steel)
                val vol = 0.15
                val cement = vol * 8.24 * cimentPriceHtg.value
                val sand = vol * 0.40 * sablePriceHtg.value
                val gravel = vol * 0.80 * gravierPriceHtg.value
                val steel = 10.0 * acierPriceHtg.value
                val labor = (1.5 * maconRateHtg.value) + (3.0 * manoeuvreRateHtg.value)
                cement + sand + gravel + steel + labor + (1200.0 * vol)
            }
            else -> {
                // Return dry cost base (assuming catalog price is sale price with 1.35 coefficient baked in)
                (sdp.priceUsd * rate) / 1.35
            }
        }
    }

    fun getSdpItemPriceHtg(sdp: SdpItem, rate: Double): Double {
        return computeSdpDryCost(sdp, rate) * coefK.value
    }

    fun getSdpBreakdown(sdp: SdpItem, rate: Double): List<SdpResourceBreakdown> {
        val list = mutableListOf<SdpResourceBreakdown>()
        val dryCost = computeSdpDryCost(sdp, rate)

        when (sdp.id) {
            "X.1" -> {
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Sack de Ciment Type I (Polyciment)", 1.0, "sac", cimentPriceHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manutention et stockage", 0.05, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Transport chantier", 1.0, "sac", 30.0))
            }
            "X.2" -> {
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Acier HA (FeE500)", 1.0, "kg", acierPriceHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Façonnage et pose (Ferrailleur)", 0.1, "hr", maconRateHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manœuvre d'accompagnement", 0.1, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Accessoires & fil de ligature", 1.0, "kg", 10.0))
            }
            "V.6" -> {
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Blocs béton creux vibrés 20x20x40", 12.5, "pcs", bloc20PriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Ciment Portland Type I", 0.20, "sac", cimentPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Sable de rivière tamisé", 0.04, "m³", sablePriceHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Maçon professionnel qualifié", 1.5, "hr", maconRateHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manœuvre / Aide-maçon", 1.5, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Auge, échafaudage, bétonnière mortier", 1.0, "m²", 100.0))
            }
            "V.7" -> {
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Blocs béton creux vibrés 15x20x40", 12.5, "pcs", bloc15PriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Ciment Portland Type I", 0.15, "sac", cimentPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Sable de rivière tamisé", 0.03, "m³", sablePriceHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Maçon professionnel qualifié", 1.5, "hr", maconRateHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manœuvre / Aide-maçon", 1.5, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Auge, échafaudage, petit outillage", 1.0, "m²", 80.0))
            }
            "VI.1" -> {
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Ciment Portland Type I (gobetis/corps)", 0.10, "sac", cimentPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Sable de rivière tamisé fin", 0.02, "m³", sablePriceHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Maçon professionnel qualifié", 0.8, "hr", maconRateHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manœuvre de gâchage & approvisionnement", 0.8, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Échafaudage de façade, taloche", 1.0, "m²", 40.0))
            }
            "II.1" -> {
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manoeuvre HIMO (terrassement manuel)", 3.0, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Pics, pelles, brouette", 1.0, "m³", 50.0))
            }
            "III.1" -> {
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manoeuvre pour réglage et arrosage", 1.5, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Compacteur dame sauteuse / dame manuelle", 1.0, "m³", 120.0))
            }
            "IV.1" -> {
                val vol = 0.07
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Ciment Portland Type I", vol * 3.53, "sac", cimentPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Sable de rivière brut", vol * 0.40, "m³", sablePriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Gravier consolidé 1/2 calibré", vol * 0.80, "m³", gravierPriceHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Maçon professionnel qualifié", 1.0, "hr", maconRateHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manœuvre / Gâcheurs", 2.0, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Bétonnière thermique & vibration", 1.0, "m²", 150.0 * vol))
            }
            "V.1" -> {
                val vol = 0.4
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Ciment Portland Type I", vol * 8.24, "sac", cimentPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Sable de rivière brut", vol * 0.40, "m³", sablePriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Gravier consolidé 1/2", vol * 0.80, "m³", gravierPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Ronds d'Acier HA12 & cadres", 30.0, "kg", acierPriceHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Maçon d'infrastructure (Coffreur/Finisseur)", 2.5, "hr", maconRateHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manœuvres pour coulage et préparation", 5.0, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Coffrage bois, serre-joints & vibration", vol, "m³", 1500.0))
            }
            "V.2" -> {
                val vol = 0.125
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Ciment Portland Type I", vol * 8.24, "sac", cimentPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Sable de rivière brut", vol * 0.40, "m³", sablePriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Gravier consolidé 1/2", vol * 0.80, "m³", gravierPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Acier HA de structure", 10.0, "kg", acierPriceHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Maçon professionnel qualifié", 1.0, "hr", maconRateHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manœuvres d'accompagnement", 2.0, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Petits outillages, vibration & transport", vol, "m³", 1500.0))
            }
            "V.3" -> {
                val vol = 0.27
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Ciment Portland Type I", vol * 8.24, "sac", cimentPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Sable de rivière brut", vol * 0.40, "m³", sablePriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Gravier consolidé 1/2", vol * 0.80, "m³", gravierPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Acier HA12 & épingles cadres", 25.0, "kg", acierPriceHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Maçon-Coffreur qualifié", 2.5, "hr", maconRateHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manœuvre / Monteur", 4.0, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Étaiement, planches de coffre, vibreur", vol, "m³", 1500.0))
            }
            "V.4" -> {
                val vol = 0.20
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Ciment Portland Type I", vol * 8.24, "sac", cimentPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Sable de rivière brut", vol * 0.40, "m³", sablePriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Gravier consolidé", vol * 0.80, "m³", gravierPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Acier double nappe", 16.0, "kg", acierPriceHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Maçon de structure", 2.0, "hr", maconRateHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manœuvres de coulage", 4.0, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Coffrage modulaire métallique, étais, vibreur", vol, "m³", 1500.0))
            }
            "V.5" -> {
                val vol = 0.15
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Ciment Portland Type I", vol * 8.24, "sac", cimentPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Sable de rivière brut", vol * 0.40, "m³", sablePriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Gravier consolidé 1/2", vol * 0.80, "m³", gravierPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Treillis soudé HA ou HA10", 12.0, "kg", acierPriceHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Maçon / Ferrailleur", 1.5, "hr", maconRateHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manœuvres pour tirage de la règle", 3.0, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Poteaux d'échafaudage, contreplaqués coffrage", vol, "m³", 1500.0))
            }
            "PON.1" -> {
                val vol = 0.45
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Ciment Portland Type I", vol * 8.24, "sac", cimentPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Sable de rivière brut", vol * 0.40, "m³", sablePriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Gravier consolidé 1/2", vol * 0.80, "m³", gravierPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Aciers d'armature tablier", 45.0, "kg", acierPriceHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Maçons qualifiés & coffreurs", 4.0, "hr", maconRateHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manœuvres de coulage (HIMO)", 8.0, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Équipements lourds & vibration pont", vol, "m³", 3000.0))
            }
            "HYD.1" -> {
                val vol = 0.15
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Ciment Portland Type I", vol * 8.24, "sac", cimentPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Sable de rivière brut", vol * 0.40, "m³", sablePriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Gravier consolidé 1/2", vol * 0.80, "m³", gravierPriceHtg.value))
                list.add(SdpResourceBreakdown("🧱 Matériaux", "Fers à béton HA structurels", 10.0, "kg", acierPriceHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Maçons d'art hydraulique", 1.5, "hr", maconRateHtg.value))
                list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manoeuvres / Fouilleurs", 3.0, "hr", manoeuvreRateHtg.value))
                list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Coffrage linéaire, compacteur à main", vol, "m³", 1200.0))
            }
            else -> {
                val moCost = dryCost * (sdp.moPercent / 100.0)
                val matCost = dryCost * (sdp.matPercent / 100.0)
                val eqCost = dryCost * (sdp.equipPercent / 100.0)

                if (moCost > 0) {
                    val maconHr = (moCost * 0.4) / maconRateHtg.value
                    if (maconHr > 0.01) {
                        list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Ouvriers spécialistes / Maçons", maconHr, "hr", maconRateHtg.value))
                    }
                    val manHr = (moCost * 0.6) / manoeuvreRateHtg.value
                    if (manHr > 0.01) {
                        list.add(SdpResourceBreakdown("👷 Main-d'œuvre", "Manoeuvres / Aides de chantier", manHr, "hr", manoeuvreRateHtg.value))
                    }
                }

                if (matCost > 0) {
                    val isPaint = sdp.id.startsWith("VI.3") || sdp.designation.lowercase(java.util.Locale.ROOT).contains("peinture")
                    val isWood = sdp.id.startsWith("V.8") || sdp.designation.lowercase(java.util.Locale.ROOT).contains("bois") || sdp.designation.lowercase(java.util.Locale.ROOT).contains("charpente")
                    val isPlumb = sdp.id.startsWith("VIII") || sdp.designation.lowercase(java.util.Locale.ROOT).contains("wc") || sdp.designation.lowercase(java.util.Locale.ROOT).contains("eau")
                    val isElec = sdp.id.startsWith("VII") || sdp.designation.lowercase(java.util.Locale.ROOT).contains("lumineux") || sdp.designation.lowercase(java.util.Locale.ROOT).contains("cable")

                    when {
                        isPaint -> {
                            list.add(SdpResourceBreakdown("🧱 Matériaux", "Peinture acrylique pro (dilution incluse)", 0.25, "gal", matCost * 0.8 / 0.25))
                            list.add(SdpResourceBreakdown("🧱 Matériaux", "Matériel consommable (pinceaux, brosses, rubans)", 1.0, "forfait", matCost * 0.2))
                        }
                        isWood -> {
                            list.add(SdpResourceBreakdown("🧱 Matériaux", "Bois de charpente de Pin d'Haïti traité", 1.0, "unité", matCost * 0.85))
                            list.add(SdpResourceBreakdown("🧱 Matériaux", "Quincailleries, clous, boulons & ancrages", 1.0, "forfait", matCost * 0.15))
                        }
                        isPlumb -> {
                            list.add(SdpResourceBreakdown("🧱 Matériaux", "Équipements et tuyauteries de plomberie", 1.0, "unité", matCost * 0.9))
                            list.add(SdpResourceBreakdown("🧱 Matériaux", "Colles, joints, colliers de fixation", 1.0, "forfait", matCost * 0.1))
                        }
                        isElec -> {
                            list.add(SdpResourceBreakdown("🧱 Matériaux", "Câbles électriques, prises, gaines blindées", 1.0, "unité", matCost * 0.85))
                            list.add(SdpResourceBreakdown("🧱 Matériaux", "Interrupteurs et boîtes de jonction", 1.0, "forfait", matCost * 0.15))
                        }
                        else -> {
                            list.add(SdpResourceBreakdown("🧱 Matériaux", "Fournitures et matériaux de base du poste", 1.0, sdp.unit, matCost * 0.8))
                            list.add(SdpResourceBreakdown("🧱 Matériaux", "Pertes de chantier et petites pièces", 1.0, "forfait", matCost * 0.2))
                        }
                    }
                }

                if (eqCost > 0) {
                    list.add(SdpResourceBreakdown("🚛 Matériel & Transport", "Équipements de manutention et transport d'apport", 1.0, sdp.unit, eqCost))
                }
            }
        }
        return list
    }

    // Direct binding from Catalogs
    fun applySdpItem(sdp: SdpItem, activeProject: Project?) {
        val rate = activeProject?.usdRate ?: 132.0
        inputCode.value = sdp.id
        inputUnit.value = sdp.unit
        inputPuHtg.value = Math.round(getSdpItemPriceHtg(sdp, rate)).toString()
    }

    // Database manipulation
    fun deleteLine(line: MasseLine) {
        viewModelScope.launch {
            lastDeletedLine = line
            lineDao.deleteLineById(line.id)
        }
    }

    fun undoDelete() {
        val line = lastDeletedLine ?: return
        viewModelScope.launch {
            lineDao.insertLine(line)
            lastDeletedLine = null
        }
    }

    fun clearSubDisciplineLines(discipline: String, sub: String) {
        val projId = currentProjectId.value
        if (projId.isEmpty()) return
        viewModelScope.launch {
            lineDao.deleteLinesForSubDiscipline(projId, discipline, sub)
        }
    }

    fun clearActiveProjectLines() {
        val projId = currentProjectId.value
        if (projId.isEmpty()) return
        viewModelScope.launch {
            lineDao.clearAllLinesForProject(projId)
        }
    }

    // Project metadata updates
    fun updateProjectSettings(
        name: String,
        client: String,
        location: String,
        rate: Double,
        tva: Double,
        currencyPref: String,
        company: String,
        engineer: String,
        desc: String = ""
    ) {
        val projId = currentProjectId.value
        if (projId.isEmpty()) return
        viewModelScope.launch {
            val currentProj = projectDao.getProjectById(projId)
            val p = Project(
                id = projId,
                name = name,
                description = desc,
                client = client,
                location = location,
                usdRate = rate,
                tvaPercent = tva,
                currencyPreference = currencyPref,
                company = company,
                engineer = engineer,
                coefK = currentProj?.coefK ?: 1.35,
                cimentPriceHtg = currentProj?.cimentPriceHtg ?: 1350.0,
                sablePriceHtg = currentProj?.sablePriceHtg ?: 3200.0,
                gravierPriceHtg = currentProj?.gravierPriceHtg ?: 4500.0,
                acierPriceHtg = currentProj?.acierPriceHtg ?: 180.0,
                bloc20PriceHtg = currentProj?.bloc20PriceHtg ?: 120.0,
                bloc15PriceHtg = currentProj?.bloc15PriceHtg ?: 95.0,
                maconRateHtg = currentProj?.maconRateHtg ?: 500.0,
                manoeuvreRateHtg = currentProj?.manoeuvreRateHtg ?: 250.0
            )
            projectDao.insertProject(p)
        }
    }

    fun addNewProject(name: String, client: String, location: String) {
        viewModelScope.launch {
            val id = "proj_" + System.currentTimeMillis()
            val p = Project(
                id = id,
                name = name,
                client = client,
                location = location,
                usdRate = 132.0,
                tvaPercent = 10.0,
                company = "Next BTP",
                engineer = "Ingénieur BTP"
            )
            projectDao.insertProject(p)

            // Pre-populate project base of standard activities with 0 quantity initially
            defaultCatalog.forEach { sdp ->
                val discSub = getDisciplineAndSubForSdp(sdp)
                val initialPu = getSdpItemPriceHtg(sdp, 132.0)
                val line = MasseLine(
                    id = "line_${id}_${sdp.id}",
                    projectId = id,
                    discipline = discSub.first,
                    subDiscipline = discSub.second,
                    code = sdp.id,
                    type = sdp.designation,
                    formulaType = "forfait",
                    formulaText = "Cadre de prix initial",
                    quantity = 0.0,
                    unit = sdp.unit,
                    unitPrice = initialPu,
                    totalHtg = 0.0,
                    createdAt = System.currentTimeMillis() + defaultCatalog.indexOf(sdp)
                )
                lineDao.insertLine(line)
            }

            _currentProjectId.value = id
        }
    }

    fun updateActiveProjectRates(
        k: Double? = null,
        ciment: Double? = null,
        sable: Double? = null,
        gravier: Double? = null,
        acier: Double? = null,
        b20: Double? = null,
        b15: Double? = null,
        macon: Double? = null,
        manoeuvre: Double? = null
    ) {
        val proj = activeProject.value ?: return
        viewModelScope.launch {
            val updated = proj.copy(
                coefK = k ?: proj.coefK,
                cimentPriceHtg = ciment ?: proj.cimentPriceHtg,
                sablePriceHtg = sable ?: proj.sablePriceHtg,
                gravierPriceHtg = gravier ?: proj.gravierPriceHtg,
                acierPriceHtg = acier ?: proj.acierPriceHtg,
                bloc20PriceHtg = b20 ?: proj.bloc20PriceHtg,
                bloc15PriceHtg = b15 ?: proj.bloc15PriceHtg,
                maconRateHtg = macon ?: proj.maconRateHtg,
                manoeuvreRateHtg = manoeuvre ?: proj.manoeuvreRateHtg
            )
            projectDao.insertProject(updated)
        }
    }

    fun updateMasseLine(line: MasseLine) {
        viewModelScope.launch {
            lineDao.updateLine(line)
        }
    }
}
