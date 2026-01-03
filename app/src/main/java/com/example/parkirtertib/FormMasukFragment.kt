package com.example.parkirtertib

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.parkirtertib.databinding.FragmentFormMasukBinding
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class FormMasukFragment : Fragment(), OnMapReadyCallback {

    private var _binding: FragmentFormMasukBinding? = null
    private val binding get() = _binding!!
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private var googleMap: GoogleMap? = null

    // Variabel global untuk menyimpan lokasi yang dipilih dari peta
    private var lokasiTerpilih: String = "UAD Kampus 4 (Utama)"

    private lateinit var timeHandler: Handler
    private lateinit var timeRunnable: Runnable

    private val vehicleTypes = arrayOf("Motor", "Mobil", "Truk Kecil")

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFormMasukBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Inisialisasi Map Fragment
        val mapFragment = childFragmentManager.findFragmentById(R.id.map) as SupportMapFragment?
        mapFragment?.getMapAsync(this)

        // 2. Setup Komponen UI
        setupUI()
        setupDropdown()
        setupClickListeners()
        startTimeUpdater()
        loadUserProfile()
    }

    // Fungsi saat Peta Siap
    override fun onMapReady(map: GoogleMap) {
        googleMap = map

        // Koordinat titik-titik parkir
        val uadKampus4 = LatLng(-7.833377, 110.3831413)
        val parkirTimur = LatLng(-7.833150, 110.384200)
        val parkirBarat = LatLng(-7.833500, 110.382200)
        val parkirSelatan = LatLng(-7.834500, 110.383100)
        val parkirUtara = LatLng(-7.832200, 110.3831413)
        val parkirCadangan = LatLng(-7.833800, 110.385000)

        // Tambahkan Marker
        googleMap?.addMarker(MarkerOptions().position(uadKampus4).title("UAD Kampus 4 (Utama)"))
        googleMap?.addMarker(MarkerOptions().position(parkirTimur).title("Parkir Timur").snippet("Khusus Motor"))
        googleMap?.addMarker(MarkerOptions().position(parkirBarat).title("Parkir Barat").snippet("Area Dosen/Karyawan"))
        googleMap?.addMarker(MarkerOptions().position(parkirSelatan).title("Parkir Selatan").snippet("Area Masjid"))
        googleMap?.addMarker(MarkerOptions().position(parkirUtara).title("Parkir Utara").snippet("Pintu Masuk Utama"))
        googleMap?.addMarker(MarkerOptions().position(parkirCadangan).title("Parkir Cadangan").snippet("Kapasitas Luas"))

        // Fokus kamera
        googleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(uadKampus4, 16f))

        // LISTENER: Menangkap lokasi saat Marker diklik
        googleMap?.setOnMarkerClickListener { marker ->
            lokasiTerpilih = marker.title ?: "Lokasi Umum"
            // Tampilkan feedback ke user lokasi mana yang dipilih
            Toast.makeText(requireContext(), "Lokasi dipilih: $lokasiTerpilih", Toast.LENGTH_SHORT).show()
            false // return false agar info window (nama lokasi) tetap muncul
        }

        try {
            googleMap?.isMyLocationEnabled = true
        } catch (e: SecurityException) {
            Log.e("Maps", "Izin lokasi tidak tersedia: ${e.message}")
        }
        googleMap?.uiSettings?.isZoomControlsEnabled = true
    }

    private fun handleParkingEntry() {
        val plat = binding.etPlatNomor.text.toString().trim().uppercase()
        val jenis = binding.etJenisKendaraan.text.toString().trim()

        if (plat.isEmpty() || jenis.isEmpty()) {
            Toast.makeText(requireContext(), "Lengkapi data kendaraan", Toast.LENGTH_SHORT).show()
            return
        }

        // Menyiapkan data untuk dikirim ke Firebase
        val data = hashMapOf(
            "idUser" to (auth.currentUser?.uid ?: ""),
            "platNomor" to plat,
            "jenisKendaraan" to jenis,
            "lokasiParkir" to lokasiTerpilih, // DATA LOKASI DARI MAP MASUK KE SINI
            "waktuMasuk" to Date(),
            "status" to "aktif"
        )

        db.collection("parkir_masuk").add(data)
            .addOnSuccessListener {
                Toast.makeText(requireContext(), "Kendaraan $plat berhasil masuk di $lokasiTerpilih", Toast.LENGTH_SHORT).show()
                clearForm()
            }
            .addOnFailureListener { e ->
                Toast.makeText(requireContext(), "Gagal: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun handleParkingExit() {
        val plat = binding.etPlatNomor.text.toString().trim().uppercase()
        if (plat.isEmpty()) {
            binding.etPlatNomor.error = "Isi plat nomor"
            return
        }

        db.collection("parkir_masuk")
            .whereEqualTo("platNomor", plat)
            .whereEqualTo("status", "aktif")
            .get()
            .addOnSuccessListener { docs ->
                if (docs.isEmpty) {
                    Toast.makeText(requireContext(), "Kendaraan tidak ditemukan di area parkir", Toast.LENGTH_SHORT).show()
                } else {
                    val docId = docs.documents[0].id
                    db.collection("parkir_masuk").document(docId).update("status", "selesai")
                    Toast.makeText(requireContext(), "Kendaraan $plat telah keluar", Toast.LENGTH_SHORT).show()
                    clearForm()
                }
            }
    }

    private fun setupUI() {
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        binding.tvGreeting.text = when (currentHour) {
            in 5..10 -> "Selamat Pagi"
            in 11..14 -> "Selamat Siang"
            in 15..17 -> "Selamat Sore"
            else -> "Selamat Malam"
        }

        val dateFormat = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id"))
        binding.tvCurrentDate.text = dateFormat.format(Date())
    }

    private fun setupDropdown() {
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, vehicleTypes)
        binding.etJenisKendaraan.setAdapter(adapter)
    }

    private fun setupClickListeners() {
        binding.btnMasuk.setOnClickListener { handleParkingEntry() }
        binding.btnKeluar.setOnClickListener { handleParkingExit() }
        binding.btnClearForm.setOnClickListener { clearForm() }
    }

    private fun startTimeUpdater() {
        timeHandler = Handler(Looper.getMainLooper())
        timeRunnable = object : Runnable {
            override fun run() {
                val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                binding.tvCurrentTime.text = "${timeFormat.format(Date())} WIB"
                timeHandler.postDelayed(this, 1000)
            }
        }
        timeHandler.post(timeRunnable)
    }

    private fun loadUserProfile() {
        val user = auth.currentUser
        binding.tvUserName.text = if (!user?.displayName.isNullOrEmpty()) user?.displayName else "Admin Parkir"
    }

    private fun clearForm() {
        binding.etPlatNomor.text?.clear()
        binding.etJenisKendaraan.text?.clear()
        binding.etPlatNomor.error = null
        // Reset lokasi terpilih ke default setelah form bersih
        lokasiTerpilih = "UAD Kampus 4 (Utama)"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (::timeHandler.isInitialized) timeHandler.removeCallbacks(timeRunnable)
        _binding = null
    }
}