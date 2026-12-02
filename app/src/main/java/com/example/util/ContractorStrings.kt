package com.example.util

/**
 * Centralized Bengali & English UI strings for the Contractor module (ঠিকাদার ইন্টারফেস).
 * Strict rule: All texts in WorkerDetailsScreen and related flows reference ContractorStrings.
 */
object ContractorStrings {
    // Screen Titles & Navigation
    const val WORKER_DETAILS_TITLE = "শ্রমিকের বিস্তারিত"
    const val WORKER_EDIT_TITLE = "শ্রমিকের তথ্য সম্পাদনা"
    const val BACK = "ফিরে যান"
    const val RETRY = "আবার চেষ্টা করুন"
    const val REFRESH = "রিফ্রেশ করুন"
    const val YES = "হ্যাঁ"
    const val NO = "না"
    const val CANCEL = "বাতিল"
    const val SAVE = "সংরক্ষণ করুন"

    // Overflow Menu & Actions
    const val ACTION_EDIT = "সম্পাদনা"
    const val ACTION_DEACTIVATE = "নিষ্ক্রিয় করুন"
    const val ACTION_ACTIVATE = "সক্রিয় করুন"
    const val ACTION_RESET_PASSWORD = "পাসওয়ার্ড রিসেট"
    const val ACTION_EDIT_MOBILE = "মোবাইল সম্পাদনা"
    const val ACTION_CALL = "কল করুন"
    const val ACTION_SMS = "মেসেজ"
    const val ACTION_PROMOTE_SUPERVISOR = "সুপারভাইজারে পদোন্নতি"
    const val PROMOTE_DIALOG_TITLE = "সুপারভাইজার পদে পদোন্নতি"
    const val PROMOTE_DIALOG_SUBTITLE = "মূল ৬ অক্ষরের কোড অপরিবর্তিত থাকবে, শুধু শুরুর ধরন WRK থেকে SUP হবে।"
    const val PROMOTE_CONFIRM_BUTTON = "পদোন্নতি নিশ্চিত করুন"

    // Status & Login Chips
    const val STATUS_ACTIVE = "সক্রিয়"
    const val STATUS_INACTIVE = "নিষ্ক্রিয়"
    const val LOGIN_DONE = "লগইন হয়েছে"
    const val LOGIN_NOT_YET = "প্রথম লগইন বাকি"
    const val MOBILE_EDIT_LOCKED_MSG = "প্রথম লগইনের পর মোবাইল নম্বর পরিবর্তন করা যাবে না।"
    const val MOBILE_EDIT_ALLOWED_MSG = "প্রথম লগইনের আগে মোবাইল নম্বর পরিবর্তনযোগ্য।"

    // Section 2: Wage Info
    const val SECTION_WAGE_INFO = "মজুরির তথ্য"
    const val DAILY_WAGE_LABEL = "দৈনিক মজুরি"
    const val OVERTIME_RATE_LABEL = "ওভারটাইম হার (প্রতি ঘণ্টা)"
    const val HALF_DAY_WAGE_LABEL = "অর্ধদিবসের মজুরি (দৈনিকের অর্ধেক)"
    const val READ_ONLY_FROM_DESIGNATION = "ব্যক্তিগত বা পদ ভিত্তিক মজুরি • সম্পাদনাযোগ্য"

    // Section 3: Statistics & Time Period Segments
    const val SECTION_STATISTICS = "পরিসংখ্যান"
    const val PERIOD_THIS_MONTH = "এই মাস"
    const val PERIOD_THIS_WEEK = "এই সপ্তাহ"
    const val PERIOD_ALL_TIME = "সব সময়"
    const val STAT_PRESENT_DAYS = "উপস্থিত দিন"
    const val STAT_ABSENT_DAYS = "অনুপস্থিত দিন"
    const val STAT_HALF_DAYS = "অর্ধদিবস"
    const val STAT_OVERTIME_HOURS = "ওভারটাইম ঘণ্টা"
    const val STAT_ALL_TIME_DUE = "বকেয়া মজুরি (সব সময়ের জন্য, পরিশোধ বাদে)"

    // Section 4: Attendance History
    const val SECTION_ATTENDANCE_HISTORY = "হাজিরার ইতিহাস"
    const val FILTER_ALL_PROJECTS = "সব প্রজেক্ট"
    const val FILTER_ALL_STATUS = "সব স্ট্যাটাস"
    const val ATT_PRESENT = "উপস্থিত"
    const val ATT_ABSENT = "অনুপস্থিত"
    const val ATT_HALF_DAY = "অর্ধদিবস"
    const val ATT_OVERTIME = "ওভারটাইম"
    const val GPS_ACCURATE = "সঠিক"
    const val GPS_OUTSIDE_SITE = "সাইটের বাইরে"
    const val GPS_NOT_FOUND = "পাওয়া যায়নি"
    const val APPROVAL_APPROVED = "অনুমোদিত"
    const val APPROVAL_PENDING = "অপেক্ষমাণ"
    const val APPROVAL_REJECTED = "প্রত্যাখ্যাত"
    const val EMPTY_ATTENDANCE = "এখনো কোনো হাজিরা নেই।"
    const val LOAD_MORE = "আরও দেখুন"

    // Section 5: Wage & Payment Summary
    const val SECTION_PAYMENT_SUMMARY = "মজুরি ও পেমেন্ট সারাংশ (সর্বমোট)"
    const val TOTAL_EARNED_WAGE = "মোট অর্জিত মজুরি"
    const val TOTAL_PAID_WAGE = "মোট পরিশোধিত"
    const val REMAINING_DUE = "বাকি"
    const val MAKE_PAYMENT_BTN = "পেমেন্ট করুন"
    const val PAYMENT_HISTORY_TITLE = "পেমেন্ট ইতিহাস (সর্বশেষ ৫টি)"
    const val EMPTY_PAYMENTS = "এখনো কোনো পেমেন্ট করা হয়নি।"
    const val ALLOCATION_LABEL = "বরাদ্দ"

    // Dialog Messages (Exact Specification)
    const val DEACTIVATE_DIALOG_TITLE = "শ্রমিক নিষ্ক্রিয় নিশ্চিতকরণ"
    const val DEACTIVATE_DIALOG_MESSAGE =
        "এই ব্যক্তি লগইন করতে পারবেন না এবং নতুন এন্ট্রিতে দেখাবেন না। পুরোনো হিসাব থাকবে।"

    const val ACTIVATE_DIALOG_TITLE = "শ্রমিক সক্রিয় নিশ্চিতকরণ"
    const val ACTIVATE_DIALOG_MESSAGE =
        "এই ব্যক্তি পুনরায় লগইন করতে পারবেন এবং নতুন হাজিরা এন্ট্রিতে দেখাবেন। পুরোনো হিসাব অপরিবর্তিত থাকবে।"

    const val PASSWORD_RESET_DIALOG_TITLE = "পাসওয়ার্ড রিসেট নিশ্চিতকরণ"
    const val PASSWORD_RESET_DIALOG_MESSAGE =
        "পাসওয়ার্ড মোবাইলের শেষ ৬ সংখ্যায় ফিরবে এবং পরের লগইনে পরিবর্তন বাধ্যতামূলক হবে।"
    const val PASSWORD_RESET_SUCCESS = "পাসওয়ার্ড রিসেট হয়েছে।"

    // Loading, Error & Not Found States
    const val ERROR_LOADING_WORKER = "শ্রমিকের তথ্য লোড করতে সমস্যা হয়েছে।"
    const val WORKER_NOT_FOUND = "শ্রমিক পাওয়া যায়নি।"

    // Professional Worker Registration Form (শ্রমিক নিবন্ধন ফর্ম)
    const val FORM_SECTION_PERSONAL = "১. ব্যক্তিগত ও পরিচয় তথ্য"
    const val FORM_SECTION_CONTACT = "২. যোগাযোগ ও জরুরি তথ্য"
    const val FORM_SECTION_PROFESSIONAL = "৩. পেশাগত পদ, দক্ষতা ও মজুরি"
    const val FORM_SECTION_PAYMENT = "৪. পেমেন্ট মাধ্যম ও নিরাপত্তা"
    const val LABEL_FULL_NAME = "পূর্ণ নাম *"
    const val LABEL_FATHER_NAME = "পিতার / অভিভাবকের নাম"
    const val LABEL_NID_NUMBER = "জাতীয় পরিচয়পত্র (NID) / জন্ম নিবন্ধন নম্বর"
    const val LABEL_BLOOD_GROUP = "রক্তের গ্রুপ"
    const val LABEL_MOBILE = "মোবাইল নম্বর (১১ সংখ্যা) *"
    const val LABEL_EMERGENCY_NAME = "জরুরি যোগাযোগের ব্যক্তি ও সম্পর্ক"
    const val LABEL_EMERGENCY_PHONE = "জরুরি যোগাযোগের মোবাইল নম্বর"
    const val LABEL_PRESENT_ADDRESS = "বর্তমান ঠিকানা"
    const val LABEL_PERMANENT_ADDRESS = "স্থায়ী ঠিকানা / নিজ জেলা"
    const val LABEL_SKILL_LEVEL = "দক্ষতার স্তর"
    const val LABEL_EXPERIENCE_YEARS = "কাজের অভিজ্ঞতা (বছর)"
    const val LABEL_JOINING_DATE = "যোগদানের তারিখ (YYYY-MM-DD)"
    const val LABEL_PAYMENT_PREF = "পছন্দের পেমেন্ট মাধ্যম"
    const val LABEL_PAYMENT_ACCOUNT = "বিকাশ / নগদ / ব্যাংক অ্যাকাউন্ট নম্বর"
    const val LABEL_SPECIAL_NOTES = "অতিরিক্ত নোট / দক্ষতার বিবরণ"
    const val USE_PRIMARY_MOBILE = "নিজের মোবাইল নম্বর ব্যবহার করুন"
}

