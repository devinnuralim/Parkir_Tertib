package com.example.parkirtertib

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.findNavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.parkirtertib.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Inisialisasi NavHostFragment dan NavController dengan cara yang lebih aman
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment_container) as NavHostFragment
        navController = navHostFragment.navController

        // Hubungkan Bottom Navigation View dengan NavController
        binding.navView.setupWithNavController(navController)

        // Control visibilitas BottomNav (Sembunyikan saat di Login/Register/Lupa Password)
        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.loginFragment, R.id.registerFragment, R.id.lupaPasswordFragment -> {
                    binding.navView.visibility = View.GONE
                }
                else -> {
                    binding.navView.visibility = View.VISIBLE
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()

        // Cek status login Firebase
        val currentUser = FirebaseAuth.getInstance().currentUser

        // Jika tidak ada user, paksa ke halaman login
        if (currentUser == null) {
            // Gunakan try-catch untuk menghindari crash jika navigasi dipanggil terlalu cepat
            try {
                navController.navigate(R.id.loginFragment)
            } catch (e: Exception) {
                // Navigasi gagal, biasanya karena fragment belum siap
            }
        }
    }
}