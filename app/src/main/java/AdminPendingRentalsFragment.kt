package com.example.carrentals.admin

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.carrentals.R
import okhttp3.*
import org.json.JSONObject
import java.io.IOException

class AdminPendingRentalsFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private val pendingRentals = mutableListOf<PendingRental>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_admin_pending_rentals, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recyclerViewPending)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        fetchPendingRentals()
    }

    private fun fetchPendingRentals() {
        val request = Request.Builder()
            .url("http://192.168.100.15/Car_rentals/rental_actions.php?action=get_pending")
            .build()

        OkHttpClient().newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "Failed to load pending rentals", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val result = response.body?.string() ?: return

                // Log raw response to detect unexpected HTML
                Log.e("AdminPendingRentals", "Raw response: $result")

                try {
                    val json = JSONObject(result)
                    if (json.getBoolean("success")) {
                        val data = json.getJSONArray("data")
                        pendingRentals.clear()
                        for (i in 0 until data.length()) {
                            val obj = data.getJSONObject(i)
                            pendingRentals.add(
                                PendingRental(
                                    id = obj.getInt("id"),
                                    username = obj.getString("username"),
                                    carModel = obj.getString("car_model"),
                                    startDate = obj.getString("start_date"),
                                    endDate = obj.getString("end_date"),
                                    rentalFee = obj.getDouble("rental_fee")
                                )
                            )
                        }
                        requireActivity().runOnUiThread {
                            recyclerView.adapter = AdminPendingRentalsAdapter(
                                requireContext(),
                                pendingRentals
                            ) {
                                fetchPendingRentals() // Refresh after approval or rejection
                            }
                        }
                    } else {
                        Log.e("AdminPendingRentals", "Server returned error: ${json.optString("message")}")
                    }
                } catch (e: Exception) {
                    Log.e("AdminPendingRentals", "JSON parsing error: ${e.message}")
                    requireActivity().runOnUiThread {
                        Toast.makeText(requireContext(), "Invalid server response", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })
    }
}
