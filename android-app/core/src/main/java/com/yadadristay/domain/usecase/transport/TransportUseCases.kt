package com.yadadristay.domain.usecase.transport

import com.yadadristay.domain.model.TransportRequest
import com.yadadristay.domain.model.TransportRequestResponse
import com.yadadristay.domain.model.TransportRequestUiModel
import com.yadadristay.domain.model.TransportStatus
import com.yadadristay.domain.model.VehicleType
import com.yadadristay.domain.repository.TransportRepository
import com.yadadristay.domain.util.Result
import javax.inject.Inject

class CreateTransportRequestUseCase @Inject constructor(
    private val transportRepository: TransportRepository
) {
    operator suspend fun invoke(request: TransportRequest): Result<TransportRequestResponse> {
        return transportRepository.createTransportRequest(request)
    }
}

class GetTransportRequestsUseCase @Inject constructor(
    private val transportRepository: TransportRepository
) {
    operator suspend fun invoke(): Result<List<TransportRequestUiModel>> {
        return transportRepository.getTransportRequests()
    }
}

class CancelTransportRequestUseCase @Inject constructor(
    private val transportRepository: TransportRepository
) {
    operator suspend fun invoke(requestId: String): Result<Unit> {
        return transportRepository.cancelTransportRequest(requestId)
    }
}