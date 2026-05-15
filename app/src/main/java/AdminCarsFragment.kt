package com.example.carrentals.admin

import android.app.AlertDialog
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.carrentals.R
import com.google.android.material.floatingactionbutton.FloatingActionButton
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.IOException

class AdminCarsFragment : Fragment() {
    private lateinit var recyclerCars: RecyclerView
    private lateinit var fabAddCar: FloatingActionButton
    private val cars = mutableListOf<Car>()
    private lateinit var imageViews: Array<ImageView>
    private val imageUris = arrayOfNulls<Uri>(3)
    private var currentImageSlot = 0

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            imageUris[currentImageSlot] = it
            imageViews[currentImageSlot].setImageURI(it)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_admin_cars, container, false)

        recyclerCars = view.findViewById(R.id.recyclerCars)
        fabAddCar = view.findViewById(R.id.fabAddCar)
        recyclerCars.layoutManager = LinearLayoutManager(requireContext())
        recyclerCars.adapter = CarAdapter(requireContext(), cars,
            onEdit = { showCarDialog(it) },
            onDelete = { deleteCar(it.id) }
        )

        fabAddCar.setOnClickListener { showCarDialog() }
        fetchCars()
        return view
    }

    private fun fetchCars() {
        val request = Request.Builder().url("http://192.168.100.15/Car_rentals/admin_cars.php?action=get_cars").build()
        OkHttpClient().newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "Failed to load cars", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val json = JSONObject(response.body?.string() ?: "")
                val data = json.getJSONArray("data")
                cars.clear()
                for (i in 0 until data.length()) {
                    val obj = data.getJSONObject(i)
                    cars.add(
                        Car(
                            obj.getInt("id"),
                            obj.getString("model"),
                            obj.getString("type"),
                            obj.getDouble("rental_fee"),
                            obj.optString("image1", ""),
                            obj.optString("image2", ""),
                            obj.optString("image3", "")
                        )
                    )


                }
                requireActivity().runOnUiThread {
                    recyclerCars.adapter?.notifyDataSetChanged()
                }
            }
        })
    }

    private fun showCarDialog(car: Car? = null) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_car, null)
        val model = dialogView.findViewById<EditText>(R.id.editCarModel)
        val type = dialogView.findViewById<EditText>(R.id.editCarType)
        val fee = dialogView.findViewById<EditText>(R.id.editRentalFee)

        val image1 = dialogView.findViewById<ImageView>(R.id.imageSlot1)
        val image2 = dialogView.findViewById<ImageView>(R.id.imageSlot2)
        val image3 = dialogView.findViewById<ImageView>(R.id.imageSlot3)

        imageViews = arrayOf(image1, image2, image3)
        image1.setOnClickListener { currentImageSlot = 0; pickImage.launch("image/*") }
        image2.setOnClickListener { currentImageSlot = 1; pickImage.launch("image/*") }
        image3.setOnClickListener { currentImageSlot = 2; pickImage.launch("image/*") }

        if (car != null) {
            model.setText(car.model)
            type.setText(car.type)
            fee.setText(car.rentalFee.toString())

            val baseUrl = "http://192.168.100.15/Car_rentals/"
            if (car.image1.isNotBlank()) {
                Glide.with(this).load(baseUrl + car.image1).into(image1)
            }
            if (car.image2.isNotBlank()) {
                Glide.with(this).load(baseUrl + car.image2).into(image2)
            }
            if (car.image3.isNotBlank()) {
                Glide.with(this).load(baseUrl + car.image3).into(image3)
            }
        }

        AlertDialog.Builder(requireContext())
            .setTitle(if (car == null) "Add Car" else "Edit Car")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val modelText = model.text.toString()
                val typeText = type.text.toString()
                val feeValue = fee.text.toString().toDoubleOrNull() ?: 0.0
                if (imageUris[0] == null && car == null) {
                    Toast.makeText(requireContext(), "Image 1 is required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                uploadCar(car?.id, modelText, typeText, feeValue)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun uploadCar(id: Int?, model: String, type: String, rentalFee: Double) {
        val client = OkHttpClient()
        val builder = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("action", if (id == null) "add_car" else "update_car")
            .apply { if (id != null) addFormDataPart("id", id.toString()) }
            .addFormDataPart("model", model)
            .addFormDataPart("type", type)
            .addFormDataPart("rental_fee", rentalFee.toString())

        imageUris.forEachIndexed { index, uri ->
            uri?.let {
                val file = File(requireContext().cacheDir, "image_slot_$index.jpg")
                val input = requireContext().contentResolver.openInputStream(uri)
                input?.use { inputStream ->
                    file.outputStream().use { output ->
                        inputStream.copyTo(output)
                    }
                }
                val requestFile = file.asRequestBody("image/*".toMediaTypeOrNull())
                builder.addFormDataPart("image${index + 1}", file.name, requestFile)
            }
        }

        val request = Request.Builder()
            .url("http://192.168.100.15/Car_rentals/admin_cars.php")
            .post(builder.build())
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "Failed to save car", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "Car saved successfully", Toast.LENGTH_SHORT).show()
                    fetchCars()
                }
            }
        })
    }

    private fun deleteCar(id: Int) {
        val client = OkHttpClient()
        val body = FormBody.Builder()
            .add("action", "delete_car")
            .add("id", id.toString())
            .build()
        val request = Request.Builder()
            .url("http://192.168.100.15/Car_rentals/admin_cars.php")
            .post(body)
            .build()
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "Failed to delete car", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "Car deleted", Toast.LENGTH_SHORT).show()
                    fetchCars()
                }
            }
        })
    }

    class CarAdapter(
        private val context: Context,
        private val cars: List<Car>,
        private val onEdit: (Car) -> Unit,
        private val onDelete: (Car) -> Unit
    ) : RecyclerView.Adapter<CarAdapter.CarViewHolder>() {

        inner class CarViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val model: TextView = view.findViewById(R.id.textModel)
            val type: TextView = view.findViewById(R.id.textType)
            val fee: TextView = view.findViewById(R.id.textRentalFee)
            val img1: ImageView = view.findViewById(R.id.imagePreview1)
            val img2: ImageView = view.findViewById(R.id.imagePreview2)
            val img3: ImageView = view.findViewById(R.id.imagePreview3)


            val btnEdit: ImageButton = view.findViewById(R.id.btnEditCar)
            val btnDelete: ImageButton = view.findViewById(R.id.btnDeleteCar)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CarViewHolder {
            val view = LayoutInflater.from(context).inflate(R.layout.item_car, parent, false)
            return CarViewHolder(view)
        }

        override fun onBindViewHolder(holder: CarViewHolder, position: Int) {
            val car = cars[position]
            holder.model.text = car.model
            holder.type.text = car.type
            holder.fee.text = "Php ${car.rentalFee}"
            val baseUrl = "http://192.168.100.15/Car_rentals/"
            Glide.with(context).load(baseUrl + car.image1).into(holder.img1)
            Glide.with(context).load(baseUrl + car.image2).into(holder.img2)
            Glide.with(context).load(baseUrl + car.image3).into(holder.img3)



            holder.btnEdit.setOnClickListener { onEdit(car) }
            holder.btnDelete.setOnClickListener { onDelete(car) }
        }

        override fun getItemCount(): Int = cars.size
    }
}

data class Car(
    val id: Int,
    val model: String,
    val type: String,
    val rentalFee: Double,
    val image1: String,
    val image2: String,
    val image3: String
)

