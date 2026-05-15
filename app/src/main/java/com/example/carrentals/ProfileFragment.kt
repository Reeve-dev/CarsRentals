package com.example.carrentals

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.example.carrentals.databinding.FragmentProfileBinding
import com.example.carrentals.utils.SessionManager
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.*
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import java.io.File
import java.io.FileOutputStream

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private var imageUri: Uri? = null
    private val PICK_IMAGE_REQUEST = 1001
    private lateinit var session: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        session = SessionManager(requireContext())

        binding.editUsername.setText(session.getUsername())
        binding.editEmail.setText(session.getEmail())

        Glide.with(this)
            .load("http://192.168.100.15/Car_rentals/${session.getProfileImage()}")
            .placeholder(R.drawable.ic_profile)
            .into(binding.profileImageView)

        binding.btnChangePhoto.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            startActivityForResult(intent, PICK_IMAGE_REQUEST)
        }

        binding.btnSaveProfile.setOnClickListener {
            updateProfile()
        }

        return binding.root
    }

    private fun updateProfile() {
        val username = binding.editUsername.text.toString().trim()
        val email = binding.editEmail.text.toString().trim()
        val password = binding.editPassword.text.toString().trim()

        if (username.isEmpty() || email.isEmpty()) {
            Toast.makeText(requireContext(), "Username and Email are required", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = session.getUserId().toString().toRequestBody("text/plain".toMediaTypeOrNull())
        val userField = username.toRequestBody("text/plain".toMediaTypeOrNull())
        val emailField = email.toRequestBody("text/plain".toMediaTypeOrNull())
        val passwordField = password.toRequestBody("text/plain".toMediaTypeOrNull())

        var imagePart: MultipartBody.Part? = null

        imageUri?.let { uri ->
            try {
                val inputStream = requireContext().contentResolver.openInputStream(uri)
                val tempFile = File.createTempFile("profile", ".jpg", requireContext().cacheDir)
                val outputStream = FileOutputStream(tempFile)
                inputStream?.copyTo(outputStream)
                outputStream.close()

                val requestFile = tempFile.asRequestBody("image/*".toMediaTypeOrNull())
                imagePart = MultipartBody.Part.createFormData("profile_image", tempFile.name, requestFile)
            } catch (e: Exception) {
                Log.e("UPLOAD_IMAGE", "Error handling file: ${e.message}")
                Toast.makeText(requireContext(), "Failed to prepare image", Toast.LENGTH_SHORT).show()
                return
            }
        }

        val retrofit = Retrofit.Builder()
            .baseUrl("http://192.168.100.15/Car_rentals/")
            .addConverterFactory(GsonConverterFactory.create())
            .client(
                OkHttpClient.Builder()
                    .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
                    .build()
            )
            .build()

        val service = retrofit.create(ProfileService::class.java)

        service.updateProfile(userId, userField, emailField, passwordField, imagePart)
            .enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        val newImage = response.body()?.profile_image
                        session.saveLogin(
                            userId = session.getUserId(),
                            username = username,
                            email = email,
                            profileImage = newImage ?: session.getProfileImage()
                        )
                        Toast.makeText(requireContext(), "Profile updated successfully", Toast.LENGTH_SHORT).show()
                        Glide.with(requireContext())
                            .load("http://192.168.100.15/Car_rentals/${newImage ?: session.getProfileImage()}")
                            .placeholder(R.drawable.ic_profile)
                            .into(binding.profileImageView)
                    } else {
                        Toast.makeText(requireContext(), response.body()?.message ?: "Update failed", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    Log.e("UPLOAD_IMAGE", "Network error", t)
                    Toast.makeText(requireContext(), "Network error: ${t.message}", Toast.LENGTH_LONG).show()
                }
            })
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            imageUri = data.data
            binding.profileImageView.setImageURI(imageUri)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    interface ProfileService {
        @Multipart
        @POST("update_profile.php")
        fun updateProfile(
            @Part("user_id") userId: okhttp3.RequestBody,
            @Part("username") username: okhttp3.RequestBody,
            @Part("email") email: okhttp3.RequestBody,
            @Part("password") password: okhttp3.RequestBody,
            @Part profileImage: MultipartBody.Part? = null
        ): Call<ApiResponse>
    }

    data class ApiResponse(
        val success: Boolean,
        val message: String,
        val profile_image: String? = null
    )
}
