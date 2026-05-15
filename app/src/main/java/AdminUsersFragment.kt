// ✅ FIXED AdminUsersFragment with corrected response model
package com.example.carrentals

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.carrentals.admin.UserAdapter
import com.google.android.material.floatingactionbutton.FloatingActionButton
import okio.IOException
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

class AdminUsersFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var userAdapter: UserAdapter
    private lateinit var fabAddUser: FloatingActionButton

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_admin_users, container, false)

        recyclerView = view.findViewById(R.id.recyclerUsers)
        fabAddUser = view.findViewById(R.id.fabAddUser)

        userAdapter = UserAdapter(mutableListOf())
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = userAdapter

        fabAddUser.setOnClickListener {
            showAddUserDialog()
        }

        fetchUsers()
        return view
    }

    private fun fetchUsers() {
        ApiClient.adminService.getUsers().enqueue(object : Callback<UserResponse> {
            override fun onResponse(call: Call<UserResponse>, response: Response<UserResponse>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    userAdapter.setUsers(response.body()!!.data)
                } else {
                    Toast.makeText(requireContext(), "Empty user list", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<UserResponse>, t: Throwable) {
                Toast.makeText(requireContext(), "Failed to load users: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun showAddUserDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_user, null)
        val editUsername = dialogView.findViewById<EditText>(R.id.editUsername)
        val editEmail = dialogView.findViewById<EditText>(R.id.editEmail)
        val editPassword = dialogView.findViewById<EditText>(R.id.editPassword)

        AlertDialog.Builder(requireContext())
            .setTitle("Add New User")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val username = editUsername.text.toString().trim()
                val email = editEmail.text.toString().trim()
                val password = editPassword.text.toString().trim()

                if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
                    Toast.makeText(requireContext(), "All fields are required", Toast.LENGTH_SHORT).show()
                } else {
                    addUser(username, email, password)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addUser(username: String, email: String, password: String) {
        val client = okhttp3.OkHttpClient()
        val body = okhttp3.FormBody.Builder()
            .add("action", "add_user")
            .add("username", username)
            .add("email", email)
            .add("password", password)
            .build()

        val request = okhttp3.Request.Builder()
            .url("http://192.168.100.15/Car_rentals/adminmanagement.php")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "Add failed", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                val json = JSONObject(response.body?.string() ?: "")
                requireActivity().runOnUiThread {
                    if (json.optBoolean("success")) {
                        fetchUsers()
                        Toast.makeText(requireContext(), "User added", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(requireContext(), json.optString("message", "Unknown error"), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })
    }
}

object ApiClient {
    private const val BASE_URL = "http://192.168.100.15/Car_rentals/"

    val adminService: AdminService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AdminService::class.java)
    }
}

interface AdminService {
    @FormUrlEncoded
    @POST("adminmanagement.php")
    fun getUsers(@Field("action") action: String = "get_users"): Call<UserResponse>
}

data class UserResponse(
    val success: Boolean,
    val message: String,
    val data: List<User>
)

data class User(
    val id: Int,
    val username: String,
    val email: String
)
