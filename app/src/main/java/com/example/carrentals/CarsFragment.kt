// 1. Kotlin: CarsFragment.kt (dynamic load with rent functionality)
package com.example.carrentals
import cn.pedant.SweetAlert.SweetAlertDialog

import android.app.AlertDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.example.carrentals.utils.SessionManager
import okhttp3.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class CarsFragment : Fragment() {

    private lateinit var carListContainer: LinearLayout
    private val client = OkHttpClient()
    private lateinit var session: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_cars, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        session = SessionManager(requireContext())
        carListContainer = view.findViewById(R.id.carListContainer)
        fetchCars()
    }

    private fun fetchCars() {
        val request = Request.Builder()
            .url("http://192.168.100.15/Car_rentals/get_cars.php")
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                activity?.runOnUiThread {
                    Toast.makeText(context, "Failed to load cars", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val body = response.body?.string() ?: return
                try {
                    val carsArray = JSONObject(body).getJSONArray("data")
                    activity?.runOnUiThread {
                        if (!isAdded) return@runOnUiThread
                        carListContainer.removeAllViews()
                        for (i in 0 until carsArray.length()) {
                            val car = carsArray.getJSONObject(i)
                            addCarCard(car)
                        }
                    }
                } catch (e: Exception) {
                    Log.e("CarsFragment", "Invalid JSON: $body")
                    activity?.runOnUiThread {
                        Toast.makeText(context, "Invalid response format", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })
    }

    private fun addCarCard(car: JSONObject) {
        val inflater = LayoutInflater.from(context ?: return)
        val cardView = inflater.inflate(R.layout.item_car_card, carListContainer, false)

        val viewPager = cardView.findViewById<ViewPager2>(R.id.viewPagerCarImages)
        val carName = cardView.findViewById<TextView>(R.id.textCarModel)
        val carInfo = cardView.findViewById<TextView>(R.id.textCarDescription)
        val rentButton = cardView.findViewById<Button>(R.id.btnRentCar)

        carName.text = car.getString("model")
        carInfo.text = "${car.getString("type")} • ₱${car.getDouble("rental_fee")}/day"

        val imageList = listOfNotNull(car.optString("image1"), car.optString("image2"), car.optString("image3"))
            .filter { it.isNotBlank() }
            .map { "http://192.168.100.15/Car_rentals/$it" }

        viewPager.adapter = ImageSliderNetworkAdapter(imageList)

        rentButton.setOnClickListener {
            showRentDialog(car.getInt("id"), car.getDouble("rental_fee"))
        }

        carListContainer.addView(cardView)
    }

    private fun showRentDialog(carId: Int, rentalFee: Double) {
        val dialogView = LayoutInflater.from(context ?: return).inflate(R.layout.dialog_rent_car, null)
        val startDate = dialogView.findViewById<EditText>(R.id.editStartDate)
        val endDate = dialogView.findViewById<EditText>(R.id.editEndDate)
        val paymentDropdown = dialogView.findViewById<Spinner>(R.id.spinnerPaymentMethod)

        val adapter = ArrayAdapter(
            requireContext(), android.R.layout.simple_spinner_dropdown_item,
            listOf("GCash", "PayMaya", "Cash")
        )
        paymentDropdown.adapter = adapter

        startDate.setOnClickListener {
            showDatePickerDialog(startDate)
        }

        endDate.setOnClickListener {
            showDatePickerDialog(endDate)
        }

        AlertDialog.Builder(context)
            .setTitle("Rent This Car")
            .setView(dialogView)
            .setPositiveButton("Submit") { _, _ ->
                val payment = paymentDropdown.selectedItem.toString()
                submitRental(carId, startDate.text.toString(), endDate.text.toString(), payment, rentalFee)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDatePickerDialog(targetEditText: EditText) {
        val calendar = java.util.Calendar.getInstance()
        val datePicker = android.app.DatePickerDialog(requireContext(), { _, year, month, day ->
            val date = "%04d-%02d-%02d".format(year, month + 1, day)
            targetEditText.setText(date)
        }, calendar.get(java.util.Calendar.YEAR), calendar.get(java.util.Calendar.MONTH), calendar.get(java.util.Calendar.DAY_OF_MONTH))
        datePicker.show()
    }

    private fun submitRental(carId: Int, start: String, end: String, payment: String, fee: Double) {
        val body = FormBody.Builder()
            .add("action", "rent_car")
            .add("car_id", carId.toString())
            .add("user_id", session.getUserId().toString())
            .add("start_date", start)
            .add("end_date", end)
            .add("payment_method", payment)
            .add("rental_fee", fee.toString())
            .build()

        val request = Request.Builder()
            .url("http://192.168.100.15/Car_rentals/rent_car.php")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                activity?.runOnUiThread {
                    SweetAlertDialog(requireContext(), SweetAlertDialog.ERROR_TYPE)
                        .setTitleText("Failed")
                        .setContentText("Rental submission failed. Please try again.")
                        .show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseBody = response.body?.string() ?: ""
                activity?.runOnUiThread {
                    if (response.isSuccessful && responseBody.contains("success")) {
                        SweetAlertDialog(requireContext(), SweetAlertDialog.SUCCESS_TYPE)
                            .setTitleText("Submitted")
                            .setContentText("Rental submitted!\nAwaiting admin approval.")
                            .show()
                    } else {
                        SweetAlertDialog(requireContext(), SweetAlertDialog.ERROR_TYPE)
                            .setTitleText("Error")
                            .setContentText("Failed to submit rental.")
                            .show()
                    }
                }
            }
        })
    }



    class ImageSliderNetworkAdapter(private val imageUrls: List<String>) :
        RecyclerView.Adapter<ImageSliderNetworkAdapter.SliderViewHolder>() {

        inner class SliderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            val imageView: ImageView = itemView.findViewById(R.id.imageSlide)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SliderViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_image_slider, parent, false)
            return SliderViewHolder(view)
        }

        override fun onBindViewHolder(holder: SliderViewHolder, position: Int) {
            val imageUrl = imageUrls[position]
            Glide.with(holder.itemView.context)
                .load(imageUrl)
                .centerCrop()
                .into(holder.imageView)
        }

        override fun getItemCount(): Int = imageUrls.size
    }
}
