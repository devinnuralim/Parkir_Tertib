package com.example.parkirtertib

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.parkirtertib.databinding.ItemRiwayatBinding
import com.example.parkirtertib.model.RiwayatParkir
import android.util.Log
import java.text.NumberFormat
import java.util.*

class RiwayatAdapter(
    private var listRiwayat: MutableList<RiwayatParkir>
) : RecyclerView.Adapter<RiwayatAdapter.RiwayatViewHolder>() {

    inner class RiwayatViewHolder(private val binding: ItemRiwayatBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(riwayat: RiwayatParkir) {
            binding.apply {
                // 1. MENAMPILKAN LOKASI (DENGAN VALIDASI)
                // Jika lokasiParkir null atau kosong, kita beri teks default agar tidak terlihat kosong melompong
                tvLokasi.text = if (!riwayat.lokasiParkir.isNullOrBlank()) {
                    riwayat.lokasiParkir
                } else {
                    "Tidak Ada"
                }

                // 2. DATA DASAR
                tvTanggal.text = riwayat.tanggal.ifEmpty { "-" }
                tvPlatNomor.text = riwayat.platNomor.ifEmpty { "-" }
                tvJamMasuk.text = riwayat.jamMasuk.ifEmpty { "-" }
                tvJamKeluar.text = riwayat.jamKeluar ?: "-"

                // DEBUG: Perhatikan log ini di Logcat saat aplikasi jalan
                Log.d("CEK_LOKASI", "Plat: ${riwayat.platNomor} -> Lokasi di Model: '${riwayat.lokasiParkir}'")

                val context = binding.root.context

                // 3. LOGIKA STATUS & WARNA
                val statusClean = riwayat.status.lowercase().trim()
                tvStatus.text = statusClean.replaceFirstChar { it.uppercase() }

                // Warna Status
                val colorStatus = if (statusClean == "aktif") {
                    android.R.color.holo_orange_light
                } else {
                    android.R.color.holo_green_light
                }
                tvStatus.setTextColor(ContextCompat.getColor(context, colorStatus))

                // 4. FORMAT BIAYA
                tvBiaya.text = formatBiaya(riwayat.biaya)

                // Warna Biaya
                val colorBiaya = if (statusClean == "selesai") {
                    android.R.color.white // Biaya lebih jelas jika sudah selesai
                } else {
                    android.R.color.darker_gray
                }
                tvBiaya.setTextColor(ContextCompat.getColor(context, colorBiaya))
            }
        }

        private fun formatBiaya(biaya: Int): String {
            return try {
                val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
                "Rp ${formatter.format(biaya)}"
            } catch (e: Exception) {
                "Rp $biaya"
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RiwayatViewHolder {
        return RiwayatViewHolder(
            ItemRiwayatBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
    }

    override fun onBindViewHolder(holder: RiwayatViewHolder, position: Int) {
        holder.bind(listRiwayat[position])
    }

    override fun getItemCount(): Int = listRiwayat.size

    fun updateData(newList: List<RiwayatParkir>) {
        listRiwayat.clear()
        listRiwayat.addAll(newList)
        notifyDataSetChanged()
    }
}