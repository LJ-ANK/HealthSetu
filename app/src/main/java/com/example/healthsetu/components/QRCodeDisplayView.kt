package com.example.healthsetu.components

import android.content.Context
import android.graphics.Bitmap
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.healthsetu.R
import com.example.healthsetu.utils.QRCodeUtils

/**
 * Custom view for displaying QR codes with health card information
 * Shows the QR code bitmap and associated health card details
 */
class QRCodeDisplayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {
    
    private val qrCodeImageView: ImageView
    private val cardIdTextView: TextView
    private val bloodGroupTextView: TextView
    private val statusTextView: TextView
    
    init {
        orientation = VERTICAL
        LayoutInflater.from(context).inflate(R.layout.view_qr_code_display, this, true)
        
        qrCodeImageView = findViewById(R.id.iv_qr_code)
        cardIdTextView = findViewById(R.id.tv_card_id)
        bloodGroupTextView = findViewById(R.id.tv_blood_group)
        statusTextView = findViewById(R.id.tv_status)
    }
    
    /**
     * Displays a QR code with health card information
     * 
     * @param qrData The QR code data string
     * @param cardId The health card ID
     * @param bloodGroup The patient's blood group
     * @param size The size of the QR code bitmap (default 512x512)
     */
    fun displayQRCode(
        qrData: String,
        cardId: String,
        bloodGroup: String,
        size: Int = 512
    ) {
        // Generate QR code bitmap
        val qrBitmap = QRCodeUtils.generateQRCode(qrData, size, size)
        
        if (qrBitmap != null) {
            qrCodeImageView.setImageBitmap(qrBitmap)
            cardIdTextView.text = "Card ID: $cardId"
            bloodGroupTextView.text = "Blood Group: $bloodGroup"
            statusTextView.text = "✓ QR Code Generated"
            statusTextView.setTextColor(context.getColor(android.R.color.holo_green_dark))
        } else {
            showError("Failed to generate QR code")
        }
    }
    
    /**
     * Displays a QR code bitmap directly
     * 
     * @param bitmap The QR code bitmap
     * @param cardId The health card ID
     * @param bloodGroup The patient's blood group
     */
    fun displayQRCode(bitmap: Bitmap, cardId: String, bloodGroup: String) {
        qrCodeImageView.setImageBitmap(bitmap)
        cardIdTextView.text = "Card ID: $cardId"
        bloodGroupTextView.text = "Blood Group: $bloodGroup"
        statusTextView.text = "✓ QR Code Ready"
        statusTextView.setTextColor(context.getColor(android.R.color.holo_green_dark))
    }
    
    /**
     * Shows an error message
     * 
     * @param message The error message to display
     */
    fun showError(message: String) {
        qrCodeImageView.setImageResource(R.drawable.ic_error)
        cardIdTextView.text = ""
        bloodGroupTextView.text = ""
        statusTextView.text = "✗ $message"
        statusTextView.setTextColor(context.getColor(android.R.color.holo_red_dark))
    }
    
    /**
     * Shows a loading state
     */
    fun showLoading() {
        qrCodeImageView.setImageResource(R.drawable.ic_loading)
        cardIdTextView.text = ""
        bloodGroupTextView.text = ""
        statusTextView.text = "Generating QR Code..."
        statusTextView.setTextColor(context.getColor(android.R.color.darker_gray))
    }
    
    /**
     * Clears the display
     */
    fun clear() {
        qrCodeImageView.setImageDrawable(null)
        cardIdTextView.text = ""
        bloodGroupTextView.text = ""
        statusTextView.text = ""
    }
}