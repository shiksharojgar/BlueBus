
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : Activity() {

    private val navy = Color.rgb(16, 48, 91)
    private val blue = Color.rgb(28, 110, 190)
    private val dark = Color.rgb(35, 48, 65)
    private val light = Color.rgb(242, 247, 252)

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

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
        scroll.setBackgroundColor(light)

        val main = LinearLayout(this)
        main.orientation = LinearLayout.VERTICAL
        main.setPadding(dp(16), dp(18), dp(16), dp(24))

        scroll.addView(main)
        setContentView(scroll)

        val header = LinearLayout(this)
        header.orientation = LinearLayout.VERTICAL
        header.gravity = Gravity.CENTER_VERTICAL
        header.setPadding(dp(20), dp(24), dp(20), dp(24))
        header.background = rounded(navy, 20)

        val title = TextView(this)
        title.text = "BlueBus Admin"
        title.textSize = 27f
        title.setTextColor(Color.WHITE)
        title.typeface = Typeface.DEFAULT_BOLD

        val subtitle = TextView(this)
        subtitle.text = "बस सेवा प्रबंधन पैनल"
        subtitle.textSize = 15f
        subtitle.setTextColor(Color.WHITE)
        subtitle.setPadding(0, dp(7), 0, 0)

        header.addView(title)
        header.addView(subtitle)

        main.addView(
            header,
            LinearLayout.LayoutParams(-1, dp(125))
        )

        val welcome = TextView(this)
        welcome.text = "नमस्ते, एडमिन"
        welcome.textSize = 21f
        welcome.setTextColor(dark)
        welcome.typeface = Typeface.DEFAULT_BOLD
        welcome.setPadding(0, dp(22), 0, dp(5))
        main.addView(welcome)

        val logout = Button(this)
        logout.text = "लॉगआउट"
        logout.setOnClickListener {
            auth.signOut()
            showLogin()
        }
        main.addView(logout)

        val info = TextView(this)
        info.text = "यहाँ से BlueBus की बसें, रूट और समय-सारणी प्रबंधित करें।"
        info.textSize = 14f
        info.setTextColor(Color.DKGRAY)
        main.addView(info)

        addSection(main, "मुख्य प्रबंधन")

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

        addSection(main, "अनुमति और निगरानी")

        addMenu(main, "✅  Pending Approvals",
            "नई बसों, ऑपरेटरों और रूट की मंजूरी")

        addMenu(main, "📋  प्रकाशित जानकारी",
            "ऐप में दिखाई जा रही जानकारी देखें")

        addMenu(main, "📊  Audit Log",
            "एडमिन द्वारा किए गए बदलावों का रिकॉर्ड")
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
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(16), dp(15), dp(16), dp(15))
        card.background = rounded(Color.WHITE, 16)
        card.isClickable = true
        card.isFocusable = true

        val title = TextView(this)
        title.text = heading
        title.textSize = 17f
        title.setTextColor(dark)
        title.typeface = Typeface.DEFAULT_BOLD

        val detail = TextView(this)
        detail.text = description
        detail.textSize = 13f
        detail.setTextColor(Color.DKGRAY)
        detail.setPadding(0, dp(6), 0, 0)

        card.addView(title)
        card.addView(detail)

        val params = LinearLayout.LayoutParams(-1, -2)
        params.setMargins(0, 0, 0, dp(10))

        parent.addView(card, params)

        card.setOnClickListener {
            Toast.makeText(
                this,
                "$heading का प्रबंधन अगले चरण में जुड़ेगा।",
                Toast.LENGTH_SHORT
            ).show()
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
