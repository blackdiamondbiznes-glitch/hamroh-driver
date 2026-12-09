package uz.hamroh.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import uz.hamroh.app.domain.AdminRole
import uz.hamroh.app.model.AcceptanceKind
import uz.hamroh.app.model.AcceptanceMethod
import uz.hamroh.app.model.AppLanguage
import uz.hamroh.app.model.LegalAcceptanceRecord
import uz.hamroh.app.model.LegalAuditEntry
import uz.hamroh.app.model.LegalDocStatus
import uz.hamroh.app.model.LegalDocType
import uz.hamroh.app.model.LegalDocumentVersion
import uz.hamroh.app.model.LegalSection
import uz.hamroh.app.model.LegalValidationResult
import uz.hamroh.app.model.computeLegalSha256

class HamrohLegalRepository(
  private val clockEpochMs: () -> Long = { System.currentTimeMillis() },
) {
  private val isoFormatter =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }

  private fun formatUtcIso(epochMs: Long): String =
    synchronized(isoFormatter) { isoFormatter.format(Date(epochMs)) }

  fun initialDocuments(): List<LegalDocumentVersion> =
    listOf(
      HamrohLegalContent.initialTermsDraft,
      HamrohLegalContent.initialPrivacyNoticeDraft,
    )

  fun initialAuditLogs(): List<LegalAuditEntry> =
    listOf(
      LegalAuditEntry(
        id = "laud_1",
        actorRole = "Tizim (Loyiha egasi matni)",
        action = "Loyiha yuklandi (nashr etilmagan)",
        documentId = HamrohLegalContent.initialTermsDraft.id,
        version = HamrohLegalContent.initialTermsDraft.version,
        atIso = "2026-12-08T00:00:00Z",
        detail =
          "28 bo‘limli Foydalanish qoidalari loyihasi saqlandi. Rekvizitlar to‘ldirilmaganligi sababli DRAFT holatida qoladi.",
      )
    )

  fun activeDocument(documents: List<LegalDocumentVersion>, type: LegalDocType): LegalDocumentVersion? =
    documents.firstOrNull { it.type == type && it.status == LegalDocStatus.ACTIVE }

  fun applicableDocument(documents: List<LegalDocumentVersion>, type: LegalDocType): LegalDocumentVersion? =
    activeDocument(documents, type)
      ?: documents.lastOrNull { it.type == type && it.status != LegalDocStatus.ARCHIVED }

  fun requiresReacceptanceForUser(
    userId: String,
    documents: List<LegalDocumentVersion>,
    acceptances: List<LegalAcceptanceRecord>,
  ): LegalDocumentVersion? {
    val activeTerms = activeDocument(documents, LegalDocType.TERMS_OF_SERVICE) ?: return null
    if (!activeTerms.requiresReacceptance) return null
    val hasMatchingRecord =
      acceptances.any {
        it.userId == userId &&
          it.documentType == LegalDocType.TERMS_OF_SERVICE &&
          it.acceptanceKind == AcceptanceKind.CONTRACTUAL_TERMS &&
          it.granted &&
          it.documentVersion == activeTerms.version &&
          it.contentHash == activeTerms.contentHash
      }
    return if (hasMatchingRecord) null else activeTerms
  }

  fun validateAndRecordRegistration(
    userId: String,
    termsAccepted: Boolean,
    optionalConsentGranted: Boolean,
    documents: List<LegalDocumentVersion>,
    existingAcceptances: List<LegalAcceptanceRecord>,
  ): Pair<LegalValidationResult, List<LegalAcceptanceRecord>> {
    if (!termsAccepted) {
      return LegalValidationResult(
        ok = false,
        errorMessage = "Ro‘yxatdan o‘tish uchun Foydalanish qoidalari bilan tanishib, rozilik belgisini qo‘yishingiz shart.",
      ) to existingAcceptances
    }
    val termsDoc =
      applicableDocument(documents, LegalDocType.TERMS_OF_SERVICE)
        ?: return LegalValidationResult(
          ok = false,
          errorMessage = "Foydalanish qoidalari hujjati topilmadi.",
        ) to existingAcceptances

    val now = clockEpochMs()
    val nowIso = formatUtcIso(now)
    var nextIdx = existingAcceptances.size + 1
    val additions = mutableListOf<LegalAcceptanceRecord>()

    additions +=
      LegalAcceptanceRecord(
        id = "acc_${nextIdx++}",
        userId = userId,
        documentId = termsDoc.id,
        documentType = termsDoc.type,
        documentVersion = termsDoc.version,
        contentHash = termsDoc.contentHash,
        acceptanceKind = AcceptanceKind.CONTRACTUAL_TERMS,
        acceptedAtIso = nowIso,
        acceptedAtEpochMs = now,
        method = AcceptanceMethod.REGISTRATION_CHECKBOX,
        granted = true,
      )

    if (optionalConsentGranted) {
      val privacyDoc = applicableDocument(documents, LegalDocType.PRIVACY_POLICY)
      additions +=
        LegalAcceptanceRecord(
          id = "acc_${nextIdx++}",
          userId = userId,
          documentId = privacyDoc?.id ?: termsDoc.id,
          documentType = privacyDoc?.type ?: LegalDocType.PRIVACY_POLICY,
          documentVersion = privacyDoc?.version ?: termsDoc.version,
          contentHash = privacyDoc?.contentHash ?: termsDoc.contentHash,
          acceptanceKind = AcceptanceKind.OPTIONAL_CONSENT,
          acceptedAtIso = nowIso,
          acceptedAtEpochMs = now,
          method = AcceptanceMethod.REGISTRATION_CHECKBOX,
          granted = true,
        )
    }

    return LegalValidationResult(ok = true) to (existingAcceptances + additions)
  }

  fun recordReacceptance(
    userId: String,
    document: LegalDocumentVersion,
    existingAcceptances: List<LegalAcceptanceRecord>,
  ): List<LegalAcceptanceRecord> {
    val now = clockEpochMs()
    val record =
      LegalAcceptanceRecord(
        id = "acc_${existingAcceptances.size + 1}",
        userId = userId,
        documentId = document.id,
        documentType = document.type,
        documentVersion = document.version,
        contentHash = document.contentHash,
        acceptanceKind = AcceptanceKind.CONTRACTUAL_TERMS,
        acceptedAtIso = formatUtcIso(now),
        acceptedAtEpochMs = now,
        method = AcceptanceMethod.REACCEPTANCE_PROMPT,
        granted = true,
      )
    return existingAcceptances + record
  }

  fun recordOptionalConsentToggle(
    userId: String,
    granted: Boolean,
    documents: List<LegalDocumentVersion>,
    existingAcceptances: List<LegalAcceptanceRecord>,
  ): List<LegalAcceptanceRecord> {
    val doc =
      applicableDocument(documents, LegalDocType.PRIVACY_POLICY)
        ?: applicableDocument(documents, LegalDocType.TERMS_OF_SERVICE)
        ?: return existingAcceptances
    val now = clockEpochMs()
    val record =
      LegalAcceptanceRecord(
        id = "acc_${existingAcceptances.size + 1}",
        userId = userId,
        documentId = doc.id,
        documentType = doc.type,
        documentVersion = doc.version,
        contentHash = doc.contentHash,
        acceptanceKind = AcceptanceKind.OPTIONAL_CONSENT,
        acceptedAtIso = formatUtcIso(now),
        acceptedAtEpochMs = now,
        method = AcceptanceMethod.SETTINGS_CONSENT_SWITCH,
        granted = granted,
      )
    return existingAcceptances + record
  }

  fun acceptancesForUser(
    userId: String,
    acceptances: List<LegalAcceptanceRecord>,
  ): List<LegalAcceptanceRecord> =
    acceptances.filter { it.userId == userId }.sortedByDescending { it.acceptedAtEpochMs }

  fun currentOptionalConsentGranted(
    userId: String,
    acceptances: List<LegalAcceptanceRecord>,
  ): Boolean =
    acceptances
      .lastOrNull {
        it.userId == userId && it.acceptanceKind == AcceptanceKind.OPTIONAL_CONSENT
      }
      ?.granted == true

  fun createDraftVersion(
    actorRole: AdminRole,
    type: LegalDocType,
    newVersion: String,
    operatorName: String,
    effectiveDateLabel: String,
    requiresReacceptance: Boolean,
    documents: List<LegalDocumentVersion>,
    auditLogs: List<LegalAuditEntry>,
    taxId: String = "",
    legalAddress: String = "",
    email: String = "",
    supportChannel: String = "",
    domain: String = "",
  ): Triple<LegalValidationResult, List<LegalDocumentVersion>, List<LegalAuditEntry>> {
    if (actorRole != AdminRole.SUPER_ADMIN) {
      return Triple(
        LegalValidationResult(false, "Faqat Bosh administrator yangi huquqiy hujjat loyihasini yarata oladi."),
        documents,
        auditLogs,
      )
    }
    val trimmedVer = newVersion.trim()
    if (trimmedVer.isEmpty()) {
      return Triple(
        LegalValidationResult(false, "Versiya raqamini kiriting (masalan: 1.1)."),
        documents,
        auditLogs,
      )
    }
    if (documents.any { it.type == type && it.version.equals(trimmedVer, ignoreCase = true) }) {
      return Triple(
        LegalValidationResult(false, "Ushbu versiya raqami allaqachon mavjud. Tarixiy versiyalar o‘zgartirilmaydi."),
        documents,
        auditLogs,
      )
    }

    val base = applicableDocument(documents, type) ?: HamrohLegalContent.initialTermsDraft
    val cleanOperator = operatorName.trim().ifEmpty { "[Korxonaning to‘liq yuridik nomi]" }
    val cleanEffective = effectiveDateLabel.trim().ifEmpty { "Tasdiqlanganidan keyin belgilanadi" }
    val cleanTaxId = taxId.trim().ifEmpty { "[STIR]" }
    val cleanAddress = legalAddress.trim().ifEmpty { "[Manzil]" }
    val cleanEmail = email.trim().ifEmpty { "[Rasmiy elektron pochta]" }
    val cleanSupport = supportChannel.trim().ifEmpty { "[Telefon yoki rasmiy aloqa kanali]" }
    val cleanDomain = domain.trim().ifEmpty { "[Domen]" }

    val updatedSections =
      if (type == LegalDocType.TERMS_OF_SERVICE) {
        base.sections.map { sec ->
          if (sec.number == "28") {
            LegalSection(
              number = "28",
              title = sec.title,
              bodyBlocks =
                sec.bodyBlocks.map { block ->
                  when {
                    block.startsWith("Operator:") -> "Operator: $cleanOperator"
                    block.startsWith("STIR:") -> "STIR: $cleanTaxId"
                    block.startsWith("Yuridik manzil:") -> "Yuridik manzil: $cleanAddress"
                    block.startsWith("Elektron pochta:") -> "Elektron pochta: $cleanEmail"
                    block.startsWith("Yordam xizmati:") -> "Yordam xizmati: $cleanSupport"
                    block.startsWith("Rasmiy veb-sayt:") -> "Rasmiy veb-sayt: $cleanDomain"
                    else -> block
                  }
                },
            )
          } else {
            sec
          }
        }
      } else {
        base.sections
      }

    val fullText =
      "${base.title}\nVersiya: $trimmedVer\nKuchga kirish sanasi: $cleanEffective\nOperator: $cleanOperator\n\n" +
        HamrohLegalContent.renderSectionsText(updatedSections)
    val nowIso = formatUtcIso(clockEpochMs())
    val newId = "doc_${type.name.lowercase()}_${documents.size + 1}"
    val draft =
      LegalDocumentVersion(
        id = newId,
        type = type,
        version = trimmedVer,
        language = AppLanguage.UZ,
        title = base.title,
        subtitle = "Yangi loyiha versiyasi",
        effectiveDateLabel = cleanEffective,
        publishedAtLabel = "Nashr etilmagan",
        operatorLabel = cleanOperator,
        status = LegalDocStatus.DRAFT,
        isLegalReviewed = false,
        isOwnerProvided = base.isOwnerProvided,
        requiresReacceptance = requiresReacceptance,
        approvedByRole = null,
        sections = updatedSections,
        fullText = fullText,
        contentHash = computeLegalSha256(fullText),
        statusNotice = "Yangi loyiha versiyasi yaratildi. Faollashtirishdan oldin yuridik ko‘rik talab qilinadi.",
      )
    val log =
      LegalAuditEntry(
        id = "laud_${auditLogs.size + 1}",
        actorRole = actorRole.label,
        action = "Yangi loyiha yaratildi",
        documentId = draft.id,
        version = draft.version,
        atIso = nowIso,
        detail = "${type.titleUz} ($trimmedVer) loyihasi yaratildi.",
      )
    return Triple(LegalValidationResult(true), listOf(draft) + documents, listOf(log) + auditLogs)
  }

  fun markDocumentReviewed(
    actorRole: AdminRole,
    documentId: String,
    documents: List<LegalDocumentVersion>,
    auditLogs: List<LegalAuditEntry>,
  ): Triple<LegalValidationResult, List<LegalDocumentVersion>, List<LegalAuditEntry>> {
    if (actorRole != AdminRole.SUPER_ADMIN) {
      return Triple(
        LegalValidationResult(false, "Faqat Bosh administrator yuridik ko‘rikni tasdiqlay oladi."),
        documents,
        auditLogs,
      )
    }
    val target =
      documents.find { it.id == documentId }
        ?: return Triple(LegalValidationResult(false, "Hujjat topilmadi."), documents, auditLogs)
    if (target.status == LegalDocStatus.ARCHIVED) {
      return Triple(
        LegalValidationResult(false, "Arxivlangan tarixiy versiyani o‘zgartirib bo‘lmaydi."),
        documents,
        auditLogs,
      )
    }
    if (!target.isOwnerProvided) {
      return Triple(
        LegalValidationResult(false, "Loyiha egasi taqdim etgan rasmiy matn mavjud emas. Sun’iy hujjat tasdiqlanmaydi."),
        documents,
        auditLogs,
      )
    }
    if (HamrohLegalContent.containsUnresolvedPlaceholders(target.fullText)) {
      return Triple(
        LegalValidationResult(
          false,
          "Hujjatda to‘ldirilmagan yuridik maydonlar ([Korxonaning yuridik nomi], [STIR], [Manzil]...) bor. Loyiha ishlab chiqarish uchun faol qilinmaydi.",
        ),
        documents,
        auditLogs,
      )
    }
    val nowIso = formatUtcIso(clockEpochMs())
    val nextDocs =
      documents.map { doc ->
        if (doc.id == documentId) {
          doc.copy(
            status = LegalDocStatus.PENDING_REVIEW,
            isLegalReviewed = true,
            approvedByRole = actorRole.label,
            statusNotice = "Yuridik ko‘rikdan o‘tkazildi ($nowIso). Nashr etish uchun tayyor.",
          )
        } else {
          doc
        }
      }
    val log =
      LegalAuditEntry(
        id = "laud_${auditLogs.size + 1}",
        actorRole = actorRole.label,
        action = "Yuridik ko‘rik tasdiqlandi",
        documentId = target.id,
        version = target.version,
        atIso = nowIso,
        detail = "Hujjat tekshirildi va placeholderlar yo‘qligi tasdiqlandi.",
      )
    return Triple(LegalValidationResult(true), nextDocs, listOf(log) + auditLogs)
  }

  fun activateDocumentVersion(
    actorRole: AdminRole,
    documentId: String,
    documents: List<LegalDocumentVersion>,
    auditLogs: List<LegalAuditEntry>,
  ): Triple<LegalValidationResult, List<LegalDocumentVersion>, List<LegalAuditEntry>> {
    if (actorRole != AdminRole.SUPER_ADMIN) {
      return Triple(
        LegalValidationResult(false, "Ruxsat rad etildi: hujjatni faollashtirish faqat Bosh administratorga ruxsat etilgan."),
        documents,
        auditLogs,
      )
    }
    val target =
      documents.find { it.id == documentId }
        ?: return Triple(LegalValidationResult(false, "Hujjat topilmadi."), documents, auditLogs)
    if (!target.isLegalReviewed || target.status == LegalDocStatus.DRAFT) {
      return Triple(
        LegalValidationResult(
          false,
          "Yuridik ko‘rikdan o‘tmagan yoki loyiha (DRAFT) holatidagi hujjatni faollashtirib bo‘lmaydi.",
        ),
        documents,
        auditLogs,
      )
    }
    if (target.status == LegalDocStatus.ARCHIVED) {
      return Triple(
        LegalValidationResult(false, "Arxivlangan versiyani qayta faollashtirish o‘rniga yangi versiya yarating."),
        documents,
        auditLogs,
      )
    }
    if (HamrohLegalContent.containsUnresolvedPlaceholders(target.fullText)) {
      return Triple(
        LegalValidationResult(
          false,
          "Hujjatda to‘ldirilmagan yuridik maydonlar mavjud. Ishlab chiqarishga chiqarish bloklandi.",
        ),
        documents,
        auditLogs,
      )
    }
    val nowIso = formatUtcIso(clockEpochMs())
    val nextDocs =
      documents.map { doc ->
        when {
          doc.id == documentId ->
            doc.copy(
              status = LegalDocStatus.ACTIVE,
              publishedAtLabel = nowIso,
              approvedByRole = actorRole.label,
              statusNotice = "Amaldagi rasmiy versiya ($nowIso da nashr etildi).",
            )
          doc.type == target.type && doc.status == LegalDocStatus.ACTIVE ->
            doc.copy(
              status = LegalDocStatus.ARCHIVED,
              statusNotice = "Yangi versiya (${target.version}) sababli arxivlandi.",
            )
          else -> doc
        }
      }
    val log =
      LegalAuditEntry(
        id = "laud_${auditLogs.size + 1}",
        actorRole = actorRole.label,
        action = "Hujjat faollashtirildi",
        documentId = target.id,
        version = target.version,
        atIso = nowIso,
        detail =
          "Versiya ${target.version} faol etib belgilandi. Qayta tasdiqlash: ${if (target.requiresReacceptance) "Talab qilinadi" else "Ixtiyoriy"}.",
      )
    return Triple(LegalValidationResult(true), nextDocs, listOf(log) + auditLogs)
  }
}
