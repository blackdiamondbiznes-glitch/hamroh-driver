package uz.hamroh.app.domain

import uz.hamroh.app.model.AdminPage

enum class AdminRole(val backendKey: String, val label: String) {
  NONE("", "Foydalanuvchi"),
  SUPER_ADMIN("super_admin", "Bosh administrator"),
  MODERATOR("moderator", "Moderator"),
  FINANCE("finance", "Moliya");

  val isAdmin: Boolean
    get() = this != NONE

  val isSuperAdmin: Boolean
    get() = this == SUPER_ADMIN

  val isFinanceOnly: Boolean
    get() = this == FINANCE

  companion object {
    fun fromRaw(raw: String?): AdminRole =
      when (raw?.trim()?.lowercase()) {
        "super_admin" -> SUPER_ADMIN
        "moderator" -> MODERATOR
        "finance" -> FINANCE
        else -> NONE
      }
  }
}

object AdminLogic {
  fun visibleAdminPages(role: AdminRole, isDebug: Boolean): List<AdminPage> =
    when (role) {
      AdminRole.NONE -> emptyList()
      AdminRole.FINANCE -> listOf(AdminPage.PANEL, AdminPage.FINANCE)
      AdminRole.MODERATOR ->
        AdminPage.entries.filter { page ->
          page != AdminPage.LAB &&
            page != AdminPage.SETTINGS &&
            page != AdminPage.FINANCE
        }
      AdminRole.SUPER_ADMIN ->
        AdminPage.entries.filter { page ->
          isDebug || page != AdminPage.LAB
        }
    }

  fun coerceAllowedPage(requested: AdminPage, role: AdminRole, isDebug: Boolean): AdminPage {
    val allowed = visibleAdminPages(role, isDebug)
    return if (requested in allowed) requested else (allowed.firstOrNull() ?: AdminPage.PANEL)
  }
}
