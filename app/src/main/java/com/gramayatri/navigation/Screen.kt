package com.gramayatri.navigation

/**
 * All navigation routes in Grama-Yatri.
 * Sealed class ensures compile-time route safety.
 */
sealed class Screen(val route: String) {

    // ─── Auth Flow ─────────────────────────────────────────────────────────
    data object Splash : Screen("splash")
    data object Welcome : Screen("welcome")
    data object Login : Screen("login")
    data object EmailLogin : Screen("email_login")
    data object EmailSignUp : Screen("email_signup")
    data object OtpVerify : Screen("otp_verify/{phoneNumber}") {
        fun createRoute(phoneNumber: String) = "otp_verify/$phoneNumber"
    }
    data object ForgotPassword : Screen("forgot_password")
    data object ResetPassword : Screen("reset_password/{email}") {
        fun createRoute(email: String) = "reset_password/$email"
    }
    data object SetAlias : Screen("set_alias")

    // ─── Main App Flow ─────────────────────────────────────────────────────
    data object Home : Screen("home")
    data object RouteList : Screen("route_list")
    data object UserAddRoute : Screen("user_add_route")
    data object UserStopManager : Screen("user_stop_manager/{routeId}") {
        fun createRoute(routeId: String) = "user_stop_manager/$routeId"
    }
    data object RouteTimeline : Screen("route_timeline/{routeId}") {
        fun createRoute(routeId: String) = "route_timeline/$routeId"
    }
    data object PingBus : Screen("ping_bus/{routeId}") {
        fun createRoute(routeId: String) = "ping_bus/$routeId"
    }
    data object ReportAlert : Screen("report_alert/{routeId}") {
        fun createRoute(routeId: String) = "report_alert/$routeId"
    }
    data object PingHistory : Screen("ping_history")

    // ─── Settings ──────────────────────────────────────────────────────────
    data object Settings : Screen("settings")
    data object HelpFaq : Screen("help_faq")

    // ─── Admin ─────────────────────────────────────────────────────────────
    data object AdminDashboard : Screen("admin_dashboard")
    data object AdminCreateRoute : Screen("admin_create_route")
    data object AdminStopManager : Screen("admin_stop_manager/{routeId}") {
        fun createRoute(routeId: String) = "admin_stop_manager/$routeId"
    }
}
