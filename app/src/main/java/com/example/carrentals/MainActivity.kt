package com.example.carrentals

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.drawerlayout.widget.DrawerLayout
import com.bumptech.glide.Glide
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationView
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.core.view.GravityCompat
import androidx.fragment.app.Fragment
import com.example.carrentals.admin.AdminPendingRentalsFragment
import com.example.carrentals.utils.SessionManager

class MainActivity : AppCompatActivity() {

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navView: NavigationView
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var toolbar: Toolbar
    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        session = SessionManager(this)

        // ✅ Redirect if not logged in
        if (!session.isLoggedIn()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        // ✅ Setup toolbar
        toolbar = findViewById(R.id.topAppBar)
        setSupportActionBar(toolbar)

        // ✅ Initialize drawer + bottom nav
        drawerLayout = findViewById(R.id.drawer_layout)
        navView = findViewById(R.id.nav_view)
        bottomNav = findViewById(R.id.bottomNav)

        // ✅ Setup toggle for drawer
        val toggle = ActionBarDrawerToggle(
            this, drawerLayout, toolbar,
            R.string.open_drawer, R.string.close_drawer
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        // ✅ Load header content
        updateDrawerHeader()

        // ✅ Load default fragment
        loadFragment(YourRentalsFragment())

        // ✅ Bottom navigation logic
        bottomNav.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.nav_rentals -> loadFragment(YourRentalsFragment())
                R.id.nav_cars -> loadFragment(CarsFragment())
                R.id.nav_history -> loadFragment(HistoryRentalsFragment())

            }
            true
        }

        // ✅ Drawer navigation logic
        navView.setNavigationItemSelectedListener {
            when (it.itemId) {
                R.id.nav_rentals -> {
                    loadFragment(YourRentalsFragment())
                    bottomNav.selectedItemId = R.id.nav_rentals
                }
                R.id.nav_cars -> {
                    loadFragment(CarsFragment())
                    bottomNav.selectedItemId = R.id.nav_cars
                }
                R.id.nav_profile -> {
                    loadFragment(ProfileFragment())
                }
                R.id.nav_history -> {
                    loadFragment(HistoryRentalsFragment())
                    bottomNav.selectedItemId = R.id.nav_history
                }
                R.id.nav_logout -> {
                    session.logout()
                    Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                }
            }
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }
    }

    override fun onResume() {
        super.onResume()
        updateDrawerHeader()
    }

    private fun updateDrawerHeader() {
        val headerView = navView.getHeaderView(0)
        val drawerUsername = headerView.findViewById<TextView>(R.id.drawerUsername)
        val drawerEmail = headerView.findViewById<TextView>(R.id.drawerEmail)
        val drawerProfileImage = headerView.findViewById<ImageView>(R.id.drawerProfileImage)

        drawerUsername.text = session.getUsername() ?: "User"
        drawerEmail.text = session.getEmail() ?: "email@example.com"

        val profileImageUrl = session.getProfileImage()
        if (!profileImageUrl.isNullOrEmpty()) {
            Glide.with(this)
                .load("http://192.168.100.15/Car_rentals/$profileImageUrl")
                .placeholder(R.drawable.ic_profile)
                .error(R.drawable.ic_profile)
                .into(drawerProfileImage)
        } else {
            drawerProfileImage.setImageResource(R.drawable.ic_profile)
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
