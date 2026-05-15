package com.example.carrentals

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.button.MaterialButton
import android.widget.TextView
import com.example.carrentals.utils.SessionManager
import retrofit2.*
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

class LoginActivity : AppCompatActivity() {

    private lateinit var usernameField: TextInputEditText
    private lateinit var passwordField: TextInputEditText
    private lateinit var loginButton: MaterialButton
    private lateinit var goToRegister: TextView

    data class ApiResponse(
        val success: Boolean,
        val message: String,
        val user_id: Int? = null,
        val username: String? = null,
        val email: String? = null,
        val profile_image: String? = null
    )

    interface ApiService {
        @FormUrlEncoded
        @POST("login.php")
        fun login(
            @Field("username") username: String,
            @Field("password") password: String
        ): Call<ApiResponse>
    }

    object ApiClient {
        private const val BASE_URL = "http://192.168.100.15/Car_rentals/"

        val instance: ApiService by lazy {
            Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService::class.java)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val session = SessionManager(this)
        if (session.isLoggedIn()) {
            if (session.getUsername() == "admin") {
                startActivity(Intent(this, AdminMainActivity::class.java))
            } else {
                startActivity(Intent(this, MainActivity::class.java))
            }
            finish()
            return
        }

        setContentView(R.layout.login)

        usernameField = findViewById(R.id.loginUsername)
        passwordField = findViewById(R.id.loginPassword)
        loginButton = findViewById(R.id.loginButton)
        goToRegister = findViewById(R.id.goToRegister)

        loginButton.setOnClickListener {
            val username = usernameField.text.toString().trim()
            val password = passwordField.text.toString().trim()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (username == "admin" && password == "admin123") {
                session.saveLogin(-1, "admin", "admin@carrental.com", "")
                startActivity(Intent(this, AdminMainActivity::class.java))
                finish()
                return@setOnClickListener
            }

            ApiClient.instance.login(username, password)
                .enqueue(object : Callback<ApiResponse> {
                    override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                        if (response.isSuccessful && response.body()?.success == true) {
                            val res = response.body()!!
                            session.saveLogin(
                                userId = res.user_id ?: -1,
                                username = res.username ?: "",
                                email = res.email ?: "",
                                profileImage = res.profile_image ?: ""
                            )
                            startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                            finish()
                        } else {
                            Toast.makeText(
                                this@LoginActivity,
                                response.body()?.message ?: "Login failed.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                        Toast.makeText(this@LoginActivity, "Network error: ${t.message}", Toast.LENGTH_LONG).show()
                    }
                })
        }

        goToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
            finish()
        }
    }
}
