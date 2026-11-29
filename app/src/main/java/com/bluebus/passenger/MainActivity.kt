package com.bluebus.passenger

import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private val blue = Color.rgb(18, 100, 197)
    private val darkBlue = Color.rgb(7, 59, 120)
    private val lightBg = Color.rgb(245, 249, 255)

    private lateinit var contentContainer: LinearLayout
    private lateinit var sponsoredContainer: LinearLayout
    private lateinit var resultsContainer: LinearLayout
    private lateinit var scrollView: ScrollView

    private val bottomItems = mutableMapOf<String, TextView>()
    private var routeMap: MapView? = null
    
private var currentPage: String? = null
private val pageHistory = mutableListOf<String>()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = packageName

        window.statusBarColor = darkBlue
        window.navigationBarColor = darkBlue

        val root = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    setBackgroundColor(Color.WHITE)
    fitsSystemWindows = true
}

        root.addView(createHeader(), matchWidth())

        scrollView = ScrollView(this)

        contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 14, 16, 20)
            setBackgroundColor(lightBg)
        }

        scrollView.addView(contentContainer)

        root.addView(
            scrollView,
            LinearLayout.LayoutParams( -1, 0, 1f)
        )

        root.addView(createBottomBar(), matchWidth())

        setContentView(createSplashScreen())

        Handler(Looper.getMainLooper()).postDelayed({
            if (!isFinishing && !isDestroyed) {
                setContentView(root)
                showPage("Home")
            }
        }, 2500)
    }

    
override fun onBackPressed() {
    if (pageHistory.isNotEmpty()) {
        val previousPage = pageHistory.removeAt(
            pageHistory.lastIndex
        )
        currentPage = previousPage
        renderPage(previousPage)
    } else {
        super.onBackPressed()
    }
}

    // पहली स्क्रीन
    private fun createSplashScreen(): ImageView {
        return ImageView(this).apply {
            setImageResource(R.drawable.bluebus_splash_art)
            scaleType = ImageView.ScaleType.FIT_XY
        }
    }

    // सभी पेजों का Header
    private fun createHeader(): LinearLayout {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(10, 12, 10, 12)
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(darkBlue, blue)
            ).apply {
                cornerRadius = 20f
            }
        }

        val menu = TextView(this).apply {
            text = "☰"
            textSize = 29f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setOnClickListener { showMoreOptions(it) }
        }

        header.addView(menu, LinearLayout.LayoutParams(46, -2))

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_bluebus_full)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }

        header.addView(logo, LinearLayout.LayoutParams(54, 54))

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(10, 0, 0, 0)
        }

        val title = TextView(this).apply {
            text = "BlueBus"
            textSize = 25f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        }

        val tagline = TextView(this).apply {
            text = "हर बस की जानकारी, अब एक जगह!"
            textSize = 11f
            setTextColor(Color.WHITE)
        }

        brand.addView(title)
        brand.addView(tagline)

        header.addView(
            brand,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        return header
    }

    // पांच Bottom Menu बटन
    private fun createBottomBar(): LinearLayout {
        bottomItems.clear()

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.WHITE)
            setPadding(3, 7, 3, 7)
        }

        addBottomItem(bar, "Home", "🏠", "होम") {
            showPage("Home")
        }

        addBottomItem(bar, "Bus Search", "🔍", "खोज") {
            showPage("Bus Search")
        }

        addBottomItem(bar, "Notifications", "🔔", "सूचना") {
            showPage("Notifications")
        }

        addBottomItem(bar, "Profile", "👤", "प्रोफाइल") {
            showPage("Profile")
        }

        addBottomItem(bar, "More Option", "☰", "More Option") {
            showMoreOptions(it)
        }

        return bar
    }

    private fun addBottomItem(
        bar: LinearLayout,
        key: String,
        emoji: String,
        label: String,
        action: (View) -> Unit
    ) {
        val item = TextView(this).apply {
            text = "$emoji\n$label"
            textSize = 10f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setPadding(2, 9, 2, 9)
            setOnClickListener { action(it) }
        }

        bottomItems[key] = item

        bar.addView(
            item,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        updateBottomStyle(item, key == "Home", key)
    }

    private fun updateBottomStyle(
        item: TextView,
        active: Boolean,
        key: String
    ) {
        val normalColor = when (key) {
            "Home" -> Color.rgb(205, 235, 255)
            "Bus Search" -> Color.rgb(215, 248, 225)
            "Notifications" -> Color.rgb(255, 230, 195)
            "Profile" -> Color.rgb(225, 215, 255)
            else -> Color.rgb(255, 225, 235)
        }

        item.setTextColor(darkBlue)
        item.background = roundedBackground(
            if (active) Color.YELLOW else normalColor, 12
        )
    }

    private fun setActiveBottom(key: String) {
        bottomItems.forEach { (name, item) ->
            updateBottomStyle(item, name == key, name)
        }
    }

    // More Option सूची
    private fun showMoreOptions(anchor: View) {
        val popup = PopupMenu(this, anchor)

        listOf(
            "About BlueBus",
            "Contact Us",
            "Help & Support",
            "Privacy Policy",
            "Terms & Conditions",
            "Share App",
            "Rate App"
        ).forEach {
            popup.menu.add(it)
        }

        popup.setOnMenuItemClickListener {
            if (it.title == "Share App") {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "BlueBus - हर बस की जानकारी, अब एक जगह!"
                    )
                }
                startActivity(Intent.createChooser(share, "ऐप शेयर करें"))
            } else {
                showInfoPage(
                    it.title.toString(),
                    "यह सुविधा जल्द उपलब्ध होगी।"
                )
            }
            true
        }

        popup.show()
    }

    // पेज बदलना
    
private fun showPage(name: String) {
    if (currentPage != null && currentPage != name) {
        pageHistory.add(currentPage!!)
    }

    currentPage = name
    renderPage(name)
}

private fun renderPage(name: String) {
    contentContainer.removeAllViews()
    scrollView.scrollTo(0, 0)

    setActiveBottom(
        when (name) {
            "Home" -> "Home"
            "Bus Search" -> "Bus Search"
            "Notifications" -> "Notifications"
            "Profile" -> "Profile"
            else -> ""
        }
    )

    when (name) {
        "Home" -> createHomePage()
        "Bus Search" -> createSearchPage()
        "View Route" -> createRoutePage()
        "Bus Stop" -> createBusStopPage()
        "City Photos" -> createCityPhotosPage()
        "Facilities" -> createFacilitiesPage()
        else -> showInfoPage(
            name,
            "इस पेज की जानकारी जल्द उपलब्ध होगी।"
        )
    }
}


    // दूसरी स्क्रीन: Home
    private fun createHomePage() {
        val banner = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(8, 8, 8, 8)
            background = roundedBackground(Color.WHITE, 16)
        }

        val photo = ImageView(this).apply {
    setImageResource(R.drawable.bluebus_bus_photo)
    scaleType = ImageView.ScaleType.FIT_CENTER
    adjustViewBounds = true
}

banner.addView(
    photo,
    LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT)
)

        val slogan = TextView(this).apply {
            text = "सफर अब और भी आसान!"
            textSize = 23f
            setTextColor(darkBlue)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(4, 10, 4, 10)
        }

        banner.addView(slogan)
        contentContainer.addView(banner, matchWidth())
        addPhotoGallery("home", "🏠 होम पेज की फोटो")

        addHeading("बस सेवाएँ")

        addTileRow(
            "🚌\nबस रूट", "🕒\nसमय सारणी",
            "Bus Route", "Timetable",
            Color.rgb(205, 235, 255),
            Color.rgb(210, 245, 220)
        )

        addTileRow(
            "📍\nबस स्टॉप", "₹\nकिराया",
            "Bus Stop", "Fare",
            Color.rgb(255, 225, 190),
            Color.rgb(255, 240, 175)
        )

        addTileRow(
            "🔍\nबस खोजें", "🛣️\nरूट देखें",
            "Bus Search", "View Route",
            Color.rgb(220, 215, 255),
            Color.rgb(255, 215, 225)
        )

        addTileRow(
            "🌆\nशहर और पर्यटन", "💺\nबस सुविधाएँ",
            "City Photos", "Facilities",
            Color.rgb(205, 240, 235),
            Color.rgb(255, 230, 205)
        )

        addHeading("लोकप्रिय रूट")
        addPopularRoute("भोपाल → इंदौर")
        addPopularRoute("भोपाल → उज्जैन")

        addHeading("⭐ प्रायोजित बसें")
        addPhotoGallery("sponsored", "⭐ प्रायोजित बसों की फोटो")

        sponsoredContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        contentContainer.addView(sponsoredContainer, matchWidth())
        loadSponsoredAds()
    }

        // दो रंगीन बटन एक पंक्ति में
    private fun addTileRow(
        text1: String,
        text2: String,
        page1: String,
        page2: String,
        color1: Int,
        color2: Int
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        row.addView(
            createTile(text1, color1) {
                showPage(page1)
            },
            LinearLayout.LayoutParams(0, 105, 1f).apply {
                setMargins(4, 5, 4, 5)
            }
        )

        row.addView(
            createTile(text2, color2) {
                showPage(page2)
            },
            LinearLayout.LayoutParams(0, 105, 1f).apply {
                setMargins(4, 5, 4, 5)
            }
        )

        contentContainer.addView(row, matchWidth())
    }

    // होम पेज के रंगीन बटन
    private fun createTile(
        text: String,
        color: Int,
        action: () -> Unit
    ): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 18f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(darkBlue)
            background = roundedBackground(color, 16)
            elevation = 4f
            setOnClickListener { action() }
        }
    }

    // पेज का शीर्षक
    private fun addHeading(text: String) {
        val heading = TextView(this).apply {
            this.text = text
            textSize = 19f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(darkBlue)
            setPadding(4, 18, 4, 10)
        }

        contentContainer.addView(heading, matchWidth())
    }

    // लोकप्रिय रूट कार्ड
    private fun addPopularRoute(routeName: String) {
        val card = TextView(this).apply {
            text = "🚌  $routeName       रूट देखें  ➜"
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(darkBlue)
            setPadding(16, 18, 16, 18)
            background = roundedBackground(Color.WHITE, 14)
            elevation = 3f
            setOnClickListener {
                showPage("View Route")
            }
        }

        val params = matchWidth()
        params.setMargins(0, 5, 0, 7)
        contentContainer.addView(card, params)
    }

    // बस खोजने वाला पेज
    private fun createSearchPage() {
        addHeading("🔍 बस खोजें")

        val fromInput = createInput("कहाँ से जाना है?")
        val toInput = createInput("कहाँ तक जाना है?")

        contentContainer.addView(fromInput, matchWidth())

        val gap1 = View(this)
        contentContainer.addView(gap1, LinearLayout.LayoutParams(1, 10))

        contentContainer.addView(toInput, matchWidth())

        val searchButton = createButton("बस खोजें", blue)

        searchButton.setOnClickListener {
            val from = fromInput.text.toString().trim()
            val to = toInput.text.toString().trim()

            if (from.isBlank() || to.isBlank()) {
                fromInput.error = if (from.isBlank()) {
                    "शुरुआती स्थान लिखें"
                } else null

                toInput.error = if (to.isBlank()) {
                    "गंतव्य स्थान लिखें"
                } else null
            } else {
                showSearchResults(from, to)
            }
        }

        contentContainer.addView(searchButton, matchWidth())

        addHeading("लोकप्रिय रूट")
        addPopularRoute("भोपाल → इंदौर")
        addPopularRoute("इंदौर → उज्जैन")
    }

    
// खोज के परिणाम
private fun showSearchResults(from: String, to: String) {
    contentContainer.removeAllViews()

    addHeading("🚌 बस खोज परिणाम")

    val info = TextView(this).apply {
        text = "$from  →  $to"
        textSize = 18f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(darkBlue)
        setPadding(8, 12, 8, 12)
    }

    contentContainer.addView(info, matchWidth())

    val loading = TextView(this).apply {
        text = "बसों की जानकारी खोजी जा रही है..."
        textSize = 15f
        setTextColor(Color.DKGRAY)
        setPadding(15, 20, 15, 20)
        background = roundedBackground(Color.WHITE, 14)
    }

    contentContainer.addView(loading, matchWidth())

    BusRouteRepository.findRoutes(
        from = from,
        to = to,
        onSuccess = { routes ->
            runOnUiThread {
                contentContainer.removeAllViews()

                addHeading("🚌 बस खोज परिणाम")
                addPhotoGallery("bus_search", "🚌 बसों की गैलरी")

                contentContainer.addView(info, matchWidth())

                if (routes.isEmpty()) {
                    val empty = TextView(this).apply {
                        text = "इस रूट पर अभी कोई सत्यापित बस उपलब्ध नहीं है।"
                        textSize = 15f
                        setTextColor(Color.DKGRAY)
                        setPadding(15, 20, 15, 20)
                        background = roundedBackground(Color.WHITE, 14)
                    }

                    contentContainer.addView(empty, matchWidth())
                } else {
                    routes.forEach { route ->

                        val card = LinearLayout(this).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(15, 15, 15, 15)
                            background = roundedBackground(Color.WHITE, 14)
                            elevation = 3f
                        }

val photo = ImageView(this).apply {
    scaleType = ImageView.ScaleType.CENTER_CROP
    setImageResource(R.drawable.bluebus_bus_photo)
    adjustViewBounds = true
}

card.addView(
    photo,
    LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        dp(180)
    )
)

route.imageUrl?.takeIf { it.isNotBlank() }?.let { imageUrl ->
    PassengerMediaRepository.loadImage(
        mediaUrl = imageUrl,
        onSuccess = { bitmap ->
            photo.setImageBitmap(bitmap)
        },
        onError = {
            photo.visibility = View.GONE
        }
    )
} ?: run {
    photo.visibility = View.GONE
}

                        fun addLine(value: String, size: Float = 15f) {
                            val textView = TextView(this).apply {
                                text = value
                                textSize = size
                                setTextColor(darkBlue)
                                setPadding(0, 5, 0, 5)
                            }
                            card.addView(textView, matchWidth())
                        }

                        addLine("🚌 ${route.busName}", 19f)
                        addLine("ऑपरेटर: ${route.operatorName}")
                        addLine("रूट: ${route.startPoint} → ${route.endPoint}")
                        addLine("स्टॉप: ${route.stops.joinToString(" → ")}")
                        addLine("प्रस्थान: ${route.departureTime ?: "जानकारी उपलब्ध नहीं"}")
                        addLine("पहुँचने का समय: ${route.arrivalTime ?: "जानकारी उपलब्ध नहीं"}")
                        addLine("किराया: ${route.fare ?: "जानकारी उपलब्ध नहीं"}")
                        addLine("✓ सत्यापित बस")

                        val params = matchWidth()
                        params.setMargins(0, 7, 0, 10)
                        contentContainer.addView(card, params)
                    }
                }

                val backButton = createButton("← वापस जाएँ", blue)
                backButton.setOnClickListener {
                    showPage("Bus Search")
                }
                contentContainer.addView(backButton, matchWidth())
            }
        },
        onError = { error ->
            runOnUiThread {
                contentContainer.removeAllViews()

                addHeading("बस खोज परिणाम")

                val errorText = TextView(this).apply {
                    text = "जानकारी लोड नहीं हो सकी।\n$error"
                    textSize = 15f
                    setTextColor(Color.RED)
                    setPadding(15, 20, 15, 20)
                    background = roundedBackground(Color.WHITE, 14)
                }

                contentContainer.addView(errorText, matchWidth())

                val backButton = createButton("← वापस जाएँ", blue)
                backButton.setOnClickListener {
                    showPage("Bus Search")
                }
                contentContainer.addView(backButton, matchWidth())
            }
        }
    )
}



// तीसरी स्क्रीन: Route Page
private fun createRoutePage() {
    addHeading("🛣️ बस रूट की जानकारी")

    addHeading("भोपाल → इंदौर")

    // OpenStreetMap
    val map = MapView(this)
    routeMap = map

    map.setTileSource(TileSourceFactory.MAPNIK)
    map.setMultiTouchControls(true)

    // भोपाल और इंदौर के बीच का मैप
    val bhopal = GeoPoint(23.2599, 77.4126)
    val indore = GeoPoint(22.7196, 75.8577)

    map.controller.setZoom(8.0)
    map.controller.setCenter(
        GeoPoint(22.99, 76.63)
    )

    // भोपाल मार्कर
    val bhopalMarker = Marker(map)
    bhopalMarker.position = bhopal
    bhopalMarker.title = "भोपाल"
    map.overlays.add(bhopalMarker)

    // इंदौर मार्कर
    val indoreMarker = Marker(map)
    indoreMarker.position = indore
    indoreMarker.title = "इंदौर"
    map.overlays.add(indoreMarker)

    contentContainer.addView(
        map,
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(280)
        )
    )
    addPhotoGallery("route", "🗺️ बस रूट की फोटो")

    val mapNote = TextView(this).apply {
        text = "📍 मैप पर शहरों के स्थान देखें। वास्तविक बस मार्ग की लाइन और स्टॉप के लिए सत्यापित रूट डेटा जोड़ा जाएगा।"
        textSize = 13f
        setTextColor(darkBlue)
        setPadding(10, 10, 10, 10)
    }
    contentContainer.addView(mapNote, matchWidth())

    // समय सारणी
    addHeading("🕒 बस की समय-सारणी")

    addTimetableRow(
        "पहुँचने का समय",
        "बस स्टॉप",
        "प्रस्थान समय"
    )

    addTimetableRow(
        "—",
        "भोपाल",
        "08:00 AM"
    )

    addTimetableRow(
        "09:00 AM",
        "सीहोर",
        "09:05 AM"
    )

    addTimetableRow(
        "12:30 PM",
        "देवास",
        "12:35 PM"
    )

    addTimetableRow(
        "02:00 PM",
        "इंदौर",
        "—"
    )

    val note = TextView(this).apply {
        text = "नोट: समय-सारणी केवल नमूना है। वास्तविक समय एडमिन द्वारा सत्यापित करके प्रकाशित किया जाएगा।"
        textSize = 13f
        setTextColor(Color.DKGRAY)
        setPadding(12, 15, 12, 15)
        background = roundedBackground(Color.WHITE, 12)
    }

    contentContainer.addView(note, matchWidth())

    val backButton = createButton("← वापस जाएँ", blue)
    backButton.setOnClickListener {
        showPage("Home")
    }
    contentContainer.addView(backButton, matchWidth())
}


private fun createBusStopPage() {
    addHeading("📍 बस स्टॉप की जानकारी")

    val info = TextView(this).apply {
        text = "बस स्टैंड, बस स्टॉप और यात्रियों के चढ़ने-उतरने के स्थानों की फोटो यहाँ देखें।"
        textSize = 15f
        setTextColor(darkBlue)
        setPadding(12, 12, 12, 12)
        background = roundedBackground(Color.WHITE, 12)
    }

    contentContainer.addView(info, matchWidth())

    addPhotoGallery(
        "bus_stop",
        "📍 बस स्टॉप और बस स्टैंड की फोटो"
    )
}

private fun createCityPhotosPage() {
    addHeading("🌆 शहर और पर्यटन स्थल")

    val info = TextView(this).apply {
        text = "शहरों, गाँवों और पर्यटन स्थलों की फोटो देखें।"
        textSize = 15f
        setTextColor(darkBlue)
        setPadding(12, 12, 12, 12)
        background = roundedBackground(Color.WHITE, 12)
    }

    contentContainer.addView(info, matchWidth())

    addPhotoGallery(
        "city",
        "🌄 शहर और पर्यटन स्थल की फोटो"
    )
}

private fun createFacilitiesPage() {
    addHeading("💺 बस की सुविधाएँ")

    val info = TextView(this).apply {
        text = "बस की सीटें, AC, चार्जिंग पॉइंट, आरामदायक इंटीरियर और अन्य सुविधाओं की फोटो देखें।"
        textSize = 15f
        setTextColor(darkBlue)
        setPadding(12, 12, 12, 12)
        background = roundedBackground(Color.WHITE, 12)
    }

    contentContainer.addView(info, matchWidth())

    addPhotoGallery(
        "facility",
        "💺 बस की सुविधाओं की फोटो"
    )
}

// समय-सारणी की एक पंक्ति
private fun addTimetableRow(
    arrival: String,
    stop: String,
    departure: String
) {
    val row = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(5, 13, 5, 13)
        background = roundedBackground(Color.WHITE, 10)
    }

    fun cell(value: String, weight: Float): TextView {
        return TextView(this).apply {
            text = value
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(darkBlue)
            typeface = Typeface.DEFAULT_BOLD
        }.also {
            row.addView(
                it,
                LinearLayout.LayoutParams(0, -2, weight)
            )
        }
    }

    cell(arrival, 1f)
    cell(stop, 1.2f)
    cell(departure, 1f)

    val params = matchWidth()
    params.setMargins(0, 3, 0, 3)
    contentContainer.addView(row, params)
}

// स्क्रीन की ऊँचाई के अनुसार dp
private fun dp(value: Int): Int {
    return (value * resources.displayMetrics.density).toInt()
}


    private fun addRouteDetail(label: String, value: String) {
        val card = TextView(this).apply {
            text = "$label\n$value"
            textSize = 16f
            setTextColor(darkBlue)
            setPadding(15, 12, 15, 12)
            background = roundedBackground(Color.WHITE, 12)
        }

        val params = matchWidth()
        params.setMargins(0, 4, 0, 4)
        contentContainer.addView(card, params)
    }

    // सामान्य जानकारी वाला पेज
    private fun showInfoPage(title: String, description: String) {
        contentContainer.removeAllViews()

        addHeading(title)

        val text = TextView(this).apply {
            this.text = description
            textSize = 16f
            setTextColor(Color.DKGRAY)
            setPadding(15, 20, 15, 20)
            background = roundedBackground(Color.WHITE, 14)
        }

        contentContainer.addView(text, matchWidth())
    }

        // टेक्स्ट इनपुट बॉक्स
    private fun createInput(hintText: String): EditText {
        return EditText(this).apply {
            hint = hintText
            textSize = 16f
            setTextColor(Color.BLACK)
            setHintTextColor(Color.GRAY)
            setSingleLine(true)
            setPadding(15, 12, 15, 12)
            background = roundedBackground(Color.WHITE, 12)
        }
    }

    // सामान्य बटन
    private fun createButton(
        buttonText: String,
        color: Int
    ): Button {
        return Button(this).apply {
            text = buttonText
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = roundedBackground(color, 14)
            isAllCaps = false
        }
    }

    // गोल कोनों वाला बैकग्राउंड
    private fun roundedBackground(
        color: Int,
        radius: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius * resources.displayMetrics.density
        }
    }

    // पूरी चौड़ाई का Layout
    private fun matchWidth(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    
    // Firestore से प्रकाशित कैटेगरी फोटो दिखाना
    
private fun addPhotoGallery(
    category: String,
    heading: String
) {
    val galleryContainer = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
    }

    contentContainer.addView(galleryContainer, matchWidth())

    val title = TextView(this).apply {
        text = heading
        textSize = 19f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(darkBlue)
        setPadding(4, 18, 4, 10)
    }
    galleryContainer.addView(title)

    val loading = TextView(this).apply {
        text = "फोटो लोड हो रही हैं..."
        textSize = 14f
        setTextColor(Color.GRAY)
        setPadding(10, 12, 10, 12)
    }
    galleryContainer.addView(loading)

    PassengerMediaRepository.loadCategoryImages(category) { items, error ->
        runOnUiThread {
            galleryContainer.removeView(loading)

            if (error != null || items.isEmpty()) {
                val empty = TextView(this).apply {
                    text = if (error != null) {
                        "फोटो अभी लोड नहीं हो सकीं।"
                    } else {
                        "अभी कोई फोटो प्रकाशित नहीं है।"
                    }
                    setTextColor(Color.GRAY)
                    setPadding(10, 12, 10, 12)
                }
                galleryContainer.addView(empty)
                return@runOnUiThread
            }

            items.forEach { item ->
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(10), dp(10), dp(10), dp(10))
                    background = roundedBackground(Color.WHITE, 14)
                    elevation = dp(3).toFloat()
                }

                val photo = ImageView(this).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                }

                card.addView(
                    photo,
                    LinearLayout.LayoutParams(-1, dp(180))
                )

                val name = TextView(this).apply {
                    text = item.title
                    textSize = 16f
                    typeface = Typeface.DEFAULT_BOLD
                    setTextColor(darkBlue)
                    setPadding(dp(5), dp(9), dp(5), dp(5))
                }

                card.addView(name)

                val params = matchWidth()
                params.setMargins(0, dp(6), 0, dp(10))
                galleryContainer.addView(card, params)

                PassengerMediaRepository.loadImage(
                    item.imageUrl,
                    onSuccess = { bitmap ->
                        photo.setImageBitmap(bitmap)
                    },
                    onError = {
                        card.visibility = View.GONE
                    }
                )
            }
        }
    }
}


    // Sponsored Ads लोड करना
    private fun loadSponsoredAds() {
        sponsoredContainer.removeAllViews()

        val loading = TextView(this).apply {
            text = "प्रायोजित बसें लोड हो रही हैं..."
            textSize = 14f
            setTextColor(Color.GRAY)
            setPadding(12, 15, 12, 15)
        }

        sponsoredContainer.addView(loading, matchWidth())

        try {
            SponsoredAdRepository.loadApprovedAds(
                placement = "home",
                onSuccess = { ads ->
                    runOnUiThread {
                        sponsoredContainer.removeAllViews()

                        if (ads.isEmpty()) {
                            val empty = TextView(this).apply {
                                text = "अभी कोई प्रायोजित बस उपलब्ध नहीं है।"
                                textSize = 14f
                                setTextColor(Color.GRAY)
                                setPadding(12, 15, 12, 15)
                            }

                            sponsoredContainer.addView(
                                empty,
                                matchWidth()
                            )
                        } else {
                            ads.forEach { ad ->
                                val adCard = SponsoredAdUi.createCard(
                                    this,
                                    ad
                                )

                                sponsoredContainer.addView(
                                    adCard,
                                    matchWidth()
                                )
                            }
                        }
                    }
                },
                onError = { error ->
                    runOnUiThread {
                        sponsoredContainer.removeAllViews()

                        val errorText = TextView(this).apply {
                            text = "विज्ञापन अभी लोड नहीं हो पाए।"
                            textSize = 14f
                            setTextColor(Color.GRAY)
                            setPadding(12, 15, 12, 15)
                        }

                        sponsoredContainer.addView(
                            errorText,
                            matchWidth()
                        )
                    }
                }
            )
        } catch (e: Exception) {
            sponsoredContainer.removeAllViews()

            val errorText = TextView(this).apply {
                text = "विज्ञापन अभी उपलब्ध नहीं हैं।"
                textSize = 14f
                setTextColor(Color.GRAY)
                setPadding(12, 15, 12, 15)
            }

            sponsoredContainer.addView(errorText, matchWidth())
        }
    }

        override fun onResume() {
        super.onResume()
        routeMap?.onResume()
    }

    override fun onPause() {
        routeMap?.onPause()
        super.onPause()
    }
}
