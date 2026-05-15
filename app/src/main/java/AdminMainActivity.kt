package com.example.carrentals

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.MenuItem
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.carrentals.admin.AdminCarsFragment
import com.example.carrentals.admin.AdminHistoryFragment
import com.example.carrentals.admin.AdminPendingRentalsFragment
import com.example.carrentals.utils.SessionManager
import com.google.android.material.navigation.NavigationView

class AdminMainActivity : AppCompatActivity(), NavigationView.OnNavigationItemSelectedListener {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_main)

        sessionManager = SessionManager(this)

        val toolbar: Toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)

        drawerLayout = findViewById(R.id.drawerLayout)
        navigationView = findViewById(R.id.navView)
        navigationView.setNavigationItemSelectedListener(this)

        val toggle = ActionBarDrawerToggle(
            this, drawerLayout, toolbar,
            R.string.open_drawer, R.string.close_drawer
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        val headerView = navigationView.getHeaderView(0)
        val profileImage = headerView.findViewById<ImageView>(R.id.imageProfile)
        val nameText = headerView.findViewById<TextView>(R.id.textName)
        val emailText = headerView.findViewById<TextView>(R.id.textEmail)

        nameText.text = sessionManager.getUsername()
        emailText.text = sessionManager.getEmail()

        val profileUrl = "http://192.168.100.15/Car_rentals/uploads/profile_images/" +
                sessionManager.getProfileImage()

        Glide.with(this)
            .load(profileUrl)
            .placeholder(R.drawable.ic_profile)
            .circleCrop()
            .into(profileImage)

        if (savedInstanceState == null) {
            loadFragment(AdminUsersFragment())
            navigationView.setCheckedItem(R.id.nav_users)
        }
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.nav_users -> loadFragment(AdminUsersFragment())
            R.id.nav_cars -> loadFragment(AdminCarsFragment())
            R.id.nav_history -> loadFragment(AdminHistoryFragment())
            R.id.nav_pending_rentals -> loadFragment(AdminPendingRentalsFragment())
            R.id.nav_logout -> {
                sessionManager.clear()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        }
        drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }


    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.adminFragmentContainer, fragment)
            .commit()
    }

    override fun onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            super.onBackPressed()
        }
    }

    class SessionManager(context: Context) {
        private val prefs: SharedPreferences =
            context.getSharedPreferences("user_session", Context.MODE_PRIVATE)

        fun saveLogin(userId: Int, username: String, email: String, profileImage: String) {
            prefs.edit().apply {
                putInt("user_id", userId)
                putString("username", username)
                putString("email", email)
                putString("profile_image", profileImage)
                putBoolean("is_logged_in", true)
                apply()
            }
        }

        fun isLoggedIn(): Boolean = prefs.getBoolean("is_logged_in", false)

        fun getUserId(): Int = prefs.getInt("user_id", -1)
        fun getUsername(): String = prefs.getString("username", "") ?: ""
        fun getEmail(): String = prefs.getString("email", "") ?: ""
        fun getProfileImage(): String = prefs.getString("profile_image", "") ?: ""

        fun clear() {
            prefs.edit().clear().apply()
        }
    }


}
