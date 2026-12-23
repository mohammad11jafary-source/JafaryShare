package com.jafarishare.databinding

import android.view.LayoutInflater
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

class ActivityMainBinding private constructor(
    val root: ConstraintLayout,
    val tvTitle: TextView,
    val tvSubtitle: TextView,
    val layoutMode: android.widget.LinearLayout,
    val btnSendMode: MaterialButton,
    val btnReceiveMode: MaterialButton,
    val cardInfo: MaterialCardView,
    val tvStatus: TextView,
    val tvIpAddress: TextView,
    val progressBar: ProgressBar,
    val tvProgress: TextView,
    val btnSelectFile: MaterialButton,
    val layoutIpInput: TextInputLayout,
    val etIpAddress: TextInputEditText,
    val btnConnect: MaterialButton,
    val btnCancel: MaterialButton
) {
    companion object {
        fun inflate(inflater: LayoutInflater): ActivityMainBinding {
            val root = inflater.inflate(com.jafarishare.R.layout.activity_main, null) as ConstraintLayout
            
            return ActivityMainBinding(
                root = root,
                tvTitle = root.findViewById(com.jafarishare.R.id.tvTitle),
                tvSubtitle = root.findViewById(com.jafarishare.R.id.tvSubtitle),
                layoutMode = root.findViewById(com.jafarishare.R.id.layoutMode),
                btnSendMode = root.findViewById(com.jafarishare.R.id.btnSendMode),
                btnReceiveMode = root.findViewById(com.jafarishare.R.id.btnReceiveMode),
                cardInfo = root.findViewById(com.jafarishare.R.id.cardInfo),
                tvStatus = root.findViewById(com.jafarishare.R.id.tvStatus),
                tvIpAddress = root.findViewById(com.jafarishare.R.id.tvIpAddress),
                progressBar = root.findViewById(com.jafarishare.R.id.progressBar),
                tvProgress = root.findViewById(com.jafarishare.R.id.tvProgress),
                btnSelectFile = root.findViewById(com.jafarishare.R.id.btnSelectFile),
                layoutIpInput = root.findViewById(com.jafarishare.R.id.layoutIpInput),
                etIpAddress = root.findViewById(com.jafarishare.R.id.etIpAddress),
                btnConnect = root.findViewById(com.jafarishare.R.id.btnConnect),
                btnCancel = root.findViewById(com.jafarishare.R.id.btnCancel)
            )
        }
    }
}
