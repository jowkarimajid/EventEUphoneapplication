package online.eventeu.app.ui.account

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBackIos
import androidx.compose.material.icons.outlined.AddCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import online.eventeu.app.ui.apple.Button
import online.eventeu.app.ui.apple.CircularProgressIndicator
import online.eventeu.app.ui.apple.Hairline
import online.eventeu.app.ui.apple.HorizontalDivider
import online.eventeu.app.ui.apple.IconButton
import online.eventeu.app.ui.apple.LinearProgressIndicator
import online.eventeu.app.ui.apple.OutlinedTextField
import online.eventeu.app.ui.apple.TextButton
import online.eventeu.app.BuildConfig
import online.eventeu.app.EventEuApp
import online.eventeu.app.ads.BannerAd
import online.eventeu.app.ads.rememberAdsAllowed
import online.eventeu.app.data.api.CityDto
import online.eventeu.app.data.api.CountryDto
import online.eventeu.app.data.api.PrivateContactInputDto
import online.eventeu.app.data.resultOf

/** Private saved account address and contact details. Address fields are not public event data. */
@Composable
fun CompleteAddressScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val container = (context.applicationContext as EventEuApp).container
    val session by container.auth.session.collectAsStateWithLifecycle()
    val adsAllowed = rememberAdsAllowed() && BuildConfig.ADMOB_BANNER_UNIT_ID.isNotBlank()
    val scope = rememberCoroutineScope()

    var countries by remember { mutableStateOf<List<CountryDto>>(emptyList()) }
    var cities by remember { mutableStateOf<List<CityDto>>(emptyList()) }
    var selectedCountry by remember { mutableStateOf<CountryDto?>(null) }
    var selectedCity by remember { mutableStateOf<CityDto?>(null) }
    var countrySearch by remember { mutableStateOf("") }
    var citySearch by remember { mutableStateOf("") }
    var newCity by remember { mutableStateOf("") }
    var showAddCity by remember { mutableStateOf(false) }
    var loadingCountries by remember { mutableStateOf(true) }
    var loadingCities by remember { mutableStateOf(false) }
    var addingCity by remember { mutableStateOf(false) }
    var cityMessage by remember { mutableStateOf<String?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var region by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var wellKnownPlace by remember { mutableStateOf("") }
    var streetType by remember { mutableStateOf("Street") }
    var streetName by remember { mutableStateOf("") }
    var streetNumber by remember { mutableStateOf("") }
    var buildingName by remember { mutableStateOf("") }
    var blockTower by remember { mutableStateOf("") }
    var entranceGate by remember { mutableStateOf("") }
    var floor by remember { mutableStateOf("") }
    var unitSuite by remember { mutableStateOf("") }
    var postalCode by remember { mutableStateOf("") }
    var poBox by remember { mutableStateOf("") }
    var nearbyLandmark by remember { mutableStateOf("") }
    var landmarkDetails by remember { mutableStateOf("") }
    var writtenDirections by remember { mutableStateOf("") }
    var accessInstructions by remember { mutableStateOf("") }
    var addressNotes by remember { mutableStateOf("") }
    var plusCode by remember { mutableStateOf("") }
    var what3words by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var phoneVerified by remember { mutableStateOf(false) }
    var loadingContact by remember { mutableStateOf(false) }
    var savingContact by remember { mutableStateOf(false) }
    var contactError by remember { mutableStateOf<String?>(null) }
    var contactMessage by remember { mutableStateOf<String?>(null) }
    var contactMessageIsError by remember { mutableStateOf(false) }
    var savedAddressCountryCode by remember { mutableStateOf("") }
    var savedAddressCityId by remember { mutableStateOf("") }
    var pendingCountry by remember { mutableStateOf<CountryDto?>(null) }
    var pendingCity by remember { mutableStateOf<CityDto?>(null) }
    var countrySuggestionsOpen by remember { mutableStateOf(false) }
    var citySuggestionsOpen by remember { mutableStateOf(false) }

    LaunchedEffect(session?.userId) {
        // Clear previous account data before loading another session (or after sign-out).
        firstName = ""
        lastName = ""
        phone = ""
        phoneVerified = false
        savedAddressCountryCode = ""
        savedAddressCityId = ""
        selectedCountry = null
        selectedCity = null
        pendingCountry = null
        pendingCity = null
        countrySearch = ""
        citySearch = ""
        countrySuggestionsOpen = false
        citySuggestionsOpen = false
        cities = emptyList()
        region = ""
        district = ""
        wellKnownPlace = ""
        streetType = "Street"
        streetName = ""
        streetNumber = ""
        buildingName = ""
        blockTower = ""
        entranceGate = ""
        floor = ""
        unitSuite = ""
        postalCode = ""
        poBox = ""
        nearbyLandmark = ""
        landmarkDetails = ""
        writtenDirections = ""
        accessInstructions = ""
        addressNotes = ""
        plusCode = ""
        what3words = ""
        if (session == null) {
            loadingContact = false
            return@LaunchedEffect
        }
        loadingContact = true
        contactError = null
        resultOf { container.auth.privateContact() }.fold(
            onSuccess = { contact ->
                firstName = contact.firstName
                lastName = contact.lastName
                phone = contact.phoneE164
                phoneVerified = contact.phoneVerified
                savedAddressCountryCode = contact.addressCountryCode
                savedAddressCityId = contact.addressCityId
                region = contact.addressRegionName
                district = contact.addressDistrictName
                wellKnownPlace = contact.addressWellKnownPlace
                streetType = contact.addressStreetType.ifBlank { "Street" }
                streetName = contact.addressStreetName
                streetNumber = contact.addressStreetNumber
                buildingName = contact.addressBuildingName
                blockTower = contact.addressBlockTower
                entranceGate = contact.addressEntranceGate
                floor = contact.addressFloorNumber
                unitSuite = contact.addressUnitSuite
                postalCode = contact.addressPostalCode
                poBox = contact.addressPOBox
                nearbyLandmark = contact.addressNearbyLandmark
                landmarkDetails = contact.addressLandmarkDetails
                writtenDirections = contact.addressWrittenDirections
                accessInstructions = contact.addressAccessInstructions
                addressNotes = contact.addressNotes
                plusCode = contact.addressPlusCode
                what3words = contact.addressWhat3Words
            },
            onFailure = { contactError = it.message ?: "Could not load private contact details." },
        )
        loadingContact = false
    }

    LaunchedEffect(savedAddressCountryCode, countries) {
        if (savedAddressCountryCode.isNotBlank() && countries.isNotEmpty()) {
            countries.firstOrNull { it.code.equals(savedAddressCountryCode, true) }?.let {
                selectedCountry = it
                pendingCountry = it
                countrySearch = it.name
            }
        }
    }

    LaunchedEffect(Unit) {
        val result = resultOf { container.reference.countries() }
        countries = result.getOrDefault(emptyList())
        loadError = result.exceptionOrNull()?.message
        loadingCountries = false
    }

    LaunchedEffect(selectedCountry?.code, savedAddressCityId) {
        val country = selectedCountry
        if (country == null) {
            cities = emptyList()
            selectedCity = null
            loadingCities = false
            return@LaunchedEffect
        }
        loadingCities = true
        cityMessage = null
        val result = resultOf { container.reference.cities(country.code) }
        cities = result.getOrDefault(emptyList())
        if (result.isFailure) loadError = result.exceptionOrNull()?.message
        selectedCity = cities.firstOrNull { it.id == savedAddressCityId }
        pendingCity = selectedCity
        citySearch = selectedCity?.name.orEmpty()
        loadingCities = false
    }

    val filteredCountries = countries.filter { country ->
        val query = countrySearch.trim()
        query.isEmpty() || country.name.contains(query, true) ||
            country.localizedNames.values.any { it.contains(query, true) } ||
            country.code.contains(query, true)
    }
    val filteredCities = cities.filter { city ->
        val query = citySearch.trim()
        query.isEmpty() || city.name.contains(query, true) ||
            city.localizedNames.values.any { it.contains(query, true) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBackIos, contentDescription = "Back to Account")
                    }
                    Text(
                        "Complete Address",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        },
        bottomBar = {
            if (adsAllowed) Surface(color = MaterialTheme.colorScheme.background) {
                Column(Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    BannerAd(Modifier.fillMaxWidth())
                }
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Save a private address to your account. It is not published with your events or public publisher profile.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Private account address", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Text(
                        "Address and contact details are stored privately for your account. They are never published automatically as an event venue or public profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }

            AddressSection("1. Main Address", initiallyExpanded = true) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AddressLabel("Country (European countries)")
                    OutlinedTextField(
                        countrySearch, { countrySearch = it; countrySuggestionsOpen = true },
                        placeholder = { Text("Search ${countries.size} European countries…") },
                        singleLine = true, shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (countrySuggestionsOpen && countrySearch.trim().isNotEmpty()) Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 168.dp),
                    ) {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            when {
                                loadingCountries -> LinearProgressIndicator(Modifier.fillMaxWidth())
                                filteredCountries.isEmpty() -> Text("No countries found", Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                else -> filteredCountries.forEach { country ->
                                    AddressChoiceRow(country.name, selectedCountry?.code == country.code) {
                                        pendingCountry = country
                                        countrySearch = country.name
                                        countrySuggestionsOpen = false
                                    }
                                }
                            }
                        }
                    }
                    if (pendingCountry != selectedCountry) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                selectedCountry = pendingCountry
                                selectedCity = null
                                pendingCity = null
                                savedAddressCityId = ""
                                citySearch = ""
                                newCity = ""
                                countrySuggestionsOpen = false
                            }) { Text("Save") }
                            TextButton(onClick = {
                                pendingCountry = selectedCountry
                                countrySearch = selectedCountry?.name.orEmpty()
                                countrySuggestionsOpen = false
                            }) { Text("Cancel") }
                        }
                    }
                    loadError?.let { Text("Reference data: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AddressField("Region / Province", region, { region = it }, Modifier.weight(1f))
                    AddressField("District", district, { district = it }, Modifier.weight(1f))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        AddressLabel("City")
                        TextButton(onClick = { showAddCity = !showAddCity }) {
                            Icon(Icons.Outlined.AddCircle, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add city")
                        }
                    }
                    AnimatedVisibility(showAddCity) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                newCity, { newCity = it },
                                placeholder = { Text("Enter city name…") },
                                singleLine = true, shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                enabled = !addingCity && selectedCountry != null && newCity.trim().length >= 2,
                                onClick = {
                                    val country = selectedCountry ?: return@Button
                                    val name = newCity.trim()
                                    addingCity = true
                                    cityMessage = null
                                    scope.launch {
                                        val result = resultOf { container.reference.addCity(country.code, name) }
                                        result.fold(
                                            onSuccess = { created ->
                                                cities = (cities.filterNot { it.id == created.id } + created).sortedBy { it.name.lowercase() }
                                                selectedCity = created
                                                pendingCity = created
                                                savedAddressCityId = created.id
                                                citySearch = created.name
                                                citySuggestionsOpen = false
                                                newCity = ""
                                                showAddCity = false
                                                cityMessage = "City added to EventEU's shared city list."
                                            },
                                            onFailure = { cityMessage = it.message ?: "Could not add this city. Please try again." },
                                        )
                                        addingCity = false
                                    }
                                },
                            ) { if (addingCity) CircularProgressIndicator(Modifier.size(16.dp)) else Text("Add") }
                        }
                    }
                    OutlinedTextField(
                        citySearch, { citySearch = it; citySuggestionsOpen = true },
                        placeholder = { Text("Search city…") }, singleLine = true,
                        shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(),
                    )
                    if (citySuggestionsOpen && citySearch.trim().isNotEmpty()) Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 150.dp),
                    ) {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            when {
                                loadingCities -> LinearProgressIndicator(Modifier.fillMaxWidth())
                                filteredCities.isEmpty() -> Text("No cities found for this country.", Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                else -> filteredCities.forEach { city ->
                                    AddressChoiceRow(city.name, pendingCity?.id == city.id) {
                                        pendingCity = city
                                        citySearch = city.name
                                        citySuggestionsOpen = false
                                    }
                                }
                            }
                        }
                    }
                    if (pendingCity != selectedCity) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                selectedCity = pendingCity
                                savedAddressCityId = pendingCity?.id.orEmpty()
                                citySearch = pendingCity?.name.orEmpty()
                                citySuggestionsOpen = false
                            }) { Text("Save") }
                            TextButton(onClick = {
                                pendingCity = selectedCity
                                citySearch = selectedCity?.name.orEmpty()
                                citySuggestionsOpen = false
                            }) { Text("Cancel") }
                        }
                    }
                    cityMessage?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = if (it.startsWith("City added")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error) }
                }
                AddressField("Well-known place / easier to find", wellKnownPlace, { wellKnownPlace = it }, placeholder = "e.g. Karlsplatz")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                    var streetExpanded by remember { mutableStateOf(false) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AddressLabel("Street type")
                        Box {
                            OutlinedTextField(
                                streetType, {}, readOnly = true, singleLine = true,
                                trailingIcon = { Icon(Icons.Outlined.ExpandMore, contentDescription = "Choose street type") },
                                shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth().clickable { streetExpanded = true },
                            )
                            DropdownMenu(expanded = streetExpanded, onDismissRequest = { streetExpanded = false }) {
                                listOf("Street", "Road", "Avenue", "Square", "Platz", "Alley", "Lane", "Boulevard", "Other").forEach { option ->
                                    DropdownMenuItem(text = { Text(option) }, onClick = { streetType = option; streetExpanded = false })
                                }
                            }
                        }
                    }
                    AddressField("Street name", streetName, { streetName = it }, Modifier.weight(2f))
                }
                AddressField("Street / building number", streetNumber, { streetNumber = it })
            }

            AddressSection("2. Building Details") {
                AddressField("Building / venue name", buildingName, { buildingName = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AddressField("Block / tower", blockTower, { blockTower = it }, Modifier.weight(1f))
                    AddressField("Entrance / gate", entranceGate, { entranceGate = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AddressField("Floor", floor, { floor = it }, Modifier.weight(1f))
                    AddressField("Unit / suite", unitSuite, { unitSuite = it }, Modifier.weight(1f))
                }
            }

            AddressSection("3. Postal Information") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AddressField("Postal code", postalCode, { postalCode = it }, Modifier.weight(1f))
                    AddressField("P.O. Box (postal only)", poBox, { poBox = it }, Modifier.weight(1f))
                }
                Text("A P.O. Box is for postal delivery, not a physical event venue.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            AddressSection("4. Help Visitors Find This Place") {
                AddressField("Nearby landmark", nearbyLandmark, { nearbyLandmark = it })
                AddressField("Landmark details", landmarkDetails, { landmarkDetails = it })
                AddressField("Written directions", writtenDirections, { writtenDirections = it }, singleLine = false, minLines = 2)
                AddressField("Access instructions", accessInstructions, { accessInstructions = it }, singleLine = false, minLines = 2)
                AddressField("Address notes", addressNotes, { addressNotes = it }, singleLine = false, minLines = 2)
            }

            AddressSection("5. Optional Digital Location Reference") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AddressField("Plus Code", plusCode, { plusCode = it }, Modifier.weight(1f), placeholder = "8FWH692F+7W", mono = true)
                    AddressField("what3words", what3words, { what3words = it }, Modifier.weight(1f), placeholder = "///filled.count.soap", mono = true)
                }
                Text("These references supplement the physical address; they do not replace it.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            AddressSection("6. Personal Account Contact (Private)") {
                Text(
                    "Private account information only. It is never shown on public publisher profiles. Phone ownership verification is not available yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (loadingContact) LinearProgressIndicator(Modifier.fillMaxWidth())
                contactError?.let { error ->
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        scope.launch {
                            loadingContact = true
                            contactError = null
                            resultOf { container.auth.privateContact() }.fold(
                                onSuccess = { contact ->
                                    firstName = contact.firstName
                                    lastName = contact.lastName
                                    phone = contact.phoneE164
                                    phoneVerified = contact.phoneVerified
                                    savedAddressCountryCode = contact.addressCountryCode
                                    savedAddressCityId = contact.addressCityId
                                    region = contact.addressRegionName
                                    district = contact.addressDistrictName
                                    wellKnownPlace = contact.addressWellKnownPlace
                                    streetType = contact.addressStreetType.ifBlank { "Street" }
                                    streetName = contact.addressStreetName
                                    streetNumber = contact.addressStreetNumber
                                    buildingName = contact.addressBuildingName
                                    blockTower = contact.addressBlockTower
                                    entranceGate = contact.addressEntranceGate
                                    floor = contact.addressFloorNumber
                                    unitSuite = contact.addressUnitSuite
                                    postalCode = contact.addressPostalCode
                                    poBox = contact.addressPOBox
                                    nearbyLandmark = contact.addressNearbyLandmark
                                    landmarkDetails = contact.addressLandmarkDetails
                                    writtenDirections = contact.addressWrittenDirections
                                    accessInstructions = contact.addressAccessInstructions
                                    addressNotes = contact.addressNotes
                                    plusCode = contact.addressPlusCode
                                    what3words = contact.addressWhat3Words
                                },
                                onFailure = { contactError = it.message ?: "Could not load private contact details." },
                            )
                            loadingContact = false
                        }
                    }, enabled = !loadingContact) { Text("Retry loading contact") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AddressField("First name", firstName, { firstName = it }, Modifier.weight(1f))
                    AddressField("Last name", lastName, { lastName = it }, Modifier.weight(1f))
                }
                AddressField("Phone (E.164 international)", phone, { phone = it }, keyboardType = KeyboardType.Phone, placeholder = "+35799123456")
                Text(
                    if (phoneVerified) "Phone number verified" else "Phone number not verified",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (phoneVerified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                contactMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = if (contactMessageIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) }
                Button(
                    onClick = {
                        scope.launch {
                            savingContact = true
                            contactMessage = null
                            contactMessageIsError = false
                            contactError = null
                            resultOf {
                                container.auth.updatePrivateContact(
                                    PrivateContactInputDto(
                                        firstName = firstName.trim(),
                                        lastName = lastName.trim(),
                                        phoneE164 = phone.trim(),
                                        addressCountryCode = selectedCountry?.code.orEmpty(),
                                        addressCityId = selectedCity?.id.orEmpty(),
                                        addressRegionName = region.trim(),
                                        addressDistrictName = district.trim(),
                                        addressWellKnownPlace = wellKnownPlace.trim(),
                                        addressStreetType = streetType.trim(),
                                        addressStreetName = streetName.trim(),
                                        addressStreetNumber = streetNumber.trim(),
                                        addressBuildingName = buildingName.trim(),
                                        addressBlockTower = blockTower.trim(),
                                        addressEntranceGate = entranceGate.trim(),
                                        addressFloorNumber = floor.trim(),
                                        addressUnitSuite = unitSuite.trim(),
                                        addressPostalCode = postalCode.trim(),
                                        addressPOBox = poBox.trim(),
                                        addressNearbyLandmark = nearbyLandmark.trim(),
                                        addressLandmarkDetails = landmarkDetails.trim(),
                                        addressWrittenDirections = writtenDirections.trim(),
                                        addressAccessInstructions = accessInstructions.trim(),
                                        addressNotes = addressNotes.trim(),
                                        addressPlusCode = plusCode.trim(),
                                        addressWhat3Words = what3words.trim(),
                                    ),
                                )
                            }.fold(
                                onSuccess = { saved ->
                                    firstName = saved.firstName
                                    lastName = saved.lastName
                                    phone = saved.phoneE164
                                    phoneVerified = saved.phoneVerified
                                    savedAddressCountryCode = saved.addressCountryCode
                                    savedAddressCityId = saved.addressCityId
                                    contactMessage = "Private address and contact details saved."
                                    contactMessageIsError = false
                                },
                                onFailure = {
                                    contactMessage = it.message ?: "Could not save private contact details."
                                    contactMessageIsError = true
                                },
                            )
                            savingContact = false
                        }
                    },
                    enabled = session != null && !loadingContact && !savingContact && contactError == null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (savingContact) CircularProgressIndicator(Modifier.size(18.dp))
                    else Text("Save private address & contact details")
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AddressSection(
    title: String,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 40.dp).clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = if (expanded) "Collapse" else "Expand", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AnimatedVisibility(expanded) {
                Column(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(2.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun AddressLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun AddressField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    mono: Boolean = false,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AddressLabel(label)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = if (placeholder.isNotBlank()) ({ Text(placeholder) }) else null,
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = if (mono) MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace) else MaterialTheme.typography.bodyMedium,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AddressChoiceRow(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(onClick = onClick).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (selected) Icon(Icons.Outlined.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
