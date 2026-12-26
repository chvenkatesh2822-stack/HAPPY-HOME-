package com.example.core

import androidx.compose.runtime.staticCompositionLocalOf

data class AppCopy(
    val isTelugu: Boolean,
    val tagline: String = if (isTelugu) {
        "AC, ఫ్రిడ్జ్, వాషింగ్ మెషిన్ & PCB టెక్నీషియన్ల కోసం ఆల్-ఇన్-వన్ హబ్. నేర్చుకోండి, షేర్ చేయండి & కలిసి ఎదగండి."
    } else {
        "All-in-One Hub for AC, Fridge, Washing Machine & PCB Technicians. Learn, Share & Grow Together."
    },
    val poweredBy: String = "Powered by Venkatesh Chinthala",
    val instagramBrand: String = "Papam Pillodu",
    val tabHome: String = if (isTelugu) "హోమ్" else "Home",
    val tabParts: String = if (isTelugu) "పార్ట్స్" else "Spare Parts",
    val tabMarket: String = if (isTelugu) "మార్కెట్" else "Market",
    val tabVideos: String = if (isTelugu) "వీడియోలు" else "Videos",
    val tabAi: String = if (isTelugu) "ఏఐ సహాయకుడు" else "AI Assistant",
    val tabSettings: String = if (isTelugu) "సెట్టింగ్స్" else "Settings",
    val approvalsInbox: String = if (isTelugu) "ఆమోదాలు" else "Approvals",
    val searchHint: String = if (isTelugu) "పేరు, ఫోన్, మోడల్, ఎర్రర్ కోడ్..." else "Search name, phone, model, error code...",
    val todaysJobs: String = if (isTelugu) "ఈరోజు జాబ్స్" else "Today's Jobs",
    val pendingJobs: String = if (isTelugu) "పెండింగ్" else "Pending Jobs",
    val completedJobs: String = if (isTelugu) "పూర్తయినవి" else "Completed",
    val todaysCollection: String = if (isTelugu) "ఈరోజు వసూలు" else "Today's Collection",
    val pendingAmount: String = if (isTelugu) "బాకీ మొత్తం" else "Pending Amount",
    val monthlyRevenue: String = if (isTelugu) "నెలవారీ ఆదాయం" else "Monthly Revenue",
    val quickActions: String = if (isTelugu) "త్వరిత చర్యలు" else "Quick Actions",
    val newJob: String = if (isTelugu) "కొత్త జాబ్" else "New Job",
    val scanPart: String = if (isTelugu) "AI స్కానర్" else "AI Scanner",
    val partFinder: String = if (isTelugu) "పార్ట్ ఫైండర్" else "Part Finder",
    val analytics: String = if (isTelugu) "అనలిటిక్స్" else "Analytics",
    val invoices: String = if (isTelugu) "ఇన్‌వాయిస్" else "Invoices",
    val payments: String = if (isTelugu) "పేమెంట్లు" else "Payments",
    val warranties: String = if (isTelugu) "వారంటీలు" else "Warranties",
    val expenses: String = if (isTelugu) "ఖర్చులు" else "Expenses",
    val stockHistory: String = if (isTelugu) "స్టాక్ హిస్టరీ" else "Stock History",
    val backup: String = if (isTelugu) "బ్యాకప్" else "Backup",
    val profileHub: String = if (isTelugu) "టెక్నీషియన్ హబ్" else "Tech Hub",
    val allJobs: String = if (isTelugu) "అన్ని జాబ్స్" else "All Jobs",
    val lowStockAlerts: String = if (isTelugu) "లో స్టాక్ అలర్ట్స్" else "Low Stock Alerts",
    val upcomingReminders: String = if (isTelugu) "రాబోయే రిమైండర్లు" else "Upcoming Reminders",
    val recentJobs: String = if (isTelugu) "ఇటీవలి జాబ్స్" else "Recent Jobs",
    val revenueTrend: String = if (isTelugu) "ఆదాయ ధోరణి" else "Revenue Trend",
    val save: String = if (isTelugu) "సేవ్ చేయండి" else "Save",
    val cancel: String = if (isTelugu) "రద్దు చేయండి" else "Cancel",
    val delete: String = if (isTelugu) "తొలగించు" else "Delete",
    val edit: String = if (isTelugu) "సవరించు" else "Edit",
    val call: String = if (isTelugu) "కాల్" else "Call",
    val whatsapp: String = if (isTelugu) "వాట్సాప్" else "WhatsApp",
    val maps: String = if (isTelugu) "మ్యాప్స్" else "Maps",
    val signInGoogle: String = if (isTelugu) "Google తో చేరండి / సైన్ ఇన్" else "Join / Sign in with Google",
    val signOut: String = if (isTelugu) "లాగౌట్" else "Sign Out"
)

val LocalAppCopy = staticCompositionLocalOf { AppCopy(isTelugu = false) }
