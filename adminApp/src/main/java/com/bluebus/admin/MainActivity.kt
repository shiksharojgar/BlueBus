
package com.bluebus.admin

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.EditText
import android.widget.Button
import android.widget.Toast

import android.content.Intent
import android.net.Uri
import android.graphics.Bitmap
import android.view.View
import android.widget.ImageView

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : Activity() {

    private val navy = Color.rgb(16, 48, 91)
    private val blue = Color.rgb(28, 110, 190)
    private val dark = Color.rgb(35, 48, 65)
    private val light = Color.rgb(242, 247, 252)

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }
    
private var selectedPhotoUri: Uri? = null
private var uploadedPhotoRef: String = ""
private lateinit var photoPreview: ImageView
private lateinit var busNameInput: EditText
private lateinit var operatorInput: EditText
private lateinit var startInput: EditText
private lateinit var endInput: EditText
private lateinit var stopsInput: EditText
private lateinit var departureInput: EditText
private lateinit var arrivalInput: EditText
private lateinit var fareInput: EditText
    
private var photoManagerSelectedUri: Uri? = null
private var photoManagerCategory: String = ""
private var photoManagerLabel: String = ""
private lateinit var photoManagerPreview: ImageView
private lateinit var photoManagerTitleInput: EditText
    
    

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser != null) {
            verifyAdmin()
        } else {
            showLogin()
        }
    }

    private fun showLogin() {
        val main = LinearLayout(this)
        main.orientation = LinearLayout.VERTICAL
        main.gravity = Gravity.CENTER
        main.setPadding(dp(24), dp(25), dp(24), dp(25))
        main.setBackgroundColor(light)

        val title = TextView(this)
        title.text = "🚌 BlueBus Admin"
        title.textSize = 28f
        title.setTextColor(navy)
        title.typeface = Typeface.DEFAULT_BOLD
        title.gravity = Gravity.CENTER

        val subtitle = TextView(this)
        subtitle.text = "एडमिन लॉगिन"
        subtitle.textSize = 19f
        subtitle.setTextColor(dark)
        subtitle.gravity = Gravity.CENTER
        subtitle.setPadding(0, dp(15), 0, dp(25))

        val email = EditText(this)
        email.hint = "Admin Email"
        email.textSize = 16f
        email.inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        email.setSingleLine(true)
        email.setPadding(dp(14), dp(12), dp(14), dp(12))
        email.background = rounded(Color.WHITE, 12)

        val emailParams = LinearLayout.LayoutParams(-1, dp(55))
        emailParams.bottomMargin = dp(14)

        val password = EditText(this)
        password.hint = "Password"
        password.textSize = 16f
        password.inputType =
            InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_VARIATION_PASSWORD
        password.setSingleLine(true)
        password.setPadding(dp(14), dp(12), dp(14), dp(12))
        password.background = rounded(Color.WHITE, 12)

        val passwordParams = LinearLayout.LayoutParams(-1, dp(55))
        passwordParams.bottomMargin = dp(20)

        val login = Button(this)
        login.text = "LOGIN"
        login.textSize = 16f
        login.setTextColor(Color.WHITE)
        login.background = rounded(navy, 12)

        val loginParams = LinearLayout.LayoutParams(-1, dp(55))
        loginParams.bottomMargin = dp(15)

        val message = TextView(this)
        message.text = "केवल अधिकृत एडमिन को प्रवेश मिलेगा।"
        message.textSize = 13f
        message.setTextColor(Color.DKGRAY)
        message.gravity = Gravity.CENTER

        main.addView(title)
        main.addView(subtitle)
        main.addView(email, emailParams)
        main.addView(password, passwordParams)
        main.addView(login, loginParams)
        main.addView(message)

        setContentView(main)

        login.setOnClickListener {
            val emailText = email.text.toString().trim()
            val passwordText = password.text.toString()

            if (emailText.isEmpty() || passwordText.isEmpty()) {
                Toast.makeText(
                    this,
                    "ईमेल और पासवर्ड भरें",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            login.isEnabled = false
            login.text = "जाँच हो रही है..."

            auth.signInWithEmailAndPassword(
                emailText,
                passwordText
            ).addOnSuccessListener {
                verifyAdmin()
            }.addOnFailureListener { error ->
                login.isEnabled = true
                login.text = "LOGIN"

                Toast.makeText(
                    this,
                    "लॉगिन असफल: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun verifyAdmin() {
        val user = auth.currentUser

        if (user == null) {
            showLogin()
            return
        }

        db.collection("admins")
            .document(user.uid)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists() &&
                    document.getBoolean("active") == true
                ) {
                    showDashboard()
                } else {
                    auth.signOut()
                    showLogin()

                    Toast.makeText(
                        this,
                        "आपको Admin की अनुमति नहीं है।",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            .addOnFailureListener { error ->
                auth.signOut()
                showLogin()

                Toast.makeText(
                    this,
                    "Admin जाँच असफल: ${error.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    
private fun showDashboard() {
    val scroll = ScrollView(this)
    scroll.setBackgroundColor(Color.rgb(238, 245, 255))

    val main = LinearLayout(this)
    main.orientation = LinearLayout.VERTICAL
    main.setPadding(dp(16), dp(18), dp(16), dp(28))
    scroll.addView(main)
    setContentView(scroll)

    val header = LinearLayout(this)
    header.orientation = LinearLayout.VERTICAL
    header.gravity = Gravity.CENTER
    header.setPadding(dp(18), dp(25), dp(18), dp(25))
    header.background = gradient(
        Color.rgb(0, 38, 120),
        Color.rgb(0, 125, 230),
        24
    )

    val title = TextView(this)
    title.text = "🚌 BlueBus"
    title.textSize = 32f
    title.setTextColor(Color.WHITE)
    title.typeface = Typeface.DEFAULT_BOLD
    title.gravity = Gravity.CENTER

    val subtitle = TextView(this)
    subtitle.text = "ADMIN DASHBOARD"
    subtitle.textSize = 19f
    subtitle.setTextColor(Color.YELLOW)
    subtitle.typeface = Typeface.DEFAULT_BOLD
    subtitle.gravity = Gravity.CENTER
    subtitle.setPadding(0, dp(7), 0, dp(5))

    val tagline = TextView(this)
    tagline.text = "सुरक्षित • संगठित • स्मार्ट यात्रा"
    tagline.textSize = 14f
    tagline.setTextColor(Color.WHITE)
    tagline.gravity = Gravity.CENTER

    header.addView(title)
    header.addView(subtitle)
    header.addView(tagline)

    main.addView(header, LinearLayout.LayoutParams(-1, dp(155)))

    val welcome = TextView(this)
    welcome.text = "नमस्ते, एडमिन 👋"
    welcome.textSize = 23f
    welcome.setTextColor(navy)
    welcome.typeface = Typeface.DEFAULT_BOLD
    welcome.setPadding(0, dp(22), 0, dp(8))
    main.addView(welcome)

    val logout = Button(this)
    logout.text = "लॉगआउट"
    logout.setTextColor(Color.WHITE)
    logout.background = rounded(Color.rgb(190, 35, 50), 12)
    logout.setOnClickListener {
        auth.signOut()
        showLogin()
    }
    main.addView(logout)

    val info = TextView(this)
    info.text = "BlueBus सेवा का प्रबंधन यहाँ से करें।"
    info.textSize = 14f
    info.setTextColor(dark)
    info.setPadding(0, dp(10), 0, dp(5))
    main.addView(info)

    addSection(main, "⭐ मुख्य प्रबंधन")

    addMenu(main, "🚌  बस प्रबंधन",
        "बस की जानकारी जोड़ें और अपडेट करें")

    addMenu(main, "👨‍✈️  ऑपरेटर सत्यापन",
        "ऑपरेटर की जानकारी और दस्तावेज जाँचें")

    addMenu(main, "🗺️  रूट प्रबंधन",
        "शुरुआती स्थान, अंतिम स्थान और रास्ता जोड़ें")

    addMenu(main, "📍  स्टॉप प्रबंधन",
        "शहर, गाँव और बस स्टॉप का क्रम तय करें")

    addMenu(main, "🕒  समय-सारणी",
        "आगमन और प्रस्थान का समय दर्ज करें")

    addMenu(main, "💰  किराया प्रबंधन",
        "बस का किराया और यात्रा विवरण दर्ज करें")

    addSection(main, "🛡️ अनुमति और निगरानी")

    addMenu(main, "✅  Pending Approvals",
        "नई बसों, ऑपरेटरों और रूट की मंजूरी")

    addMenu(main, "📋  प्रकाशित जानकारी",
        "ऐप में दिखाई जा रही जानकारी देखें")

    addMenu(main, "📊  Audit Log",
        "एडमिन द्वारा किए गए बदलावों का रिकॉर्ड")
    addSection(main, "🖼️ फोटो प्रबंधन")

addMenu(main, "🖼️ फोटो मैनेजमेंट",
    "सातों जगह की फोटो जोड़ें, प्रकाशित करें और हटाएँ")
}

 
private fun openBusRouteForm() {
    selectedPhotoUri = null
    uploadedPhotoRef = ""

    val scroll = ScrollView(this)
    val form = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(18), dp(18), dp(25))
        setBackgroundColor(light)
    }

    scroll.addView(form)
    setContentView(scroll)

    val title = TextView(this).apply {
        text = "🚌 बस और रूट जोड़ें"
        textSize = 24f
        setTextColor(navy)
        typeface = Typeface.DEFAULT_BOLD
    }
    form.addView(title)

    fun addField(hint: String): EditText {
        val field = EditText(this).apply {
            this.hint = hint
            textSize = 16f
            setSingleLine(true)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = rounded(Color.WHITE, 10)
        }
        val params = LinearLayout.LayoutParams(-1, dp(55))
        params.setMargins(0, dp(7), 0, dp(7))
        form.addView(field, params)
        return field
    }

    busNameInput = addField("बस का नाम")
    operatorInput = addField("ऑपरेटर का नाम")
    startInput = addField("शुरुआती शहर / गाँव")
    endInput = addField("अंतिम शहर / गाँव")

    stopsInput = addField(
        "बीच के स्टॉप अल्पविराम से लिखें"
    )

    departureInput = addField("प्रस्थान समय")
    arrivalInput = addField("पहुँचने का समय")
    fareInput = addField("किराया रुपये में")

    val photoTitle = TextView(this).apply {
        text = "📷 बस की फोटो"
        textSize = 18f
        setTextColor(navy)
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(15), 0, dp(8))
    }
    form.addView(photoTitle)

    photoPreview = ImageView(this).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        background = rounded(Color.WHITE, 12)
        setImageResource(android.R.drawable.ic_menu_camera)
    }

    form.addView(
        photoPreview,
        LinearLayout.LayoutParams(-1, dp(190))
    )

    val choosePhoto = Button(this).apply {
        text = "गैलरी से फोटो चुनें"
        isAllCaps = false
    }
    form.addView(choosePhoto)

    choosePhoto.setOnClickListener {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }
        startActivityForResult(intent, 501)
    }

    val saveButton = Button(this).apply {
        text = "फोटो और बस रूट सेव करें"
        isAllCaps = false
    }
    form.addView(saveButton)

    val backButton = Button(this).apply {
        text = "← डैशबोर्ड पर वापस जाएँ"
        isAllCaps = false
    }
    form.addView(backButton)

    backButton.setOnClickListener {
        showDashboard()
    }

    saveButton.setOnClickListener {
        val busName = busNameInput.text.toString().trim()
        val operator = operatorInput.text.toString().trim()
        val start = startInput.text.toString().trim()
        val end = endInput.text.toString().trim()

        if (
            busName.isBlank() ||
            operator.isBlank() ||
            start.isBlank() ||
            end.isBlank()
        ) {
            Toast.makeText(
                this,
                "बस, ऑपरेटर और दोनों स्थान भरें।",
                Toast.LENGTH_LONG
            ).show()
            return@setOnClickListener
        }

        saveButton.isEnabled = false
        saveButton.text = "सेव हो रहा है..."

        fun saveRoute(photoRef: String) {
            val routeId = db.collection("bus_routes")
                .document().id

            val stops = mutableListOf<String>()
            stops.add(start)

            stopsInput.text.toString()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .forEach { stops.add(it) }

            stops.add(end)

            val routeData = hashMapOf<String, Any>(
                "routeId" to routeId,
                "busName" to busName,
                "operatorName" to operator,
                "startPoint" to start,
                "endPoint" to end,
                "stops" to stops,
                "departureTime" to departureInput.text.toString().trim(),
                "arrivalTime" to arrivalInput.text.toString().trim(),
                "fare" to fareInput.text.toString().trim(),
                "imageUrl" to photoRef,
                "isVerified" to false,
                "status" to "pending",
                "source" to "admin",
                "lastVerifiedDate" to "",
                "createdAt" to System.currentTimeMillis()
            )

            db.collection("bus_routes")
                .document(routeId)
                .set(routeData)
                .addOnSuccessListener {
                    Toast.makeText(
                        this,
                        "बस और रूट सेव हो गया। मंजूरी के बाद प्रकाशित करें।",
                        Toast.LENGTH_LONG
                    ).show()
                    showDashboard()
                }
                .addOnFailureListener { error ->
                    saveButton.isEnabled = true
                    saveButton.text = "फोटो और बस रूट सेव करें"

                    Toast.makeText(
                        this,
                        "सेव नहीं हुआ: ${error.localizedMessage}",
                        Toast.LENGTH_LONG
                    ).show()
                }
        }

        val photoUri = selectedPhotoUri

        if (photoUri == null) {
            saveRoute("")
        } else {
            AdminMediaRepository.uploadImage(
                this,
                photoUri
            ) { mediaRef, error ->
                if (mediaRef != null) {
                    uploadedPhotoRef = mediaRef
                    saveRoute(mediaRef)
                } else {
                    saveButton.isEnabled = true
                    saveButton.text = "फोटो और बस रूट सेव करें"

                    Toast.makeText(
                        this,
                        error ?: "फोटो सेव नहीं हुई।",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
}


override fun onActivityResult(
    requestCode: Int,
    resultCode: Int,
    data: Intent?
) {
    super.onActivityResult(requestCode, resultCode, data)

    if (resultCode != RESULT_OK) return

    val uri = data?.data ?: return

    when (requestCode) {
        501 -> {
            selectedPhotoUri = uri
            photoPreview.setImageURI(uri)

            Toast.makeText(
                this,
                "बस की फोटो चुन ली गई।",
                Toast.LENGTH_SHORT
            ).show()
        }

        502 -> {
            photoManagerSelectedUri = uri
            photoManagerPreview.setImageURI(uri)

            Toast.makeText(
                this,
                "फोटो चुन ली गई। अब अपलोड करें।",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}

   
private fun openPhotoCategories() {
    val scroll = ScrollView(this)
    val main = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(18), dp(16), dp(25))
        setBackgroundColor(light)
    }

    scroll.addView(main)
    setContentView(scroll)

    val title = TextView(this).apply {
        text = "🖼️ BlueBus फोटो मैनेजमेंट"
        textSize = 24f
        setTextColor(navy)
        typeface = Typeface.DEFAULT_BOLD
    }
    main.addView(title)

    val back = Button(this).apply {
        text = "← Dashboard"
        isAllCaps = false
    }
    main.addView(back)
    back.setOnClickListener { showDashboard() }

    val categories = listOf(
        Triple("home", "🏠 होम पेज बैनर", "होम पेज की मुख्य फोटो"),
        Triple("bus_search", "🚌 बस सर्च फोटो", "सर्च रिजल्ट में बस की फोटो"),
        Triple("route", "🗺️ बस रूट फोटो", "रूट और रास्ते की फोटो"),
        Triple("bus_stop", "📍 बस स्टॉप फोटो", "बस स्टैंड और स्टॉप की फोटो"),
        Triple("city", "🌆 शहर और पर्यटन स्थल", "शहर, गाँव और पर्यटन स्थल"),
        Triple("facility", "💺 बस की सुविधाएँ", "सीट, AC और बस इंटीरियर"),
        Triple("sponsored", "⭐ प्रायोजित बस फोटो", "स्पॉन्सर्ड बस और विज्ञापन")
    )

    categories.forEach { item ->
        val button = Button(this).apply {
            text = "${item.second}\n${item.third}"
            isAllCaps = false
            textSize = 16f
            setTextColor(Color.WHITE)
            background = rounded(blue, 12)
        }

        val params = LinearLayout.LayoutParams(-1, dp(72))
        params.setMargins(0, dp(8), 0, dp(8))
        main.addView(button, params)

        button.setOnClickListener {
            openPhotoManager(item.first, item.second)
        }
    }
}

private fun openPhotoManager(
    category: String,
    label: String
) {
    photoManagerCategory = category
    photoManagerLabel = label
    photoManagerSelectedUri = null

    val scroll = ScrollView(this)
    val main = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(18), dp(16), dp(25))
        setBackgroundColor(light)
    }

    scroll.addView(main)
    setContentView(scroll)

    val title = TextView(this).apply {
        text = label
        textSize = 23f
        setTextColor(navy)
        typeface = Typeface.DEFAULT_BOLD
    }
    main.addView(title)

    val back = Button(this).apply {
        text = "← फोटो कैटेगरी पर वापस जाएँ"
        isAllCaps = false
    }
    main.addView(back)
    back.setOnClickListener { openPhotoCategories() }
    
    fun formatPhotoSize(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024L ->
                String.format("%.2f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024L ->
                String.format("%.2f KB", bytes / 1024.0)
            else -> "$bytes Bytes"
        }
    }

    val storageInfo = TextView(this).apply {
        text = "📊 फोटो स्टोरेज की जानकारी लोड हो रही है..."
        textSize = 16f
        setTextColor(navy)
        setPadding(dp(14), dp(14), dp(14), dp(14))
        background = rounded(Color.WHITE, 12)
    }

    val storageParams = LinearLayout.LayoutParams(-1, -2)
    storageParams.setMargins(0, dp(12), 0, dp(12))
    main.addView(storageInfo, storageParams)

    AdminMediaRepository.loadStorageUsage { totalBytes, photoCount, error ->
        storageInfo.text = if (error != null) {
            "स्टोरेज जानकारी नहीं मिली: $error"
        } else {
            """
            📊 BlueBus फोटो स्टोरेज
            कुल फोटो: $photoCount
            कुल उपयोग: ${formatPhotoSize(totalBytes)}
            """.trimIndent()
        }
    }


    photoManagerTitleInput = EditText(this).apply {
        hint = "फोटो का नाम / विवरण लिखें"
        textSize = 16f
        setSingleLine(true)
        background = rounded(Color.WHITE, 10)
        setPadding(dp(12), dp(10), dp(12), dp(10))
    }
    main.addView(
        photoManagerTitleInput,
        LinearLayout.LayoutParams(-1, dp(55))
    )

    photoManagerPreview = ImageView(this).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        background = rounded(Color.WHITE, 12)
        setImageResource(android.R.drawable.ic_menu_camera)
    }

    main.addView(
        photoManagerPreview,
        LinearLayout.LayoutParams(-1, dp(190))
    )

    val choose = Button(this).apply {
        text = "📷 गैलरी से फोटो चुनें"
        isAllCaps = false
    }
    main.addView(choose)

    choose.setOnClickListener {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }
        startActivityForResult(intent, 502)
    }

    val upload = Button(this).apply {
        text = "⬆️ फोटो अपलोड करें"
        isAllCaps = false
    }
    main.addView(upload)

    upload.setOnClickListener {
        val uri = photoManagerSelectedUri

        if (uri == null) {
            Toast.makeText(
                this,
                "पहले गैलरी से फोटो चुनें।",
                Toast.LENGTH_SHORT
            ).show()
            return@setOnClickListener
        }

        val photoTitle = photoManagerTitleInput.text.toString().trim()

        if (photoTitle.isBlank()) {
            Toast.makeText(
                this,
                "फोटो का नाम लिखें।",
                Toast.LENGTH_SHORT
            ).show()
            return@setOnClickListener
        }

        upload.isEnabled = false
        upload.text = "फोटो अपलोड हो रही है..."

        AdminMediaRepository.uploadGalleryImage(
            this,
            uri,
            category,
            photoTitle
        ) { mediaRef, error ->

            upload.isEnabled = true
            upload.text = "⬆️ फोटो अपलोड करें"

            if (mediaRef != null) {
                photoManagerSelectedUri = null
                photoManagerTitleInput.setText("")
                photoManagerPreview.setImageResource(
                    android.R.drawable.ic_menu_camera
                )

                Toast.makeText(
                    this,
                    "फोटो अपलोड हो गई। अब प्रकाशित करें।",
                    Toast.LENGTH_LONG
                ).show()

                openPhotoManager(category, label)

            } else {
                Toast.makeText(
                    this,
                    error ?: "फोटो अपलोड नहीं हुई।",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    val listTitle = TextView(this).apply {
        text = "📚 इस कैटेगरी की फोटो"
        textSize = 20f
        setTextColor(navy)
        typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(22), 0, dp(8))
    }
    main.addView(listTitle)

    val loading = TextView(this).apply {
        text = "फोटो लोड हो रही हैं..."
        setTextColor(dark)
    }
    main.addView(loading)

    AdminMediaRepository.loadCategory(category) { items, error ->
        main.removeView(loading)

        if (error != null) {
            val errorText = TextView(this).apply {
                text = error
                setTextColor(Color.RED)
            }
            main.addView(errorText)
            return@loadCategory
        }

        if (items.isEmpty()) {
            val empty = TextView(this).apply {
                text = "इस कैटेगरी में अभी कोई फोटो नहीं है।"
                setTextColor(dark)
                setPadding(0, dp(12), 0, dp(12))
            }
            main.addView(empty)
        }

        items.forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(12))
                background = rounded(Color.WHITE, 12)
                elevation = dp(2).toFloat()
            }

            val photo = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
            }

            card.addView(
                photo,
                LinearLayout.LayoutParams(-1, dp(170))
            )

            AdminMediaRepository.loadImage(item.imageUrl) { bitmap, _ ->
                if (bitmap != null) {
                    photo.setImageBitmap(bitmap)
                }
            }

            val name = TextView(this).apply {
                text = item.title
                textSize = 17f
                setTextColor(navy)
                typeface = Typeface.DEFAULT_BOLD
                setPadding(0, dp(8), 0, dp(5))
            }
            card.addView(name)

            val status = TextView(this).apply {
                text = if (item.isPublic) {
                    "स्थिति: प्रकाशित"
                } else {
                    "स्थिति: निजी / अप्रकाशित"
                }
                textSize = 14f
                setTextColor(dark)
            }
            card.addView(status)

            val publish = Button(this).apply {
                text = if (item.isPublic) {
                    "अप्रकाशित करें"
                } else {
                    "✓ प्रकाशित करें"
                }
                isAllCaps = false
            }
            card.addView(publish)

            publish.setOnClickListener {
                publish.isEnabled = false

                AdminMediaRepository.setPublic(
                    item.mediaId,
                    !item.isPublic
                ) { success ->
                    if (success) {
                        Toast.makeText(
                            this@MainActivity,
                            "फोटो की स्थिति बदल गई।",
                            Toast.LENGTH_SHORT
                        ).show()
                        openPhotoManager(category, label)
                    } else {
                        publish.isEnabled = true
                        Toast.makeText(
                            this@MainActivity,
                            "स्थिति अपडेट नहीं हुई।",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            val delete = Button(this).apply {
                text = "🗑️ फोटो डिलीट करें"
                isAllCaps = false
            }
            card.addView(delete)

            delete.setOnClickListener {
                delete.isEnabled = false

                
                AdminMediaRepository.deleteMediaWithReport(item.mediaId) { success, freedBytes ->
                    if (success) {
                        Toast.makeText(
                            this@MainActivity,
                            "फोटो डिलीट हुई। खाली हुई जगह: ${formatPhotoSize(freedBytes)}",
                            Toast.LENGTH_LONG
                        ).show()
                        openPhotoManager(category, label)
                    } else {
                        delete.isEnabled = true
                        Toast.makeText(
                            this@MainActivity,
                            "फोटो डिलीट नहीं हुई।",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                    if (success) {
                        Toast.makeText(
                            this@MainActivity,
                            "फोटो और उसके chunks डिलीट हो गए।",
                            Toast.LENGTH_SHORT
                        ).show()
                        openPhotoManager(category, label)
                    } else {
                        delete.isEnabled = true
                        Toast.makeText(
                            this@MainActivity,
                            "फोटो डिलीट नहीं हुई।",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            val params = LinearLayout.LayoutParams(-1, -2)
            params.setMargins(0, dp(10), 0, dp(10))
            main.addView(card, params)
        }
    }
}
    

private fun openPendingApprovals() {
    val scroll = ScrollView(this)
    scroll.setBackgroundColor(light)

    val main = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(18), dp(16), dp(25))
    }

    scroll.addView(main)
    setContentView(scroll)

    val title = TextView(this).apply {
        text = "✅ Pending Approvals"
        textSize = 24f
        setTextColor(navy)
        typeface = Typeface.DEFAULT_BOLD
    }
    main.addView(title)

    val back = Button(this).apply {
        text = "← डैशबोर्ड पर वापस जाएँ"
        isAllCaps = false
    }
    main.addView(back)
    back.setOnClickListener { showDashboard() }

    val loading = TextView(this).apply {
        text = "लंबित बस और रूट लोड हो रहे हैं..."
        textSize = 16f
        setTextColor(dark)
        setPadding(0, dp(18), 0, dp(12))
    }
    main.addView(loading)

    db.collection("bus_routes")
        .whereEqualTo("status", "pending")
        .get()
        .addOnSuccessListener { snapshot ->

            main.removeView(loading)

            if (snapshot.isEmpty) {
                val empty = TextView(this).apply {
                    text = "अभी कोई Pending बस या रूट नहीं है।"
                    textSize = 17f
                    setTextColor(dark)
                    setPadding(0, dp(25), 0, dp(15))
                }
                main.addView(empty)
                return@addOnSuccessListener
            }

            snapshot.documents.forEach { document ->

                val busName = document.getString("busName") ?: "बस का नाम नहीं"
                val operator = document.getString("operatorName") ?: ""
                val start = document.getString("startPoint") ?: ""
                val end = document.getString("endPoint") ?: ""
                val departure = document.getString("departureTime") ?: ""
                val arrival = document.getString("arrivalTime") ?: ""
                val fare = document.getString("fare") ?: ""
                val imageUrl = document.getString("imageUrl") ?: ""

                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(15), dp(15), dp(15), dp(15))
                    background = rounded(Color.WHITE, 14)
                    elevation = dp(3).toFloat()
                }

                val details = TextView(this).apply {
                    text = """
                        🚌 $busName
                        ऑपरेटर: $operator
                        रास्ता: $start → $end
                        प्रस्थान: $departure
                        पहुँचने का समय: $arrival
                        किराया: ₹$fare
                        फोटो: ${if (imageUrl.isBlank()) "नहीं जोड़ी गई" else "जोड़ी गई"}
                    """.trimIndent()
                    textSize = 16f
                    setTextColor(dark)
                }
                card.addView(details)

                val approve = Button(this).apply {
                    text = "✓ मंजूर करें और प्रकाशित करें"
                    isAllCaps = false
                    setTextColor(Color.WHITE)
                    background = rounded(Color.rgb(20, 135, 75), 10)
                }
                card.addView(approve)

                val reject = Button(this).apply {
                    text = "✕ अस्वीकार करें"
                    isAllCaps = false
                    setTextColor(Color.WHITE)
                    background = rounded(Color.rgb(190, 45, 55), 10)
                }
                card.addView(reject)

                approve.setOnClickListener {
                    approve.isEnabled = false
                    reject.isEnabled = false
                    approve.text = "प्रकाशित हो रहा है..."

                    val batch = db.batch()
                    val routeRef = document.reference

                    batch.update(
                        routeRef,
                        mapOf(
                            "status" to "approved",
                            "isVerified" to true,
                            "approvedAt" to System.currentTimeMillis()
                        )
                    )

                    if (imageUrl.startsWith("firestore-media://")) {
                        val mediaId = AdminMediaRepository.getMediaId(imageUrl)
                        val mediaRef = db.collection("bus_media")
                            .document(mediaId)

                        batch.update(
                            mediaRef,
                            mapOf("public" to true)
                        )
                    }

                    batch.commit()
                        .addOnSuccessListener {
                            Toast.makeText(
                                this,
                                "बस और रूट प्रकाशित हो गया।",
                                Toast.LENGTH_LONG
                            ).show()
                            openPendingApprovals()
                        }
                        .addOnFailureListener { error ->
                            approve.isEnabled = true
                            reject.isEnabled = true
                            approve.text = "✓ मंजूर करें और प्रकाशित करें"

                            Toast.makeText(
                                this,
                                "प्रकाशित नहीं हुआ: ${error.localizedMessage}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }

                reject.setOnClickListener {
                    reject.isEnabled = false
                    approve.isEnabled = false

                    document.reference.update(
                        mapOf(
                            "status" to "rejected",
                            "isVerified" to false
                        )
                    ).addOnSuccessListener {
                        Toast.makeText(
                            this,
                            "रूट अस्वीकार कर दिया गया।",
                            Toast.LENGTH_SHORT
                        ).show()
                        openPendingApprovals()
                    }.addOnFailureListener { error ->
                        reject.isEnabled = true
                        approve.isEnabled = true

                        Toast.makeText(
                            this,
                            "बदलाव नहीं हुआ: ${error.localizedMessage}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                val params = LinearLayout.LayoutParams(-1, -2)
                params.setMargins(0, 0, 0, dp(16))
                main.addView(card, params)
            }
        }
        .addOnFailureListener { error ->
            loading.text = "डेटा लोड नहीं हुआ: ${error.localizedMessage}"
        }
}

    private fun addSection(
        parent: LinearLayout,
        heading: String
    ) {
        val text = TextView(this)
        text.text = heading
        text.textSize = 18f
        text.setTextColor(navy)
        text.typeface = Typeface.DEFAULT_BOLD
        text.setPadding(0, dp(22), 0, dp(10))
        parent.addView(text)
    }

    
private fun addMenu(
    parent: LinearLayout,
    heading: String,
    description: String
) {
    val colors = when {
        heading.contains("बस") ->
            intArrayOf(Color.rgb(0, 75, 190), Color.rgb(0, 155, 245))
        heading.contains("ऑपरेटर") ->
            intArrayOf(Color.rgb(0, 120, 105), Color.rgb(0, 190, 155))
        heading.contains("रूट") ->
            intArrayOf(Color.rgb(105, 45, 190), Color.rgb(160, 85, 235))
        heading.contains("स्टॉप") ->
            intArrayOf(Color.rgb(205, 90, 0), Color.rgb(250, 155, 35))
        heading.contains("समय") ->
            intArrayOf(Color.rgb(20, 95, 160), Color.rgb(50, 165, 220))
        heading.contains("किराया") ->
            intArrayOf(Color.rgb(170, 105, 0), Color.rgb(235, 175, 25))
        heading.contains("Pending") ->
            intArrayOf(Color.rgb(175, 45, 75), Color.rgb(230, 85, 115))
        heading.contains("प्रकाशित") ->
            intArrayOf(Color.rgb(35, 90, 135), Color.rgb(65, 145, 190))
        else ->
            intArrayOf(Color.rgb(55, 65, 90), Color.rgb(100, 115, 145))
    }

    val card = LinearLayout(this)
    card.orientation = LinearLayout.VERTICAL
    card.gravity = Gravity.CENTER_VERTICAL
    card.setPadding(dp(19), dp(19), dp(19), dp(19))
    card.background = gradient(colors[0], colors[1], 18)
    card.isClickable = true
    card.isFocusable = true
    card.elevation = dp(5).toFloat()

    val title = TextView(this)
    title.text = heading
    title.textSize = 19f
    title.setTextColor(Color.WHITE)
    title.typeface = Typeface.DEFAULT_BOLD

    val detail = TextView(this)
    detail.text = description
    detail.textSize = 13f
    detail.setTextColor(Color.WHITE)
    detail.setPadding(0, dp(7), 0, 0)

    val arrow = TextView(this)
    arrow.text = "खोलें  ➜"
    arrow.textSize = 13f
    arrow.setTextColor(Color.YELLOW)
    arrow.typeface = Typeface.DEFAULT_BOLD
    arrow.setPadding(0, dp(10), 0, 0)

    card.addView(title)
    card.addView(detail)
    card.addView(arrow)

    val params = LinearLayout.LayoutParams(-1, -2)
    params.setMargins(0, 0, 0, dp(13))
    parent.addView(card, params)

    

card.setOnClickListener {
    when {
        heading.contains("फोटो मैनेजमेंट") -> {
            openPhotoCategories()
        }

        heading.contains("Pending") -> {
            openPendingApprovals()
        }

        heading.contains("बस") ||
        heading.contains("रूट") -> {
            openBusRouteForm()
        }

        else -> {
            Toast.makeText(
                this,
                "$heading का प्रबंधन अगले चरण में जुड़ेगा।",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}



}


private fun gradient(
    startColor: Int,
    endColor: Int,
    radius: Int
): GradientDrawable {
    return GradientDrawable(
        GradientDrawable.Orientation.LEFT_RIGHT,
        intArrayOf(startColor, endColor)
    ).apply {
        cornerRadius = dp(radius).toFloat()
    }
}

    private fun rounded(
        color: Int,
        radius: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
