package com.example.carrentals.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.carrentals.R
import okhttp3.*
import java.io.IOException

class AdminHistoryFragment : Fragment() {
    private lateinit var recyclerView: RecyclerView
    private val historyList = mutableListOf<RentalHistory>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_admin_history, container, false)
        recyclerView = view.findViewById(R.id.recyclerHistory)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = HistoryAdapter(historyList)
        fetchRentalHistory()
        return view
    }

    private fun fetchRentalHistory() {
        val request = Request.Builder()
            .url("http://192.168.100.15/Car_rentals/admin_history.php?action=get_history")
            .build()

        OkHttpClient().newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "Failed to fetch history", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val result = response.body?.string() ?: ""
                try {
                    val root = org.json.JSONObject(result)
                    if (root.getBoolean("success")) {
                        val json = root.getJSONArray("data")
                        historyList.clear()
                        for (i in 0 until json.length()) {
                            val obj = json.getJSONObject(i)
                            historyList.add(
                                RentalHistory(
                                    carImage = obj.getString("car_image"),
                                    carType = obj.getString("car_type"),
                                    carModel = obj.getString("car_model"),
                                    startDate = obj.getString("start_date"),
                                    endDate = obj.getString("end_date"),
                                    rentalFee = obj.getDouble("rental_fee"),
                                    rentedBy = obj.getString("rented_by")
                                )
                            )
                        }
                        requireActivity().runOnUiThread {
                            recyclerView.adapter?.notifyDataSetChanged()
                        }
                    } else {
                        requireActivity().runOnUiThread {
                            Toast.makeText(requireContext(), root.getString("message"), Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    requireActivity().runOnUiThread {
                        Toast.makeText(requireContext(), "JSON parse error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        })
    }
}

data class RentalHistory(
    val carImage: String,
    val carType: String,
    val carModel: String,
    val startDate: String,
    val endDate: String,
    val rentalFee: Double,
    val rentedBy: String
)

class HistoryAdapter(private val items: List<RentalHistory>) :
    RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val carImage: ImageView = itemView.findViewById(R.id.imageCar)
        val carType: TextView = itemView.findViewById(R.id.textCarType)
        val carModel: TextView = itemView.findViewById(R.id.textCarModel)
        val startDate: TextView = itemView.findViewById(R.id.textStartDate)
        val endDate: TextView = itemView.findViewById(R.id.textEndDate)
        val rentalFee: TextView = itemView.findViewById(R.id.textRentalFee)
        val rentedBy: TextView = itemView.findViewById(R.id.textRentedBy)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]

        Glide.with(holder.itemView.context)
            .load("http://192.168.100.15/Car_rentals/${item.carImage}")
            .into(holder.carImage)

        holder.carType.text = item.carType
        holder.carModel.text = item.carModel
        holder.startDate.text = item.startDate
        holder.endDate.text = item.endDate
        holder.rentalFee.text = "Php ${item.rentalFee}"
        holder.rentedBy.text = item.rentedBy
    }

    override fun getItemCount(): Int = items.size
}

