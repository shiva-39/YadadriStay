package com.yadadristay.domain.usecase.notification

import com.yadadristay.domain.repository.Notification
import com.yadadristay.domain.repository.NotificationRepository
import com.yadadristay.domain.repository.PaginatedResult
import com.yadadristay.domain.util.Result
import javax.inject.Inject

class GetNotificationsUseCase @Inject constructor(
    private val notificationRepository: NotificationRepository
) {
    operator suspend fun invoke(unreadOnly: Boolean = false, page: Int = 1): Result<PaginatedResult<Notification>> =
        notificationRepository.getNotifications(unreadOnly, page)
}

class MarkNotificationReadUseCase @Inject constructor(
    private val notificationRepository: NotificationRepository
) {
    operator suspend fun invoke(notificationId: String): Result<Unit> =
        notificationRepository.markAsRead(notificationId)
}

class MarkAllNotificationsReadUseCase @Inject constructor(
    private val notificationRepository: NotificationRepository
) {
    operator suspend fun invoke(): Result<Unit> = notificationRepository.markAllAsRead()
}
