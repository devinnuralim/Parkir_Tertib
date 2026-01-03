package com.example.parkirtertib

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.parkirtertib.databinding.FragmentHomeBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        try {
            auth = FirebaseAuth.getInstance()
            firestore = FirebaseFirestore.getInstance()

            setupUI()
            setupClickListeners()
            setupAuthButtons()

            Log.d("HomeFragment", "Fragment initialized successfully")
        } catch (e: Exception) {
            Log.e("HomeFragment", "Error in onViewCreated", e)
        }
    }
    private fun setupUI() {
        loadUserData()
        updateUIBasedOnAuthState()
    }
    private fun updateUIBasedOnAuthState() {
        val currentUser = auth.currentUser
        binding.layoutNotLoggedIn.visibility = if (currentUser == null) View.VISIBLE else View.GONE
        binding.layoutLoggedIn.visibility = if (currentUser != null) View.VISIBLE else View.GONE
    }
    private fun setupAuthButtons() {
        binding.btnLogin.setOnClickListener { navigateToLogin() }
        binding.btnDaftar.setOnClickListener { navigateToRegister() }
        binding.btnLupaPassword.setOnClickListener { navigateToForgotPassword() }
    }
    private fun setupClickListeners() {
        binding.btnMasukParkir.setOnClickListener { handleMasukParkirClick() }
        binding.cardRiwayat.setOnClickListener { navigateToRiwayat() }
        binding.cardProfile.setOnClickListener { navigateToProfile() }
        binding.cardBantuan.setOnClickListener { navigateToHelp() }
        binding.cardPengaturan.setOnClickListener { navigateToSettings() }

    }
    private fun handleMasukParkirClick() {
        if (auth.currentUser != null) {
            safeNavigate(R.id.action_homeFragment_to_formMasukFragment)
        } else {
            Toast.makeText(requireContext(), "Silakan login terlebih dahulu", Toast.LENGTH_SHORT).show()
            navigateToLogin()
        }
    }
    private fun safeNavigate(actionId: Int) {
        try {
            findNavController().navigate(actionId)
        } catch (e: Exception) {
            Log.e("HomeFragment", "Navigasi gagal untuk ID: $actionId", e)
            Toast.makeText(requireContext(), "Fitur belum siap atau konfigurasi salah", Toast.LENGTH_SHORT).show()
        }
    }
    private fun loadUserData() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            binding.tvUserEmail.text = currentUser.email
            loadUserDataFromFirestore(currentUser.uid)
        }
    }
    private fun loadUserDataFromFirestore(userId: String) {
        firestore.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    // Update UI jika perlu data tambahan (seperti nama)
                }
            }
    }
    // --- NAVIGATION HELPERS ---
    private fun navigateToLogin() = safeNavigate(R.id.action_homeFragment_to_loginFragment)
    private fun navigateToRegister() = safeNavigate(R.id.action_homeFragment_to_registerFragment)
    private fun navigateToForgotPassword() = safeNavigate(R.id.action_homeFragment_to_lupaPasswordFragment)
    private fun navigateToProfile() = safeNavigate(R.id.action_homeFragment_to_profileFragment)
    private fun navigateToRiwayat() = safeNavigate(R.id.action_homeFragment_to_riwayatFragment)
    private fun navigateToSettings() = safeNavigate(R.id.action_homeFragment_to_settingsFragment)
    private fun navigateToHelp() = safeNavigate(R.id.action_homeFragment_to_helpFragment)

    override fun onResume() {
        super.onResume()
        updateUIBasedOnAuthState()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}