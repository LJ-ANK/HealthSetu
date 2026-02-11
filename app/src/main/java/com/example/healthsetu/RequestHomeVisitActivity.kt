package com.example.healthsetu

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.healthsetu.firebase.FirebaseManager
import com.example.healthsetu.models.HomeVisitRequest
import com.example.healthsetu.models.User
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.Timestamp

class RequestHomeVisitActivity : AppCompatActivity() {

    private lateinit var rvHealthWorkers: RecyclerView
    private lateinit var tvNoHW: TextView
    private lateinit var cardSelectedHW: View
    private lateinit var tvSelectedHW: TextView
    private lateinit var btnClearHW: View
    private lateinit var spinnerReason: Spinner
    private lateinit var etNotes: TextInputEditText
    private lateinit var btnSubmitRequest: MaterialButton
    private lateinit var btnCancel: MaterialButton
    private lateinit var progressBar: ProgressBar

    private var selectedHealthWorker: User? = null
    private var currentUser: User? = null

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_request_home_visit)

        supportActionBar?.title = getString(R.string.request_home_visit)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        initViews()
        setupReasonSpinner()
        loadCurrentUser()
        loadHealthWorkers()
    }

    private fun initViews() {
        rvHealthWorkers = findViewById(R.id.rvHealthWorkers)
        tvNoHW = findViewById(R.id.tvNoHW)
        cardSelectedHW = findViewById(R.id.cardSelectedHW)
        tvSelectedHW = findViewById(R.id.tvSelectedHW)
        btnClearHW = findViewById(R.id.btnClearHW)
        spinnerReason = findViewById(R.id.spinnerReason)
        etNotes = findViewById(R.id.etNotes)
        btnSubmitRequest = findViewById(R.id.btnSubmitRequest)
        btnCancel = findViewById(R.id.btnCancel)
        progressBar = findViewById(R.id.progressBar)

        rvHealthWorkers.layoutManager = LinearLayoutManager(this)

        btnClearHW.setOnClickListener {
            selectedHealthWorker = null
            cardSelectedHW.visibility = View.GONE
            rvHealthWorkers.visibility = View.VISIBLE
            updateSubmitState()
        }

        btnSubmitRequest.setOnClickListener { submitRequest() }
        btnCancel.setOnClickListener { finish() }
    }

    private fun setupReasonSpinner() {
        val reasons = arrayOf(
            getString(R.string.select_reason),
            getString(R.string.reason_general_checkup),
            getString(R.string.reason_fever_illness),
            getString(R.string.reason_bp_sugar_check),
            getString(R.string.reason_vaccination),
            getString(R.string.reason_elderly_care),
            getString(R.string.reason_pregnancy_care),
            getString(R.string.reason_child_health),
            getString(R.string.reason_other)
        )
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, reasons)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerReason.adapter = adapter

        spinnerReason.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateSubmitState()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun loadCurrentUser() {
        val userId = FirebaseManager.getInstance().getCurrentUserId() ?: return

        FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.REGISTERED_USERS)
            .document(userId)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    currentUser = doc.toObject(User::class.java)
                }
            }
    }

    private fun loadHealthWorkers() {
        FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.REGISTERED_USERS)
            .whereEqualTo("role", "health_worker")
            .get()
            .addOnSuccessListener { documents ->
                val hwList = documents.toObjects(User::class.java)
                if (hwList.isEmpty()) {
                    tvNoHW.visibility = View.VISIBLE
                    rvHealthWorkers.visibility = View.GONE
                } else {
                    tvNoHW.visibility = View.GONE
                    rvHealthWorkers.visibility = View.VISIBLE
                    
                    // Simple adapter for health workers
                    val adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                        private val workers = hwList
                        
                        inner class HWViewHolder(view: View) : RecyclerView.ViewHolder(view) {
                            val nameText: TextView = view.findViewById(android.R.id.text1)
                            
                            init {
                                view.setOnClickListener {
                                    val hw = workers[adapterPosition]
                                    selectedHealthWorker = hw
                                    tvSelectedHW.text = "Selected: ${hw.name}"
                                    cardSelectedHW.visibility = View.VISIBLE
                                    rvHealthWorkers.visibility = View.GONE
                                    updateSubmitState()
                                }
                            }
                        }
                        
                        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                            val view = android.view.LayoutInflater.from(parent.context)
                                .inflate(android.R.layout.simple_list_item_1, parent, false)
                            return HWViewHolder(view)
                        }
                        
                        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                            val hw = workers[position]
                            (holder as HWViewHolder).nameText.text = "${hw.name}\n${hw.village ?: ""}"
                        }
                        
                        override fun getItemCount() = workers.size
                    }
                    
                    rvHealthWorkers.adapter = adapter
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Error loading health workers: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateSubmitState() {
        btnSubmitRequest.isEnabled = selectedHealthWorker != null && spinnerReason.selectedItemPosition > 0
    }

    private fun submitRequest() {
        val hw = selectedHealthWorker ?: return
        val user = currentUser
        val userId = FirebaseManager.getInstance().getCurrentUserId() ?: return

        progressBar.visibility = View.VISIBLE
        btnSubmitRequest.isEnabled = false

        val request = HomeVisitRequest(
            villagerId = userId,
            villagerName = user?.name ?: "",
            villagerPhone = user?.phone ?: "",
            villagerVillage = user?.village ?: "",
            healthWorkerId = hw.id,
            healthWorkerName = hw.name,
            reason = spinnerReason.selectedItem.toString(),
            notes = etNotes.text.toString().trim(),
            status = "pending",
            createdAt = Timestamp.now()
        )

        FirebaseManager.getInstance().getCollection(FirebaseManager.Collections.HOME_VISIT_REQUESTS)
            .add(request)
            .addOnSuccessListener {
                progressBar.visibility = View.GONE
                Toast.makeText(this, getString(R.string.request_sent_success), Toast.LENGTH_LONG).show()
                finish()
            }
            .addOnFailureListener { e ->
                progressBar.visibility = View.GONE
                btnSubmitRequest.isEnabled = true
                Toast.makeText(this, getString(R.string.request_sent_failed, e.message), Toast.LENGTH_LONG).show()
            }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
