package com.example.downloader

import com.example.data.model.Grade
import com.example.data.model.Subject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface DownloadStageState {
  data object NotImplementedInCurrentPhase : DownloadStageState
  data class InProgress(val progressPercent: Int) : DownloadStageState
  data class Failed(val reason: String) : DownloadStageState
}

data class OfficialDownloadItem(
  val id: String,
  val title: String,
  val grade: Grade,
  val subject: Subject,
  val sourceUrl: String,
  val state: DownloadStageState,
)

interface BookDownloader {
  val isRemoteCatalogAvailable: Boolean
  val activeDownloads: Flow<List<OfficialDownloadItem>>
  suspend fun refreshOfficialCatalog(): Result<List<OfficialDownloadItem>>
}

class OfficialSourceDownloader : BookDownloader {
  override val isRemoteCatalogAvailable: Boolean = false

  private val _activeDownloads = MutableStateFlow<List<OfficialDownloadItem>>(emptyList())
  override val activeDownloads: Flow<List<OfficialDownloadItem>> = _activeDownloads.asStateFlow()

  override suspend fun refreshOfficialCatalog(): Result<List<OfficialDownloadItem>> =
    Result.failure(
      UnsupportedOperationException(
        "خدمة التنزيل المباشر من المستودع الرسمي ستُفعّل في المرحلة الثالثة."
      )
    )
}
