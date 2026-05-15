// Updated Kotlin to match item_ongoing_rental.xml layout
package com.example.carrentals

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.carrentals.utils.SessionManager
import okhttp3.*
import org.json.JSONObject
import java.io.IOException

class HistoryRentalsFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var rentalAdapter: RentalHistoryAdapter
    private val rentalList = mutableListOf<RentalHistoryModel>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_history_rentals, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recyclerViewHistory)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        val session = SessionManager(view.context)
        val userId = session.getUserId()

        val request = Request.Builder()
            .url("http://192.168.100.15/Car_rentals/get_user_rental_history.php?user_id=$userId")
            .build()

        OkHttpClient().newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "Failed to load rental history", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val result = response.body?.string() ?: return
                val json = JSONObject(result)
                if (json.getBoolean("success")) {
                    val data = json.getJSONArray("data")
                    val rentals = mutableListOf<RentalHistoryModel>()
                    for (i in 0 until data.length()) {
                        val obj = data.getJSONObject(i)
                        rentals.add(
                            RentalHistoryModel(
                                carName = obj.getString("car_model"),
                                startDate = obj.getString("start_date"),
                                endDate = obj.getString("end_date"),
                                amountPaid = "₱${obj.getDouble("rental_fee")}",
                                status = obj.getString("status")
                            )
                        )
                    }

                    activity?.runOnUiThread {
                        if (isAdded) {
                            rentalAdapter = RentalHistoryAdapter(rentals)
                            recyclerView.adapter = rentalAdapter
                        }
                    }
                } else {
                    requireActivity().runOnUiThread {
                        Toast.makeText(requireContext(), "No data found", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })
    }
}

data class RentalHistoryModel(
    val carName: String,
    val startDate: String,
    val endDate: String,
    val amountPaid: String,
    val status: String
)

class RentalHistoryAdapter(private val rentals: List<RentalHistoryModel>) :
    RecyclerView.Adapter<RentalHistoryAdapter.HistoryViewHolder>() {

    inner class HistoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val carName: TextView = itemView.findViewById(R.id.textOngoingCarName)
        val rentalStartDate: TextView = itemView.findViewById(R.id.textOngoingRentalDate)
        val rentalEndDate: TextView = itemView.findViewById(R.id.textEndRentalDate)
        val status: TextView = itemView.findViewById(R.id.textOngoingStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ongoing_rental, parent, false)
        return HistoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        val item = rentals[position]
        holder.carName.text = item.carName
        holder.rentalStartDate.text = "Start Date: ${item.startDate}"
        holder.rentalEndDate.text = "End Date: ${item.endDate}"
        holder.status.text = "Status: ${item.status}"
    }

    override fun getItemCount(): Int = rentals.size
}
