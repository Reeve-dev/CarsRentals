// AdminPendingRentalsAdapter.kt
package com.example.carrentals.admin

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.example.carrentals.R
import okhttp3.*
import java.io.IOException

class AdminPendingRentalsAdapter(
    private val context: Context,
    private val rentals: List<PendingRental>,
    private val refreshCallback: () -> Unit
) : RecyclerView.Adapter<AdminPendingRentalsAdapter.PendingRentalViewHolder>() {

    inner class PendingRentalViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val carInfo: TextView = view.findViewById(R.id.textCarInfo)
        val userInfo: TextView = view.findViewById(R.id.textUserInfo)
        val rentalPeriod: TextView = view.findViewById(R.id.textRentalPeriod)
        val rentalFee: TextView = view.findViewById(R.id.textFee)
        val btnApprove: Button = view.findViewById(R.id.btnApprove)
        val btnReject: Button = view.findViewById(R.id.btnReject)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PendingRentalViewHolder {
        val view = LayoutInflater.from(context).inflate(R.layout.item_pending_rental, parent, false)
        return PendingRentalViewHolder(view)
    }

    override fun onBindViewHolder(holder: PendingRentalViewHolder, position: Int) {
        val item = rentals[position]
        holder.carInfo.text = "Car: ${item.carModel}"
        holder.userInfo.text = "Requested by: ${item.username}"
        holder.rentalPeriod.text = "${item.startDate} – ${item.endDate}"
        holder.rentalFee.text = "Amount: ₱${item.rentalFee}"

        holder.btnApprove.setOnClickListener {
            handleRentalAction(item.id, "approve_rental")
        }

        holder.btnReject.setOnClickListener {
            handleRentalAction(item.id, "reject_rental")
        }
    }

    override fun getItemCount(): Int = rentals.size

    private fun handleRentalAction(id: Int, action: String) {
        val client = OkHttpClient()
        val body = FormBody.Builder()
            .add("action", action)
            .add("id", id.toString())
            .build()

        val request = Request.Builder()
            .url("http://192.168.100.15/Car_rentals/rental_actions.php")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Toast.makeText(context, "Failed to update rental", Toast.LENGTH_SHORT).show()
            }

            override fun onResponse(call: Call, response: Response) {
                val result = response.body?.string() ?: ""
                if (response.isSuccessful && result.contains("success")) {
                    (context as? android.app.Activity)?.runOnUiThread {
                        Toast.makeText(context, "Rental updated", Toast.LENGTH_SHORT).show()
                        refreshCallback()
                    }
                } else {
                    Toast.makeText(context, "Update failed", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }
}

// Data model
data class PendingRental(
    val id: Int,
    val username: String,
    val carModel: String,
    val startDate: String,
    val endDate: String,
    val rentalFee: Double
)
