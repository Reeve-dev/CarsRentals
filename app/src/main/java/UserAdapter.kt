    // UserAdapter.kt
    package com.example.carrentals.admin

    import android.app.Activity
    import android.app.AlertDialog
    import android.content.Context
    import android.view.LayoutInflater
    import android.view.View
    import android.view.ViewGroup
    import android.widget.EditText
    import android.widget.ImageButton
    import android.widget.TextView
    import android.widget.Toast
    import androidx.recyclerview.widget.RecyclerView
    import com.example.carrentals.R
    import com.example.carrentals.R.id.dialogContainer
    import com.example.carrentals.User
    import okhttp3.FormBody
    import okhttp3.OkHttpClient
    import okhttp3.Request
    import okhttp3.RequestBody
    import org.json.JSONObject
    import java.io.IOException

    class UserAdapter(private var users: MutableList<User>) : RecyclerView.Adapter<UserAdapter.UserViewHolder>() {

        inner class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val username: TextView = itemView.findViewById(R.id.textUsername)
            val email: TextView = itemView.findViewById(R.id.textEmail)
            val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)
            val btnEdit: ImageButton = itemView.findViewById(R.id.btnUpdate)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_user, parent, false)
            return UserViewHolder(view)
        }

        override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
            val user = users[position]
            holder.username.text = user.username
            holder.email.text = user.email

            holder.btnDelete.setOnClickListener {
                deleteUser(holder.itemView.context, user.id, position)
            }

            holder.btnEdit.setOnClickListener {
                showEditDialog(holder.itemView.context, user, position)
            }
        }

        override fun getItemCount(): Int = users.size

        fun setUsers(newUsers: List<User>) {
            users.clear()
            users.addAll(newUsers)
            notifyDataSetChanged()
        }

        fun addUser(newUser: User) {
            users.add(0, newUser)
            notifyItemInserted(0)
        }

        private fun deleteUser(context: Context, userId: Int, position: Int) {
            val client = OkHttpClient()
            val body: RequestBody = FormBody.Builder()
                .add("action", "delete_user")
                .add("id", userId.toString())
                .build()

            val request = Request.Builder()
                .url("http://192.168.100.15/Car_rentals/adminmanagement.php")
                .post(body)
                .build()

            client.newCall(request).enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: IOException) {
                    (context as Activity).runOnUiThread {
                        Toast.makeText(context, "Delete failed", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    val result = response.body?.string()
                    val json = JSONObject(result)
                    if (json.getBoolean("success")) {
                        (context as Activity).runOnUiThread {
                            users.removeAt(position)
                            notifyItemRemoved(position)
                            Toast.makeText(context, "User deleted", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            })
        }

        fun showAddUserDialog(context: Context) {
            val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_edit_user, null)
            val editUsername = dialogView.findViewById<EditText>(R.id.editUsername)
            val editEmail = dialogView.findViewById<EditText>(R.id.editEmail)
            val editPassword = EditText(context).apply {
                hint = "Password"
            }

            val layout = dialogView.findViewById<ViewGroup>(dialogContainer)
            layout?.addView(editPassword)

            AlertDialog.Builder(context)
                .setTitle("Add User")
                .setView(dialogView)
                .setPositiveButton("Add") { _, _ ->
                    addUserToServer(context, editUsername.text.toString(), editEmail.text.toString(), editPassword.text.toString())
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        private fun addUserToServer(context: Context, username: String, email: String, password: String) {
            val client = OkHttpClient()
            val body: RequestBody = FormBody.Builder()
                .add("action", "add_user")
                .add("username", username)
                .add("email", email)
                .add("password", password)
                .build()

            val request = Request.Builder()
                .url("http://192.168.100.15/Car_rentals/adminmanagement.php")
                .post(body)
                .build()

            client.newCall(request).enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: IOException) {
                    (context as Activity).runOnUiThread {
                        Toast.makeText(context, "Add user failed", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    val result = response.body?.string()
                    val json = JSONObject(result)
                    if (json.getBoolean("success")) {
                        (context as Activity).runOnUiThread {
                            val newUser = User(-1, username, email)
                            addUser(newUser)
                            Toast.makeText(context, "User added", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        (context as Activity).runOnUiThread {
                            Toast.makeText(context, json.getString("message"), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            })
        }

        private fun showEditDialog(context: Context, user: User, position: Int) {
            val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_edit_user, null)
            val editUsername = dialogView.findViewById<EditText>(R.id.editUsername)
            val editEmail = dialogView.findViewById<EditText>(R.id.editEmail)

            editUsername.setText(user.username)
            editEmail.setText(user.email)

            AlertDialog.Builder(context)
                .setTitle("Edit User")
                .setView(dialogView)
                .setPositiveButton("Update") { _, _ ->
                    updateUser(context, user.id, editUsername.text.toString(), editEmail.text.toString(), position)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        private fun updateUser(context: Context, userId: Int, username: String, email: String, position: Int) {
            val client = OkHttpClient()
            val body: RequestBody = FormBody.Builder()
                .add("action", "update_user")
                .add("id", userId.toString())
                .add("username", username)
                .add("email", email)
                .build()

            val request = Request.Builder()
                .url("http://192.168.100.15/Car_rentals/adminmanagement.php")
                .post(body)
                .build()

            client.newCall(request).enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: IOException) {
                    (context as Activity).runOnUiThread {
                        Toast.makeText(context, "Update failed", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    val result = response.body?.string()
                    val json = JSONObject(result)
                    if (json.getBoolean("success")) {
                        (context as Activity).runOnUiThread {
                            users[position] = User(userId, username, email)
                            notifyItemChanged(position)
                            Toast.makeText(context, "User updated", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            })
        }
    }
