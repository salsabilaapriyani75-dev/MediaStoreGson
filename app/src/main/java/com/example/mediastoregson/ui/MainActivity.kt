package com.example.mediastoregson.ui

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mediastoregson.R
import com.example.mediastoregson.data.User
import com.example.mediastoregson.data.UserRepository
import com.example.mediastoregson.databinding.ActivityMainBinding
import com.example.mediastoregson.viewmodel.UserViewModel
import com.example.mediastoregson.viewmodel.UserViewModelFactory

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: UserViewModel
    private lateinit var adapter: UserAdapter

    private var selectedImportUri: Uri? = null

    private val exportLauncher =
        registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
        ) { uri ->
            uri?.let {
                viewModel.exportToUri(it)
                Toast.makeText(
                    this,
                    "Data berhasil diekspor",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    private val importLauncher =
        registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            uri?.let {
                selectedImportUri = it
                showImportDialog()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViewModel()
        setupRecyclerView()
        setupButtons()

        viewModel.loadUsers()
        observeUsers()
    }

    private fun setupViewModel() {
        val repository = UserRepository(applicationContext)
        val factory = UserViewModelFactory(repository)

        viewModel = ViewModelProvider(this, factory)[UserViewModel::class.java]
    }

    private fun setupRecyclerView() {
        adapter = UserAdapter(
            onEdit = { user ->
                editUser(user)
            },
            onDelete = { user ->
                deleteUser(user)
            }
        )

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun observeUsers() {
        viewModel.users.observe(this) { users ->
            adapter.submitList(users.toList())
        }
    }

    private fun setupButtons() {
        binding.btnAdd.setOnClickListener {
            saveUser()
        }

        binding.btnExport.setOnClickListener {
            exportLauncher.launch("user.json")
        }

        binding.btnImport.setOnClickListener {
            importLauncher.launch(
                arrayOf("application/json", "*/*")
            )
        }
    }

    private fun saveUser() {
        val id = binding.etId.text.toString().trim()
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()

        if (name.isEmpty() || email.isEmpty()) {
            Toast.makeText(
                this,
                "Nama dan Email harus diisi",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val user = if (id.isEmpty()) {
            User(
                name = name,
                email = email
            )
        } else {
            User(
                id = id,
                name = name,
                email = email
            )
        }

        viewModel.addOrUpdate(user)

        clearForm()

        Toast.makeText(
            this,
            "Data berhasil disimpan",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun editUser(user: User) {
        binding.etId.setText(user.id)
        binding.etName.setText(user.name)
        binding.etEmail.setText(user.email)

        binding.btnAdd.text = getString(R.string.update)
    }

    private fun deleteUser(user: User) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Data")
            .setMessage("Yakin ingin menghapus user dengan id:\n${user.id}?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Ya") { _, _ ->
                viewModel.deleteUser(user)
                if (binding.etId.text.toString() == user.id) {
                    clearForm()
                }
                Toast.makeText(this, "Data berhasil dihapus", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun clearForm() {
        binding.etId.text.clear()
        binding.etName.text.clear()
        binding.etEmail.text.clear()

        binding.btnAdd.text = getString(R.string.add)
    }

    private fun showImportDialog() {
        AlertDialog.Builder(this)
            .setTitle("Import Data")
            .setMessage("Pilih metode import data")
            .setNegativeButton("Batal", null)
            .setNeutralButton("Replace") { _, _ ->
                selectedImportUri?.let {
                    viewModel.importFromUri(it)
                    clearForm()
                    Toast.makeText(
                        this,
                        "Data berhasil diimpor",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setPositiveButton("Merge") { _, _ ->
                selectedImportUri?.let {
                    viewModel.mergeImport(it)
                    clearForm()
                    Toast.makeText(
                        this,
                        "Merge berhasil",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .show()
    }
}