package com.example.ui

import com.example.domain.AttendanceStatus
import com.example.domain.BunkAdvice

data class AppStrings(
    val languageCode: String,
    val tabOverview: String,
    val tabDailyLog: String,
    val tabTools: String,
    val statusSafe: String,
    val statusCondonation: String,
    val statusCritical: String,
    val statusNoClasses: String,
    val overallAttendance: String,
    val targetLabel: String,
    val attended: String,
    val conducted: String,
    val whatIf: String,
    val printPdf: String,
    val downloadSummaryPng: String,
    val subjectsHeader: String,
    val addSubject: String,
    val present: String,
    val absent: String,
    val odMl: String,
    val cancelled: String,
    val undo: String,
    val markAllPresent: String,
    val todaysClasses: String,
    val holidayTodayTitle: String,
    val holidayTodaySubtitle: String,
    val showClassesAnyway: String,
    val hideHolidayClasses: String,
    val weeklyTimetable: String,
    val heatmapTitle: String,
    val heatmapSubtitle: String,
    val noClassesHoliday: String,
    val recentLogTitle: String,
    val attendanceTrendTitle: String,
    val attendanceTrendSubtitle: String,
    val trendWeekly: String,
    val trendMonthly: String,
    val actionHistoryTitle: String,
    val actionHistorySubtitle: String,
    val revert: String,
    val reverted: String,
    val noRecentActions: String,
    val holidaysTitle: String,
    val holidaysSubtitle: String,
    val pickDate: String,
    val holidayLabelPlaceholder: String,
    val addHoliday: String,
    val noHolidaysAdded: String,
    val shortcutsTitle: String,
    val shortcutsSubtitle: String,
    val collegeRulesTitle: String,
    val condonationThreshold: String,
    val odMlPolicyTitle: String,
    val countAsPresent: String,
    val excludeFromTotal: String,
    val smartBunkPlannerTitle: String,
    val semesterCutoffTitle: String,
    val dailyReminderTitle: String,
    val darkMode: String,
    val reportsAndBackupTitle: String,
    val exportJson: String,
    val importJson: String,
    val resetAllData: String,
) {
    fun statusLabel(status: AttendanceStatus): String = when (status) {
        AttendanceStatus.SAFE -> statusSafe
        AttendanceStatus.WARNING -> statusCondonation
        AttendanceStatus.CRITICAL -> statusCritical
        AttendanceStatus.NO_DATA -> statusNoClasses
    }

    fun adviceMessage(advice: BunkAdvice): String = if (languageCode == "ta") {
        when (advice) {
            is BunkAdvice.SafeToBunk -> {
                if (advice.count == 0) {
                    "இலக்கில் இருக்கிறீர்கள் — அடுத்த வகுப்பைத் தவறவிடாதீர்கள்"
                } else {
                    "நீங்கள் பாதுகாப்பாக ${advice.count} வகுப்புகளைத் தவிர்க்கலாம்"
                }
            }
            is BunkAdvice.NeedToAttend -> {
                "${advice.targetPercent}% அடைய தொடர்ந்து அடுத்த ${advice.count} வகுப்புகளில் கலந்துகொள்ளவும்"
            }
            is BunkAdvice.ImpossibleTarget -> {
                "ஒரு வகுப்பு தவறிய பிறகு 100% இலக்கை அடைய முடியாது"
            }
            BunkAdvice.NoClassesYet -> {
                "இன்னும் வகுப்புகள் பதிவு செய்யப்படவில்லை"
            }
        }
    } else {
        when (advice) {
            is BunkAdvice.SafeToBunk -> {
                if (advice.count == 0) {
                    "On track — don't miss the next class to stay above target"
                } else {
                    val noun = if (advice.count == 1) "class" else "classes"
                    "You can safely bunk ${advice.count} $noun"
                }
            }
            is BunkAdvice.NeedToAttend -> {
                val noun = if (advice.count == 1) "class" else "classes"
                "Attend next ${advice.count} $noun continuously to reach ${advice.targetPercent}%"
            }
            is BunkAdvice.ImpossibleTarget -> {
                "100% target cannot be reached once a class is missed"
            }
            BunkAdvice.NoClassesYet -> {
                "No classes conducted yet — log your first class"
            }
        }
    }
}

fun stringsFor(languageCode: String): AppStrings = if (languageCode == "ta") TamilStrings else EnglishStrings

val EnglishStrings = AppStrings(
    languageCode = "en",
    tabOverview = "Overview",
    tabDailyLog = "Daily Log",
    tabTools = "Tools",
    statusSafe = "Safe",
    statusCondonation = "Condonation",
    statusCritical = "Critical",
    statusNoClasses = "No Classes",
    overallAttendance = "Overall Attendance",
    targetLabel = "Target",
    attended = "Attended",
    conducted = "Conducted",
    whatIf = "What-If",
    printPdf = "Print / PDF",
    downloadSummaryPng = "Download Summary Card (PNG)",
    subjectsHeader = "Subjects",
    addSubject = "Add Subject",
    present = "Present",
    absent = "Absent",
    odMl = "OD/ML",
    cancelled = "Cancelled",
    undo = "Undo",
    markAllPresent = "Mark All Present",
    todaysClasses = "Today's Classes",
    holidayTodayTitle = "College Holiday Today",
    holidayTodaySubtitle = "Scheduled classes are skipped automatically for today.",
    showClassesAnyway = "Show Classes Anyway",
    hideHolidayClasses = "Skip for Holiday",
    weeklyTimetable = "Weekly Timetable (Mon–Fri)",
    heatmapTitle = "28-Day Attendance Heatmap",
    heatmapSubtitle = "Tap any day to inspect attendance status",
    noClassesHoliday = "No classes / Holiday",
    recentLogTitle = "Recent Activity Log",
    attendanceTrendTitle = "Attendance Trend",
    attendanceTrendSubtitle = "Overall percentage movement over recent days",
    trendWeekly = "7 Days",
    trendMonthly = "30 Days",
    actionHistoryTitle = "Recent Activity Timeline",
    actionHistorySubtitle = "Last 10 attendance marks with one-tap revert",
    revert = "Revert",
    reverted = "Reverted",
    noRecentActions = "No recent attendance marks to revert yet.",
    holidaysTitle = "Holidays",
    holidaysSubtitle = "Skip college leaves & festivals in Today's Classes, Planner & Heatmap",
    pickDate = "Select Date",
    holidayLabelPlaceholder = "e.g., Pongal Leave",
    addHoliday = "Add Holiday",
    noHolidaysAdded = "No custom holidays added yet.",
    shortcutsTitle = "Keyboard Shortcuts",
    shortcutsSubtitle = "Quick keys when hovering or focusing any subject card",
    collegeRulesTitle = "College Rules & Thresholds",
    condonationThreshold = "Condonation Threshold",
    odMlPolicyTitle = "Medical Leave / OD Policy",
    countAsPresent = "Count as Present",
    excludeFromTotal = "Exclude from Total",
    smartBunkPlannerTitle = "Smart Bunk Planner",
    semesterCutoffTitle = "Semester Cutoff Alert",
    dailyReminderTitle = "Daily Reminder",
    darkMode = "Dark Mode",
    reportsAndBackupTitle = "Reports, Share Card & Backup",
    exportJson = "Export Data (JSON)",
    importJson = "Import Data (JSON)",
    resetAllData = "Reset All Data",
)

val TamilStrings = AppStrings(
    languageCode = "ta",
    tabOverview = "முகப்பு",
    tabDailyLog = "தினசரி",
    tabTools = "கருவிகள்",
    statusSafe = "பாதுகாப்பு",
    statusCondonation = "சலுகை மண்டலம்",
    statusCritical = "அபாயம்",
    statusNoClasses = "வகுப்பு இல்லை",
    overallAttendance = "மொத்த வருகைப் பதிவு",
    targetLabel = "இலக்கு",
    attended = "கலந்துகொண்டவை",
    conducted = "நடத்தப்பட்டவை",
    whatIf = "கணிப்பான்",
    printPdf = "அச்சு / PDF",
    downloadSummaryPng = "சுருக்க அட்டை பதிவிறக்கு (PNG)",
    subjectsHeader = "பாடங்கள்",
    addSubject = "பாடம் சேர்",
    present = "வருகை",
    absent = "விடுப்பு",
    odMl = "OD/ML",
    cancelled = "ரத்து",
    undo = "செயல்தவிர்",
    markAllPresent = "அனைத்தும் வருகை",
    todaysClasses = "இன்றைய வகுப்புகள்",
    holidayTodayTitle = "இன்று கல்லூரி விடுமுறை",
    holidayTodaySubtitle = "இன்றைய அட்டவணை வகுப்புகள் தானாகத் தவிர்க்கப்பட்டன.",
    showClassesAnyway = "வகுப்புகளைக் காட்டு",
    hideHolidayClasses = "விடுமுறையாகத் தவிர்",
    weeklyTimetable = "வார அட்டவணை (திங்கள்–வெள்ளி)",
    heatmapTitle = "28-நாள் வருகை வரைபடம்",
    heatmapSubtitle = "தினசரி நிலையை அறிய ஒரு நாளைத் தட்டவும்",
    noClassesHoliday = "வகுப்புகள் இல்லை / விடுமுறை",
    recentLogTitle = "சமீபத்திய பதிவுகள்",
    attendanceTrendTitle = "வருகைப் போக்கு வரைபடம்",
    attendanceTrendSubtitle = "சமீபத்திய நாட்களின் மொத்த வருகை மாற்றம்",
    trendWeekly = "7 நாட்கள்",
    trendMonthly = "30 நாட்கள்",
    actionHistoryTitle = "சமீபத்திய செயல் வரிசை",
    actionHistorySubtitle = "கடைசி 10 பதிவுகள் — ஒரு தட்டில் மாற்றவும்",
    revert = "மீட்டமை",
    reverted = "மீட்டமைக்கப்பட்டது",
    noRecentActions = "மீட்டமைக்க சமீபத்திய பதிவுகள் இல்லை.",
    holidaysTitle = "விடுமுறை நாட்கள்",
    holidaysSubtitle = "இன்றைய வகுப்புகள், திட்டமிடல் & வரைபடத்தில் விடுமுறைகளைத் தவிர்க்கவும்",
    pickDate = "தேதியைத் தேர்ந்தெடு",
    holidayLabelPlaceholder = "எ.கா., பொங்கல் விடுமுறை",
    addHoliday = "விடுமுறை சேர்",
    noHolidaysAdded = "விடுமுறை நாட்கள் எதுவும் சேர்க்கப்படவில்லை.",
    shortcutsTitle = "விசைப்பலகை குறுக்குவழிகள்",
    shortcutsSubtitle = "பாட அட்டையின் மீது சுட்டியை வைக்கும்போது அல்லது தேர்ந்தெடுக்கும்போது",
    collegeRulesTitle = "கல்லூரி விதிகள் & வரம்புகள்",
    condonationThreshold = "சலுகை வரம்பு (Condonation)",
    odMlPolicyTitle = "மருத்துவ / OD விடுப்பு கொள்கை",
    countAsPresent = "வருகை எனக் கணக்கிடு",
    excludeFromTotal = "மொத்தத்திலிருந்து விலக்கு",
    smartBunkPlannerTitle = "திறன்மிகு விடுப்புத் திட்டம்",
    semesterCutoffTitle = "பருவ இறுதி எச்சரிக்கை",
    dailyReminderTitle = "தினசரி நினைவூட்டல்",
    darkMode = "இருண்ட பயன்முறை",
    reportsAndBackupTitle = "அறிக்கை & காப்புப் பிரதி",
    exportJson = "தரவு ஏற்றுமதி (JSON)",
    importJson = "தரவு இறக்குமதி (JSON)",
    resetAllData = "அனைத்தையும் அழி",
)
