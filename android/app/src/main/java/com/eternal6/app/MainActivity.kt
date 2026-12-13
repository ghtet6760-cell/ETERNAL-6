package com.eternal6.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.text.InputType
import android.widget.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import java.util.UUID

class MainActivity : Activity() {

    private val gold = Color.rgb(212, 175, 55)
    private val black = Color.rgb(9, 9, 9)
    private val panel = Color.rgb(28, 28, 28)

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var root: LinearLayout

    private var familyId = ""
    private var currentName = ""
    private var chatListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        if (auth.currentUser == null) {
            showAuth(false)
        } else {
            loadProfile()
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun makeText(
        value: String,
        size: Float,
        color: Int
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
    }

    private fun createRoot(): LinearLayout {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            setBackgroundColor(black)
        }
        return root
    }

    private fun render() {
        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    private fun addButton(
        parent: LinearLayout,
        title: String,
        action: () -> Unit
    ) {
        val button = TextView(this).apply {
            text = title
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(gold)
            setPadding(dp(14), dp(17), dp(14), dp(17))
            setBackgroundColor(panel)
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, dp(6), 0, dp(6))

        parent.addView(button, params)
        button.setOnClickListener { action() }
    }

    private fun addField(
        parent: LinearLayout,
        hintText: String,
        type: Int = InputType.TYPE_CLASS_TEXT
    ): EditText {
        val field = EditText(this).apply {
            hint = hintText
            inputType = type
            textSize = 16f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundColor(panel)
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, dp(7), 0, dp(7))
        parent.addView(field, params)
        return field
    }

    private fun message(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
    }

    private fun hideKeyboard() {
        try {
            val manager =
                getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            manager.hideSoftInputFromWindow(root.windowToken, 0)
        } catch (_: Exception) {
        }
    }

    private fun loadProfile() {
        val user = auth.currentUser ?: return

        db.collection("users").document(user.uid).get()
            .addOnSuccessListener { doc ->
                currentName =
                    doc.getString("displayName")
                        ?: user.email?.substringBefore("@")
                        ?: "Member"

                familyId = doc.getString("familyId") ?: ""
                showHome()
            }
            .addOnFailureListener {
                currentName = user.email?.substringBefore("@") ?: "Member"
                showHome()
            }
    }

    // LOGIN AND REGISTER

    private fun showAuth(register: Boolean) {
        chatListener?.remove()
        val page = createRoot()

        page.addView(makeText("ETERNAL 6", 34f, gold))
        page.addView(makeText("FOREVER CONNECTED", 13f, Color.LTGRAY))
        page.addView(
            makeText(
                if (register) "CREATE ACCOUNT" else "WELCOME BACK",
                22f,
                Color.WHITE
            )
        )

        val nameField = if (register) {
            addField(page, "Your Name")
        } else null

        val emailField = addField(
            page,
            "Email Address",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        )

        val passwordField = addField(
            page,
            "Password",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        )

        addButton(page, if (register) "CREATE ACCOUNT" else "LOGIN") {
            hideKeyboard()

            val email = emailField.text.toString().trim()
            val password = passwordField.text.toString()
            val name = nameField?.text.toString().trim()

            if (email.isBlank() || password.length < 6) {
                message("Enter a valid email and password (6+ characters).")
                return@addButton
            }

            if (register && name.isBlank()) {
                message("Please enter your name.")
                return@addButton
            }

            if (register) {
                auth.createUserWithEmailAndPassword(email, password)
                    .addOnSuccessListener { result ->
                        val uid = result.user?.uid ?: return@addOnSuccessListener
                        currentName = name

                        val profile = hashMapOf(
                            "displayName" to name,
                            "email" to email,
                            "familyId" to "",
                            "createdAt" to FieldValue.serverTimestamp()
                        )

                        db.collection("users").document(uid).set(profile)
                            .addOnSuccessListener {
                                familyId = ""
                                showHome()
                            }
                            .addOnFailureListener {
                                message("Account created. Profile setup failed: ${it.message}")
                            }
                    }
                    .addOnFailureListener {
                        message("Register failed: ${it.message}")
                    }
            } else {
                auth.signInWithEmailAndPassword(email, password)
                    .addOnSuccessListener {
                        loadProfile()
                    }
                    .addOnFailureListener {
                        message("Login failed: ${it.message}")
                    }
            }
        }

        addButton(
            page,
            if (register) "ALREADY HAVE AN ACCOUNT? LOGIN"
            else "NEW HERE? CREATE ACCOUNT"
        ) {
            showAuth(!register)
        }

        render()
    }

    // HOME

    private fun showHome() {
        chatListener?.remove()
        val page = createRoot()

        page.addView(makeText("ETERNAL 6", 34f, gold))
        page.addView(makeText("FOREVER CONNECTED", 13f, Color.LTGRAY))
        page.addView(makeText("YOUR PRIVATE FAMILY SPACE", 14f, gold))
        page.addView(makeText("WELCOME, $currentName", 20f, Color.WHITE))

        addButton(page, "FAMILY  •  Family Members") {
            showFamily()
        }

        addButton(page, "MESSAGES  •  Private Family Chat") {
            if (familyId.isBlank()) {
                message("Create or join a family first.")
                showFamily()
            } else {
                showChat()
            }
        }

        addButton(page, "SETTINGS  •  Profile and Privacy") {
            showSettings()
        }

        addButton(page, "REFRESH ACCOUNT") {
            loadProfile()
        }

        render()
    }

    // FAMILY

    private fun showFamily() {
        chatListener?.remove()
        val page = createRoot()

        page.addView(makeText("ETERNAL 6", 30f, gold))
        page.addView(makeText("FAMILY SPACE", 22f, Color.WHITE))

        if (familyId.isBlank()) {
            page.addView(
                makeText("Create a family or join with an invitation code.", 15f, Color.LTGRAY)
            )

            val familyNameField = addField(page, "Family Name")

            addButton(page, "CREATE FAMILY") {
                hideKeyboard()
                val name = familyNameField.text.toString().trim()

                if (name.isBlank()) {
                    message("Enter a family name.")
                    return@addButton
                }

                createFamily(name)
            }

            val codeField = addField(page, "Family Invitation Code")

            addButton(page, "JOIN FAMILY") {
                hideKeyboard()
                val code = codeField.text.toString().trim().uppercase()

                if (code.length < 6) {
                    message("Enter a valid invitation code.")
                    return@addButton
                }

                joinFamily(code)
            }
        } else {
            page.addView(makeText("YOUR FAMILY", 18f, gold))

            db.collection("families").document(familyId).get()
                .addOnSuccessListener { doc ->
                    if (!doc.exists()) {
                        message("Family not found.")
                        return@addOnSuccessListener
                    }

                    val name = doc.getString("name") ?: "My Family"
                    val code = doc.getString("inviteCode") ?: "Unavailable"
                    val members = doc.get("memberUids") as? List<*> ?: emptyList<Any>()

                    page.addView(makeText(name, 22f, Color.WHITE))
                    page.addView(makeText("INVITE CODE: $code", 16f, gold))
                    page.addView(
                        makeText("MEMBERS: ${members.size}", 15f, Color.LTGRAY)
                    )

                    for (member in members) {
                        val uid = member.toString()
                        db.collection("users").document(uid).get()
                            .addOnSuccessListener { userDoc ->
                                val memberName =
                                    userDoc.getString("displayName") ?: "Family Member"
                                page.addView(
                                    makeText("• $memberName", 15f, Color.WHITE)
                                )
                            }
                    }

                    addButton(page, "OPEN FAMILY CHAT") {
                        showChat()
                    }

                    addButton(page, "BACK HOME") {
                        showHome()
                    }

                    render()
                }
                .addOnFailureListener {
                    message("Could not load family: ${it.message}")
                }
            return
        }

        addButton(page, "BACK HOME") { showHome() }
        render()
    }

    private fun createFamily(name: String) {
        val user = auth.currentUser ?: return
        val newId = db.collection("families").document().id
        val code = UUID.randomUUID().toString()
            .replace("-", "")
            .take(8)
            .uppercase()

        val family = hashMapOf(
            "name" to name,
            "ownerUid" to user.uid,
            "memberUids" to listOf(user.uid),
            "inviteCode" to code,
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("families").document(newId).set(family)
            .addOnSuccessListener {
                db.collection("invites").document(code)
                    .set(mapOf("familyId" to newId))
                    .addOnSuccessListener {
                        db.collection("users").document(user.uid)
                            .update("familyId", newId)
                            .addOnSuccessListener {
                                familyId = newId
                                message("Family created successfully.")
                                showFamily()
                            }
                            .addOnFailureListener {
                                message("Family created, but profile update failed: ${it.message}")
                            }
                    }
                    .addOnFailureListener {
                        message("Invite setup failed: ${it.message}")
                    }
            }
            .addOnFailureListener {
                message("Create family failed: ${it.message}")
            }
    }

    private fun joinFamily(code: String) {
        val user = auth.currentUser ?: return

        db.collection("invites").document(code).get()
            .addOnSuccessListener { invite ->
                val targetId = invite.getString("familyId")

                if (targetId.isNullOrBlank()) {
                    message("Invitation code not found.")
                    return@addOnSuccessListener
                }

                val familyRef = db.collection("families").document(targetId)

                familyRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(user.uid),
                        "joinCode" to code
                    )
                ).addOnSuccessListener {
                    db.collection("users").document(user.uid)
                        .update("familyId", targetId)
                        .addOnSuccessListener {
                            familyId = targetId
                            message("You joined the family.")
                            showFamily()
                        }
                        .addOnFailureListener {
                            message("Joined, but profile update failed: ${it.message}")
                        }
                }.addOnFailureListener {
                    message("Join failed: ${it.message}")
                }
            }
            .addOnFailureListener {
                message("Invitation lookup failed: ${it.message}")
            }
    }

    // REAL-TIME CHAT

    private fun showChat() {
        val user = auth.currentUser ?: return
        if (familyId.isBlank()) {
            message("Join a family first.")
            showFamily()
            return
        }

        chatListener?.remove()
        val page = createRoot()

        page.addView(makeText("ETERNAL 6", 28f, gold))
        page.addView(makeText("FAMILY CHAT", 22f, Color.WHITE))

        val chatScroll = ScrollView(this).apply {
            setBackgroundColor(panel)
            isFillViewport = true
        }

        val messagesBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }

        chatScroll.addView(messagesBox)

        val chatParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(360)
        )
        page.addView(chatScroll, chatParams)

        val input = addField(page, "Write a message...")
        val sendButton = TextView(this).apply {
            text = "SEND MESSAGE"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(gold)
            setPadding(dp(12), dp(15), dp(12), dp(15))
            setBackgroundColor(panel)
        }
        page.addView(sendButton)

        sendButton.setOnClickListener {
            val text = input.text.toString().trim()

            if (text.isBlank()) return@setOnClickListener
            if (text.length > 2000) {
                message("Message is too long.")
                return@setOnClickListener
            }

            val data = hashMapOf(
                "senderUid" to user.uid,
                "senderName" to currentName,
                "text" to text,
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.collection("families").document(familyId)
                .collection("messages")
                .add(data)
                .addOnSuccessListener {
                    input.setText("")
                }
                .addOnFailureListener {
                    message("Send failed: ${it.message}")
                }
        }

        addButton(page, "BACK HOME") { showHome() }

        chatListener = db.collection("families")
            .document(familyId)
            .collection("messages")
            .orderBy("createdAt")
            .limit(100)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    message("Chat error: ${error.message}")
                    return@addSnapshotListener
                }

                messagesBox.removeAllViews()

                snapshot?.documents?.forEach { doc ->
                    val sender = doc.getString("senderName") ?: "Member"
                    val text = doc.getString("text") ?: ""

                    val item = makeText(
                        "$sender\n$text",
                        15f,
                        Color.WHITE
                    ).apply {
                        gravity = Gravity.START
                        setBackgroundColor(Color.rgb(42, 42, 42))
                    }

                    val params = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                    params.setMargins(0, dp(4), 0, dp(4))
                    messagesBox.addView(item, params)
                }

                chatScroll.post {
                    chatScroll.fullScroll(View.FOCUS_DOWN)
                }
            }

        render()
    }

    // SETTINGS

    private fun showSettings() {
        chatListener?.remove()
        val page = createRoot()
        val user = auth.currentUser

        page.addView(makeText("ETERNAL 6", 30f, gold))
        page.addView(makeText("SETTINGS & PRIVACY", 21f, Color.WHITE))
        page.addView(
            makeText("Name: $currentName", 16f, Color.LTGRAY)
        )
        page.addView(
            makeText("Email: ${user?.email ?: ""}", 14f, Color.LTGRAY)
        )
        page.addView(
            makeText(
                "Your family messages are protected by Firebase Security Rules.",
                13f,
                Color.LTGRAY
            )
        )

        addButton(page, "BACK HOME") { showHome() }

        addButton(page, "LOG OUT") {
            chatListener?.remove()
            auth.signOut()
            familyId = ""
            currentName = ""
            showAuth(false)
        }

        render()
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (auth.currentUser == null) {
            super.onBackPressed()
        } else {
            showHome()
        }
    }

    override fun onDestroy() {
        chatListener?.remove()
        super.onDestroy()
    }
}
