package com.personal.peritafield.features.contact.data.repositories

import com.personal.peritafield.core.network.ApiCaller
import com.personal.peritafield.features.contact.data.datasources.remote.api.ContactApi
import com.personal.peritafield.features.contact.data.datasources.remote.models.ContactRequest
import com.personal.peritafield.features.contact.domain.repositories.ContactRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContactRepositoryImpl @Inject constructor(
    private val api: ContactApi,
    private val apiCaller: ApiCaller,
) : ContactRepository {
    override suspend fun send(subject: String?, message: String, name: String?, email: String?): Result<Unit> =
        apiCaller.call { api.send(ContactRequest(subject = subject, message = message, name = name, email = email)) }
}
