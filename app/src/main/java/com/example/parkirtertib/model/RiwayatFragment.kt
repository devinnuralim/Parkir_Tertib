package com.example.parkirtertib

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.parkirtertib.databinding.FragmentRiwayatBinding
import com.example.parkirtertib.model.RiwayatParkir
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.*

class RiwayatFragment : Fragment() {
    private var _binding: FragmentRiwayatBinding? = null
    private val binding get() = _binding!!
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var adapter: RiwayatAdapter
    private val listRiwayat = mutableListOf<RiwayatParkir>()
    private val originalList = mutableListOf<RiwayatParkir>()
    private var riwayatListener: ListenerRegistration? = null
    private var parkirMasukListener: ListenerRegistration? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRiwayatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        setupRecyclerView()
        setupClickListeners()
        fetchDataWithRealTimeUpdates()
    }

    private fun setupRecyclerView() {
        adapter = RiwayatAdapter(listRiwayat)
        binding.recyclerriwayat.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@RiwayatFragment.adapter
        }
    }

    private fun setupClickListeners() {
        binding.btnRefresh?.setOnClickListener {
            fetchDataWithRealTimeUpdates()
        }

        binding.etSearch?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filterData(s.toString())
            }
        })

        binding.btnShowAll?.setOnClickListener { showAllData() }
        binding.btnFilterAktif?.setOnClickListener { filterByStatus("aktif") }
        binding.btnFilterSelesai?.setOnClickListener { filterByStatus("selesai") }
        binding.btnSortTanggal?.setOnClickListener { sortByDate() }
        binding.btnSortBiaya.setOnClickListener { sortByBiaya() }
    }

    private fun fetchDataWithRealTimeUpdates() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            showEmptyState("Silakan login terlebih dahulu")
            return
        }

        val userId = currentUser.uid
        showLoading(true)

        riwayatListener?.remove()
        parkirMasukListener?.remove()

        setupRiwayatListener(userId)
        setupParkirMasukListener(userId)
    }

    private fun setupRiwayatListener(userId: String) {
        riwayatListener = firestore.collection("riwayat_parkir")
            .whereEqualTo("idUser", userId)
            .orderBy("waktuMasuk", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("RiwayatFragment", "Error riwayat_parkir", error)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    processRiwayatData(snapshot.documents)
                }
            }
    }

    private fun setupParkirMasukListener(userId: String) {
        parkirMasukListener = firestore.collection("parkir_masuk")
            .whereEqualTo("idUser", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    showLoading(false)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    processParkirMasukData(snapshot.documents)
                }
                showLoading(false)
            }
    }

    private fun processRiwayatData(documents: List<com.google.firebase.firestore.DocumentSnapshot>) {
        val riwayatData = documents.mapNotNull { createRiwayatFromDocument(it) }
        updateListWithRiwayatData(riwayatData)
    }

    private fun processParkirMasukData(documents: List<com.google.firebase.firestore.DocumentSnapshot>) {
        val parkirMasukData = documents.mapNotNull { createRiwayatFromDocument(it) }
        updateListWithParkirMasukData(parkirMasukData)
    }

    private fun updateListWithRiwayatData(riwayatData: List<RiwayatParkir>) {
        originalList.removeAll { existing -> riwayatData.any { it.id == existing.id } }
        originalList.addAll(riwayatData)
        updateUI()
    }

    private fun updateListWithParkirMasukData(parkirMasukData: List<RiwayatParkir>) {
        // Hapus data aktif yang lama agar tidak duplikat saat update real-time
        originalList.removeAll { it.status == "aktif" }

        for (parkirData in parkirMasukData) {
            val existsInSelesai = originalList.any {
                it.platNomor == parkirData.platNomor && it.status == "selesai"
            }
            if (!existsInSelesai) {
                originalList.add(parkirData)
            }
        }

        originalList.sortByDescending { it.waktuMasuk }
        updateUI()
    }

    private fun createRiwayatFromDocument(document: com.google.firebase.firestore.DocumentSnapshot): RiwayatParkir? {
        try {
            val data = document.data ?: return null

            // LOGIKA PERBAIKAN LOKASI (AMBIL DARI FIREBASE)
            val lokasi = data["lokasiParkir"] as? String ?: data["lokasi_parkir"] as? String ?: ""

            val platNomor = data["platNomor"] as? String ?: data["plat_nomor"] as? String ?: ""
            val statusField = data["status"] as? String ?: ""

            val biaya = when (val b = data["biaya"]) {
                is Long -> b.toInt()
                is Number -> b.toInt()
                else -> 0
            }

            val waktuMasuk = data["waktuMasuk"] as? com.google.firebase.Timestamp
            val waktuKeluar = data["waktuKeluar"] as? com.google.firebase.Timestamp

            // Jika waktuKeluar ada, maka selesai, jika tidak maka aktif
            val statusFinal = if (waktuKeluar != null || statusField == "selesai") "selesai" else "aktif"

            val dateFormat = SimpleDateFormat("dd MMM", Locale("id", "ID"))
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

            val tanggal = waktuMasuk?.toDate()?.let { dateFormat.format(it) } ?: ""
            val jamMasuk = waktuMasuk?.toDate()?.let { timeFormat.format(it) } ?: ""
            val jamKeluar = waktuKeluar?.toDate()?.let { timeFormat.format(it) } ?: "-"

            return RiwayatParkir(
                id = document.id,
                idUser = data["idUser"] as? String ?: "",
                tanggal = tanggal,
                platNomor = platNomor,
                lokasiParkir = lokasi, // Mengisi lokasi yang diambil tadi
                jamMasuk = jamMasuk,
                jamKeluar = jamKeluar,
                waktuMasuk = waktuMasuk,
                waktuKeluar = waktuKeluar,
                biaya = biaya,
                status = statusFinal
            )
        } catch (e: Exception) {
            return null
        }
    }

    private fun updateUI() {
        listRiwayat.clear()
        listRiwayat.addAll(originalList)

        if (listRiwayat.isEmpty()) {
            showEmptyState("Belum ada riwayat")
        } else {
            showData()
            adapter.notifyDataSetChanged()
        }
        updateStatistics()
    }

    private fun updateStatistics() {
        binding.tvTotalParkir?.text = "${originalList.size}"
        binding.tvParkirAktif?.text = "${originalList.count { it.status == "aktif" }}"
        binding.tvParkirSelesai?.text = "${originalList.count { it.status == "selesai" }}"

        val totalBiaya = originalList.sumOf { it.biaya }
        binding.tvTotalBiaya?.text = "Rp ${String.format("%,d", totalBiaya)}"
    }

    private fun filterData(query: String) {
        val filtered = if (query.isEmpty()) originalList else {
            originalList.filter { it.platNomor.contains(query, ignoreCase = true) }
        }
        listRiwayat.clear()
        listRiwayat.addAll(filtered)
        adapter.notifyDataSetChanged()
    }

    private fun showAllData() { filterData("") }

    private fun filterByStatus(status: String) {
        val filtered = originalList.filter { it.status.lowercase() == status.lowercase() }
        listRiwayat.clear()
        listRiwayat.addAll(filtered)
        adapter.notifyDataSetChanged()
    }

    private fun sortByDate() {
        listRiwayat.sortByDescending { it.waktuMasuk }
        adapter.notifyDataSetChanged()
    }

    private fun sortByBiaya() {
        listRiwayat.sortByDescending { it.biaya }
        adapter.notifyDataSetChanged()
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar?.visibility = if (show) View.VISIBLE else View.GONE
    }

    private fun showData() {
        binding.recyclerriwayat.visibility = View.VISIBLE
        binding.layoutEmpty?.visibility = View.GONE
    }

    private fun showEmptyState(msg: String) {
        binding.recyclerriwayat.visibility = View.GONE
        binding.layoutEmpty?.visibility = View.VISIBLE
        binding.tvEmptyMessage?.text = msg
    }

    override fun onDestroyView() {
        super.onDestroyView()
        riwayatListener?.remove()
        parkirMasukListener?.remove()
        _binding = null
    }
}