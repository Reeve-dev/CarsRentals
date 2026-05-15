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

class YourRentalsFragment : Fragment(R.layout.fragment_your_rentals) {

    private lateinit var recyclerView: RecyclerView
    private lateinit var rentalAdapter: OngoingRentalAdapter
    private val rentalList = mutableListOf<OngoingRentalModel>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recyclerView = view.findViewById(R.id.recyclerViewYourRentals)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        val session = SessionManager(requireContext())
        val userId = session.getUserId()

        val request = Request.Builder()
            .url("http://192.168.100.15/Car_rentals/get_user_rental_history.php?user_id=$userId")
            .build()

        OkHttpClient().newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                activity?.runOnUiThread {
                    Toast.makeText(requireContext(), "Failed to load ongoing rentals", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onResponse(call: Call, response: Response) {
                val result = response.body?.string() ?: return
                val json = JSONObject(result)
                if (json.getBoolean("success")) {
                    val data = json.getJSONArray("data")
                    val ongoing = mutableListOf<OngoingRentalModel>()

                    for (i in 0 until data.length()) {
                        val obj = data.getJSONObject(i)
                        if (obj.getString("status") != "Completed") {
                            ongoing.add(
                                OngoingRentalModel(
                                    carName = obj.getString("car_model"),
                                    startDate = obj.getString("start_date"),
                                    endDate = obj.getString("end_date"),
                                    status = obj.getString("status")
                                )
                            )
                        }
                    }

                    activity?.runOnUiThread {
                        if (isAdded) {
                            rentalAdapter = OngoingRentalAdapter(ongoing)
                            recyclerView.adapter = rentalAdapter
                        }
                    }
                }
            }
        })
    }
}

data class OngoingRentalModel(
    val carName: String,
    val startDate: String,
    val endDate: String,
    val status: String
)

class OngoingRentalAdapter(private val rentals: List<OngoingRentalModel>) :
    RecyclerView.Adapter<OngoingRentalAdapter.RentalViewHolder>() {

    inner class RentalViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val carName: TextView = itemView.findViewById(R.id.textOngoingCarName)
        val startDate: TextView = itemView.findViewById(R.id.textOngoingRentalDate)
        val endDate: TextView = itemView.findViewById(R.id.textEndRentalDate)
        val status: TextView = itemView.findViewById(R.id.textOngoingStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RentalViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ongoing_rental, parent, false)
        return RentalViewHolder(view)
    }

    override fun onBindViewHolder(holder: RentalViewHolder, position: Int) {
        val item = rentals[position]
        holder.carName.text = item.carName
        holder.startDate.text = "Start Date: ${item.startDate}"
        holder.endDate.text = "End Date: ${item.endDate}"
        holder.status.text = "Status: ${item.status}"
    }

    override fun getItemCount(): Int = rentals.size
}
