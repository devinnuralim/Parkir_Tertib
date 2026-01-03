package com.example.parkirtertib.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.PropertyName

data class RiwayatParkir(
    var id: String = "",
    var idUser: String = "",
    var tanggal: String = "",
    var platNomor: String = "",
    var jenisKendaraan: String = "",

    // PASTI KAN BAGIAN INI SAMA PERSIS DENGAN FIREBASE
    @get:PropertyName("lokasiParkir")
    @set:PropertyName("lokasiParkir")
    var lokasiParkir: String = "",

    var jamMasuk: String = "",
    var jamKeluar: String? = null,
    var waktuMasuk: Timestamp? = null,
    var waktuKeluar: Timestamp? = null,
    var durasi: String? = null,
    var biaya: Int = 0,
    var status: String = "aktif"
)